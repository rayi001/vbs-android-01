# Login and authentication

The Android login screen uses the existing VenueBookingSystem API. The API owns database access; the app does not connect directly to MySQL.

- Email login: `POST api/Auth/login`, using the returned access token for protected requests.
- Password recovery: `POST api/password-reset/request`. Email delivery requires the backend mail settings.
- Enterprise configuration: `GET api/Auth/sso-config`. The running backend currently returns placeholder Microsoft and Google client IDs. Native enterprise login is unavailable until real OAuth client registrations and a native token acquisition flow are configured. The buttons report this limitation; they do not create a local session.
- Demo buttons fill the existing seeded accounts (`admin@university.edu` and `lecturer1@university.edu`). Tap Login to authenticate through the API.

The default API address is `http://10.0.2.2:5298/` for the Android emulator. Start the backend on port 5298 with its database available. For a physical device, use your computer's reachable network address:

```powershell
.\gradlew.bat :app:assembleDebug -PAPI_BASE_URL=http://YOUR_PC_IP:5298/
```

Verify with:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

Registration uses `POST api/Auth/register` and the shared backend email verification service. New accounts remain unverified and registration does not create a login session. Open the emailed verification link (handled by `GET api/EmailVerification/verify?token=...`), then return to Login. The registration screen supports `POST api/EmailVerification/resend`, including recovery when an account was created but email delivery failed.

The corresponding backend changes are in `C:/venue-booking-system`: AuthService requires verification, AuthController returns verification instructions, and both web registration clients stop automatically signing in. Restart/redeploy the backend and web app for those changes to take effect. Existing accounts already marked verified are unchanged.

Runtime checkout correction: the API listening on port 5298 on this machine runs from `C:/Users/admin/Source/Repos/venue-booking-system`, not `C:/venue-booking-system`. Configure and restart that API. Its SMTP server and credentials are currently absent; local HTML email previews do not deliver to a real inbox. The running checkout now has source changes that return HTTP 503 for missing SMTP or failed verification delivery, including `accountCreated: true` when registration already saved the user. Resend after configuring SMTP instead of registering the same address again.
