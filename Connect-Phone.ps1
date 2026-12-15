param([string]$Serial)
$ErrorActionPreference = 'Stop'
$adb = Join-Path $env:LOCALAPPDATA 'Android/Sdk/platform-tools/adb.exe'
if (!(Test-Path -LiteralPath $adb)) { throw 'Android SDK adb.exe was not found.' }
$deviceArgs = @()
if ($Serial) { $deviceArgs = @('-s', $Serial) }
& $adb @deviceArgs reverse tcp:5298 tcp:5298
if ($LASTEXITCODE -ne 0) { throw 'Connect and authorize your phone in Android Studio. If several devices are connected, supply -Serial DEVICE_ID.' }
Write-Output 'Phone port 5298 now connects to PC port 5298. Keep the backend running and use API_BASE_URL=http://127.0.0.1:5298/ when building the app. Run this script again after reconnecting the phone.'
