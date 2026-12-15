$ErrorActionPreference = 'Stop'

$apiProject = 'C:\Users\admin\Source\Repos\venue-booking-system\VenueBookingSystem.Api\VenueBookingSystem.Api.csproj'
$dotnet = 'C:\Program Files\dotnet\dotnet.exe'

if (!(Test-Path -LiteralPath $apiProject)) { throw "API project not found: $apiProject" }
if (!(Test-Path -LiteralPath $dotnet)) { throw '.NET SDK not found.' }

$smtpHost = Read-Host 'SMTP host from your email provider'
$smtpPortText = Read-Host 'SMTP port (press Enter for 587)'
$smtpPort = 587
if ($smtpPortText -and (![int]::TryParse($smtpPortText, [ref]$smtpPort) -or $smtpPort -lt 1 -or $smtpPort -gt 65535)) {
    throw 'Enter a valid SMTP port.'
}
$senderEmail = Read-Host 'Sender email address authorized by your provider'
$smtpUsername = Read-Host 'SMTP username'
$verificationUrlText = Read-Host 'Verification endpoint URL (press Enter if you only open links on this PC)'
if ([string]::IsNullOrWhiteSpace($verificationUrlText)) {
    $verificationUrlText = 'http://localhost:5298/api/emailverification/verify'
}
$verificationUrl = $null
if (![uri]::TryCreate($verificationUrlText.Trim(), [UriKind]::Absolute, [ref]$verificationUrl) -or
    $verificationUrl.Scheme -notin @('http', 'https') -or $verificationUrl.UserInfo -or
    $verificationUrl.Query -or $verificationUrl.Fragment -or
    $verificationUrl.AbsolutePath.TrimEnd('/') -ne '/api/emailverification/verify') {
    throw 'Enter the full HTTP or HTTPS verification endpoint ending in /api/emailverification/verify.'
}
$smtpPassword = Read-Host 'SMTP password or app password (hidden)' -AsSecureString
if ([string]::IsNullOrWhiteSpace($smtpHost) -or [string]::IsNullOrWhiteSpace($senderEmail) -or [string]::IsNullOrWhiteSpace($smtpUsername) -or $smtpPassword.Length -eq 0) {
    throw 'Host, sender email, username, and password are required.'
}

try {
    $smtpSettings = @{
        'EmailSettings:SmtpServer' = $smtpHost.Trim()
        'EmailSettings:SmtpPort' = $smtpPort
        'EmailSettings:EnableSsl' = $true
        'EmailSettings:SenderEmail' = $senderEmail.Trim()
        'EmailSettings:Username' = $smtpUsername.Trim()
        'EmailSettings:Password' = [System.Net.NetworkCredential]::new('', $smtpPassword).Password
        'EmailSettings:VerificationBaseUrl' = $verificationUrl.AbsoluteUri.TrimEnd('/')
    }
    # Supply credentials through stdin instead of command arguments or shell history.
    $smtpSettings | ConvertTo-Json -Compress | & $dotnet user-secrets set --project $apiProject
    if ($LASTEXITCODE -ne 0) { throw 'Could not save SMTP settings.' }
    Write-Host 'SMTP settings saved in your local Development user-secrets store.'
    Write-Host 'Restart the API, then use Resend verification email in the Android app.'
} finally {
    if ($smtpSettings) { $smtpSettings.Clear() }
    $smtpPassword.Dispose()
}
