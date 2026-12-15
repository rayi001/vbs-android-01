param(
    [switch]$StartBackend,
    [switch]$RestartBackend,
    [string]$ApiProject = 'C:/Users/admin/Source/Repos/venue-booking-system/VenueBookingSystem.Api/VenueBookingSystem.Api.csproj',
    [string]$ApiBaseUrl = 'http://localhost:5298'
)
$ErrorActionPreference = 'Stop'
$dotnet = Join-Path $env:ProgramFiles 'dotnet/dotnet.exe'
$serverDirectory = Join-Path $PSScriptRoot 'development-email'
$runtimeDirectory = Join-Path $serverDirectory 'runtime'
$null = New-Item -ItemType Directory -Path $runtimeDirectory -Force
if (!(Test-Path -LiteralPath $dotnet)) { throw '.NET SDK is required.' }
if ($RestartBackend -and !$StartBackend) { throw 'Use -RestartBackend with -StartBackend.' }

function Wait-LocalUrl([string]$Url) {
    for ($attempt = 0; $attempt -lt 40; $attempt++) {
        try { $null = Invoke-WebRequest $Url -UseBasicParsing -TimeoutSec 2; return } catch { Start-Sleep -Milliseconds 500 }
    }
    throw "The service did not start at $Url. Check development-email/runtime logs."
}

$inboxRunning = $false
try {
    $health = Invoke-RestMethod 'http://127.0.0.1:8025/health' -TimeoutSec 2
    $inboxRunning = $health.mode -eq 'local-capture'
} catch { }
if (!$inboxRunning) {
    & $dotnet build (Join-Path $serverDirectory 'DummyEmail.csproj') --nologo --verbosity quiet
    if ($LASTEXITCODE -ne 0) { throw 'Could not build the dummy SMTP inbox.' }
    $serverDll = Join-Path $serverDirectory 'bin/Debug/net9.0/DummyEmail.dll'
    $process = Start-Process -FilePath $dotnet -ArgumentList @(('"'+$serverDll+'"')) -WorkingDirectory $serverDirectory `
        -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $runtimeDirectory 'inbox.log') `
        -RedirectStandardError (Join-Path $runtimeDirectory 'inbox-error.log')
    $process.Id | Set-Content -LiteralPath (Join-Path $runtimeDirectory 'inbox.pid')
    Wait-LocalUrl 'http://127.0.0.1:8025/health'
}
Write-Output 'Dummy SMTP: 127.0.0.1:2525. Inbox: http://127.0.0.1:8025'

if ($StartBackend) {
    $resolvedProject = (Resolve-Path -LiteralPath $ApiProject).Path
    $apiDirectory = Split-Path -Parent $resolvedProject
    $existingApiBuild = Join-Path $apiDirectory 'bin/Debug/net8.0/VenueBookingSystem.Api.dll'
    if (!(Test-Path -LiteralPath $existingApiBuild)) {
        & $dotnet build $resolvedProject --nologo --verbosity quiet
        if ($LASTEXITCODE -ne 0) { throw 'Build the API successfully before starting it with dummy SMTP.' }
    }
    $apiUri = [Uri]$ApiBaseUrl
    if (!$apiUri.IsAbsoluteUri -or !$apiUri.IsLoopback -or $apiUri.Scheme -ne 'http' -or $apiUri.AbsolutePath -ne '/' -or $apiUri.Query -or $apiUri.Fragment -or $apiUri.UserInfo) {
        throw 'Use a local HTTP API root, such as http://localhost:5298.'
    }
    $listeners = @(Get-NetTCPConnection -LocalPort $apiUri.Port -State Listen -ErrorAction SilentlyContinue)
    if ($listeners.Count -gt 0) {
        if (!$RestartBackend) { throw 'The API is already running. Stop it first or pass -StartBackend -RestartBackend to restart it with dummy SMTP.' }
        foreach ($listenerProcessId in ($listeners.OwningProcess | Sort-Object -Unique)) {
            $running = Get-CimInstance Win32_Process -Filter "ProcessId = $listenerProcessId"
            $isApiExe = $running.Name -eq 'VenueBookingSystem.Api.exe' -and
                $running.ExecutablePath.StartsWith(($apiDirectory + '\'), [StringComparison]::OrdinalIgnoreCase)
            $isApiDotnet = $running.Name -eq 'dotnet.exe' -and $running.CommandLine -and
                $running.CommandLine.Contains($apiDirectory) -and $running.CommandLine.Contains('VenueBookingSystem.Api')
            if (!$isApiExe -and !$isApiDotnet) { throw 'Port belongs to another application. No process was stopped.' }
            Stop-Process -Id $listenerProcessId -ErrorAction Stop
            $null = Wait-Process -Id $listenerProcessId -Timeout 10 -ErrorAction SilentlyContinue
        }
    }
    $settings = Get-Content -LiteralPath (Join-Path $serverDirectory 'appsettings.DummyEmail.json') -Raw | ConvertFrom-Json
    $overrides = @{ ASPNETCORE_ENVIRONMENT = 'Development' }
    foreach ($setting in $settings.EmailSettings.PSObject.Properties) {
        $overrides['EmailSettings__' + $setting.Name] = [string]$setting.Value
    }
    $previous = @{}
    try {
        foreach ($key in $overrides.Keys) {
            $previous[$key] = [Environment]::GetEnvironmentVariable($key, 'Process')
            [Environment]::SetEnvironmentVariable($key, $overrides[$key], 'Process')
        }
        $process = Start-Process -FilePath $dotnet `
            -ArgumentList @('run', '--no-build', '--no-launch-profile', '--project', ('"'+$resolvedProject+'"'), '--urls', $ApiBaseUrl.TrimEnd('/')) `
            -WorkingDirectory $apiDirectory -WindowStyle Hidden -PassThru `
            -RedirectStandardOutput (Join-Path $runtimeDirectory 'api.log') `
            -RedirectStandardError (Join-Path $runtimeDirectory 'api-error.log')
        $process.Id | Set-Content -LiteralPath (Join-Path $runtimeDirectory 'api.pid')
    } finally {
        foreach ($key in $previous.Keys) { [Environment]::SetEnvironmentVariable($key, $previous[$key], 'Process') }
    }
    Wait-LocalUrl ($ApiBaseUrl.TrimEnd('/') + '/api/Health')
    Write-Output 'API restarted in Development with dummy SMTP. Existing user-secrets and backend files were not changed.'
} else {
    Write-Output 'Use -StartBackend to run the API with dummy settings. Add -RestartBackend if the API is already running.'
}
