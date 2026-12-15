$ErrorActionPreference = 'Stop'
$apiRoot = 'C:\Users\admin\Source\Repos\venue-booking-system\VenueBookingSystem.Api'
foreach ($name in @('appsettings.json', 'appsettings.Development.json')) {
    $path = Join-Path $apiRoot $name
    $content = [IO.File]::ReadAllText($path)
    $content = $content.Replace('"EmailVerifiedRedirectUrl": "http://localhost:5000/Home/EmailVerified"', '"EmailVerifiedRedirectUrl": "/email-verification-success.html"')
    $content = $content.Replace('"EmailVerificationFailedRedirectUrl": "http://localhost:5000/Home/EmailVerificationFailed"', '"EmailVerificationFailedRedirectUrl": "/email-verification-failed.html"')
    if ($name -eq 'appsettings.Development.json') {
        $content = $content.Replace('"SmtpServer": ""', '"SmtpServer": "smtp.gmail.com"')
        # Credentials belong in user secrets, never in a tracked settings file.
        $content = [regex]::Replace($content, '"Password":\s*"[^"\r\n]*"', '"Password": ""')
    }
    $null = $content | ConvertFrom-Json
    [IO.File]::WriteAllText($path, $content)
}
$webRoot = Join-Path $apiRoot 'wwwroot'
$null = New-Item -ItemType Directory -Path $webRoot -Force
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'email-verification-success.html') -Destination $webRoot
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'email-verification-failed.html') -Destination $webRoot
$scriptsRoot = Join-Path $apiRoot 'scripts'
$null = New-Item -ItemType Directory -Path $scriptsRoot -Force
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'Configure-VerificationEmail.ps1') -Destination $scriptsRoot
Write-Output 'Applied SMTP configuration, API-hosted verification result pages, and private credential setup script.'
