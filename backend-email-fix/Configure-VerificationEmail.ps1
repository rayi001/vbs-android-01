param(
    [string]$SenderEmail,
    [string]$PublicApiBaseUrl = 'http://localhost:5298'
)
$ErrorActionPreference = 'Stop'
if ([string]::IsNullOrWhiteSpace($SenderEmail)) { $SenderEmail = Read-Host 'Sender Gmail address' }
$null = [System.Net.Mail.MailAddress]::new($SenderEmail)
$baseUri = [Uri]$PublicApiBaseUrl
if (!$baseUri.IsAbsoluteUri -or $baseUri.Scheme -notin @('http', 'https') -or $baseUri.Query -or $baseUri.Fragment -or $baseUri.UserInfo) {
    throw 'Provide an absolute HTTP(S) API base URL without credentials, query, or fragment.'
}
$securePassword = Read-Host 'Google App Password (hidden; not your Google account password)' -AsSecureString
$credential = [PSCredential]::new($SenderEmail, $securePassword)
$appPassword = $credential.GetNetworkCredential().Password.Replace(' ', '')
if ($appPassword -notmatch '^[a-zA-Z]{16}$') { throw 'Expected a 16-letter Google App Password. No settings were changed.' }
$secretDirectory = Join-Path $env:APPDATA 'Microsoft\UserSecrets\venue-booking-system-api'
$secretPath = Join-Path $secretDirectory 'secrets.json'
$settings = @{}
if (Test-Path -LiteralPath $secretPath) {
    $existing = Get-Content -LiteralPath $secretPath -Raw | ConvertFrom-Json
    foreach ($property in $existing.PSObject.Properties) { $settings[$property.Name] = $property.Value }
}
$settings['EmailSettings:SmtpServer'] = 'smtp.gmail.com'
$settings['EmailSettings:SmtpPort'] = '587'
$settings['EmailSettings:EnableSsl'] = 'true'
$settings['EmailSettings:SenderEmail'] = $SenderEmail
$settings['EmailSettings:Username'] = $SenderEmail
$settings['EmailSettings:Password'] = $appPassword
$settings['EmailSettings:VerificationBaseUrl'] = $PublicApiBaseUrl.TrimEnd('/') + '/api/emailverification/verify'
$settings['EmailSettings:EmailVerifiedRedirectUrl'] = '/email-verification-success.html'
$settings['EmailSettings:EmailVerificationFailedRedirectUrl'] = '/email-verification-failed.html'
$null = New-Item -ItemType Directory -Path $secretDirectory -Force
[IO.File]::WriteAllText($secretPath, ($settings | ConvertTo-Json -Depth 20))
$appPassword = $null
$credential = $null
Write-Host 'Saved development email settings in .NET user secrets. Restart the API, then use Resend verification email in the app.'
if ($baseUri.IsLoopback) { Write-Host 'The verification link must be opened on this computer. For a phone, rerun with -PublicApiBaseUrl set to a reachable API address.' }
