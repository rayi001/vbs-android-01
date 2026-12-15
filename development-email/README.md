# Dummy email delivery

The local SMTP server captures messages on this PC. It never relays email to real addresses. The inbox listens at **http://127.0.0.1:8025** and SMTP listens at **127.0.0.1:2525**.

From the Android workspace, run:

```powershell
powershell -ExecutionPolicy Bypass -File .\Start-DummyEmail.ps1 -StartBackend
```

If the venue API is already running, add `-RestartBackend`. The script only restarts a process it identifies as the API from the specified checkout. It launches the inbox and API in hidden windows and writes logs to `development-email/runtime/`.

The launcher reads `appsettings.DummyEmail.json` and passes the settings to the API as environment variables. It uses the existing Debug API build (and builds only if none exists), avoiding writes to assemblies Visual Studio may have locked. Build the backend separately when its source changes. It leaves the backend source files and existing user-secrets unchanged. A normal API launch restores your normal email configuration; use this launcher whenever you want dummy delivery.

The sample settings use `noreply@venue-booking.test`, username/password `dummy`, port `2525`, and TLS disabled. They are local placeholders, not real email-provider credentials. Account verification is still required: open the captured verification message and click its link. Existing verification and password-reset link settings are retained.

Register or request a verification/reset email in the app, then open the inbox on this PC and click Refresh. Open a message to read it or download its `.eml` file. The inbox previews the backend's single-part HTML/plain-text messages; it is not a general-purpose email client with attachment support. If a message contains a localhost verification link, open it on this PC or while the phone has the documented adb port forwarding active.

Verify the SMTP connection without creating an application account:

```powershell
powershell -ExecutionPolicy Bypass -File .\development-email\Test-DummyEmail.ps1
```

Captured messages (including verification/reset links), build output, logs, and process-ID files are ignored by Git. Keep this tool for local development only. It binds both services to loopback and accepts dummy SMTP authentication.

The tool uses the installed .NET 9 SDK and no third-party packages. Android connects to the venue API, not directly to SMTP; keep the app's current API URL and port-forwarding setup.

Verified locally: the inbox build passed with no warnings; the API started with dummy SMTP; the SMTP test passed authentication, capture, Unicode HTML decoding, inbox listing, and message rendering. No application accounts were created by that test.
