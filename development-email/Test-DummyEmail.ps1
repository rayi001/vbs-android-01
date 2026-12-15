$ErrorActionPreference = 'Stop'
$health = Invoke-RestMethod 'http://127.0.0.1:8025/health' -TimeoutSec 5
if ($health.mode -ne 'local-capture') { throw 'Start the dummy inbox first.' }
$settings = (Get-Content -LiteralPath (Join-Path $PSScriptRoot 'appsettings.DummyEmail.json') -Raw | ConvertFrom-Json).EmailSettings
$subject = 'Dummy delivery test ' + [Guid]::NewGuid().ToString('N')
$mail = [Net.Mail.MailMessage]::new()
$smtp = [Net.Mail.SmtpClient]::new($settings.SmtpServer, $settings.SmtpPort)
try {
    $mail.From = [Net.Mail.MailAddress]::new($settings.SenderEmail, $settings.SenderName)
    $mail.To.Add('smoke-test@venue-booking.test')
    $mail.Subject = $subject
    $mail.SubjectEncoding = [Text.Encoding]::UTF8
    $mail.Body = '<h1>Dummy delivery confirmed ' + [char]0x2713 + '</h1><p>This test message was captured on this PC only.</p><p><a href="http://localhost:5298/api/Health">Open local API health</a></p>'
    $mail.IsBodyHtml = $true
    $mail.BodyEncoding = [Text.Encoding]::UTF8
    $smtp.EnableSsl = $false
    $smtp.UseDefaultCredentials = $false
    $smtp.Credentials = [Net.NetworkCredential]::new($settings.Username, $settings.Password)
    $smtp.Timeout = 10000
    $smtp.Send($mail)
} finally { $mail.Dispose(); $smtp.Dispose() }
$messages = Invoke-RestMethod 'http://127.0.0.1:8025/api/messages' -TimeoutSec 5
$captured = $messages | Where-Object Subject -EQ $subject | Select-Object -First 1
if (!$captured) { throw 'SMTP returned success but the inbox did not contain the message.' }
if ($captured.body -notmatch 'Dummy delivery confirmed') { throw 'The captured UTF-8 HTML body was not decoded correctly.' }
if (!$captured.body.Contains([string][char]0x2713)) { throw 'The UTF-8 character was not preserved.' }
$page = Invoke-WebRequest ('http://127.0.0.1:8025/messages/' + $captured.id) -UseBasicParsing -TimeoutSec 5
if ($page.StatusCode -ne 200 -or $page.Content -notmatch 'Dummy delivery confirmed') { throw 'The inbox message page did not render.' }
Write-Output 'PASS: .NET SMTP login, message capture, UTF-8 HTML decoding, inbox API, and message page.'
Write-Output ('Test message: http://127.0.0.1:8025/messages/' + $captured.id)
