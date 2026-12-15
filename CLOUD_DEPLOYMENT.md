# Cloud configuration

The active backend checkout is `C:/Users/admin/Source/Repos/venue-booking-system`.
No cloud resources are deployed by these changes. Real URLs and secrets must be supplied by your host.

## Android

Set `API_BASE_URL` as a Gradle property or build environment variable (the Gradle property takes precedence):

```powershell
.\gradlew.bat :app:assembleDebug -PAPI_BASE_URL=https://YOUR_API_HOST/
```

Use the API root, without `/api`. The default remains the local emulator API.

## API hosting environment variables

Set these in the cloud host's environment/secret settings, not in Git:

```text
ASPNETCORE_ENVIRONMENT=Production
ASPNETCORE_URLS=http://+:8080
ConnectionStrings__DefaultConnection=YOUR_MYSQL_OR_MARIADB_CONNECTION_STRING
JwtSettings__SecretKey=YOUR_STRONG_RANDOM_SIGNING_SECRET
JwtSettings__Issuer=VenueBookingSystemApi
JwtSettings__Audience=VenueBookingSystemUsers
Cors__AllowedOrigins__0=https://YOUR_WEB_HOST
FrontendSettings__ApiBaseUrl=/api
EmailSettings__VerificationBaseUrl=https://YOUR_API_HOST/api/emailverification/verify
EmailSettings__EmailVerifiedRedirectUrl=https://YOUR_WEB_HOST/Home/EmailVerified
EmailSettings__EmailVerificationFailedRedirectUrl=https://YOUR_WEB_HOST/Home/EmailVerificationFailed
EmailSettings__PasswordResetBaseUrl=https://YOUR_WEB_HOST/reset-password
EmailSettings__SmtpServer=YOUR_SMTP_HOST
EmailSettings__SmtpPort=587
EmailSettings__EnableSsl=true
EmailSettings__SenderEmail=YOUR_AUTHORIZED_SENDER
EmailSettings__Username=YOUR_SMTP_USERNAME
EmailSettings__Password=YOUR_SMTP_PASSWORD
Storage__UploadsPath=/data/uploads
Database__InitializeOnStartup=false
```

Port 587 with TLS is an example; use your provider's settings. Attach a persistent writable volume at `/data/uploads`; this implementation supports one shared upload filesystem, not independent disks across replicas. Existing uploads must be copied into the volume, preserving the `venues` subfolder. Existing database image URLs remain `/uploads/venues/...`.

Production database initialization is disabled by default. Apply and review EF migrations before deployment. The existing initializer also creates timetable tables and seeds demo users/venues; enable `Database__InitializeOnStartup=true` only for an intentional first-time setup after reviewing those seeders, then disable it. Local Development keeps its existing initialization behavior.

Configure HTTPS at your cloud ingress with a valid public certificate. The container can listen on HTTP internally. Android needs a publicly trusted HTTPS endpoint.

## Separately hosted web application

Configure these on the Web host:

```text
ASPNETCORE_ENVIRONMENT=Production
ApiSettings__BaseUrl=https://YOUR_API_HOST/api/
FrontendSettings__ApiBaseUrl=https://YOUR_API_HOST/api
JwtSettings__SecretKey=SAME_SECRET_AS_API
JwtSettings__Issuer=VenueBookingSystemApi
JwtSettings__Audience=VenueBookingSystemUsers
```

The existing `/app-config.js` endpoint supplies the browser URL. No JavaScript URL edit is required for the MVC layout. If serving standalone static HTML separately, configure its `api-base-url` meta tag or `window.API_BASE_URL` too.

## Verification

Check `/health/ready`, Android login and room listing, allowed/disallowed browser origins, registration and real email delivery, verification and password reset links, and image upload survival after restarting the cloud instance. The backend also contains development instant-verification and public email-preview features; review and remove or restrict those before exposing it publicly. These configuration changes are not a complete security review.
