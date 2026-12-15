# Running on a physical phone

1. Start the API on your PC at `http://localhost:5298`.
2. Connect and authorize your phone through USB debugging or Android Studio wireless debugging.
3. Run `./Connect-Phone.ps1` from PowerShell. With multiple devices, use `./Connect-Phone.ps1 -Serial DEVICE_ID` (find IDs with `adb devices`).
4. Set `API_BASE_URL=http://127.0.0.1:5298/` in `local.properties`, then rebuild and run from Android Studio. This machine's local configuration already uses this address.

Run the script again if the debugging connection disconnects. The API must stay running on the PC. This connection requires an active adb debugging connection.

If PowerShell blocks unsigned scripts, run this equivalent command directly:

```powershell
& "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe" reverse tcp:5298 tcp:5298
```

Gradle `-PAPI_BASE_URL=...` overrides the environment variable, which overrides `local.properties`. Without any override, the emulator default is `http://10.0.2.2:5298/`.

For a phone without debugging connected, put both devices on the same network, start the backend with `dotnet run --project VenueBookingSystem.Api --urls http://0.0.0.0:5298` from the backend checkout, allow inbound TCP 5298 on the trusted Windows network, and use your PC's current IPv4 address in `API_BASE_URL`. Rebuild after changing the URL. Do not append `/api`.
