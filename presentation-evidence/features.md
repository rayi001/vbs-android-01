# Android feature inventory

Paths in the screen column are relative to [the Android Kotlin package](../app/src/main/java/com/example/venue_booking_app). API declarations are in [VenueApiService.kt](../app/src/main/java/com/example/venue_booking_app/VenueApiService.kt). Paths below omit the leading slash. These are working-tree source findings. Role restrictions describe Android navigation and UI checks. Server authorization requires separate evidence.

## Shared and lecturer workflows

| Feature | Screen, source and function | Client access | API |
|---|---|---|---|
| Email sign-in | Login · `ui/LoginScreen.kt` → `submitLogin`; `ui/venue_booking_app.kt` → `venue_booking_app` login callback | Guest entry; successful sign-in supplies session | POST `api/Auth/login` |
| Registration and resend | Register · `ui/RegisterScreen.kt` → `RegisterScreen`, `validateRegistrationInput`; `venue_booking_app` callbacks | Guest entry | POST `api/Auth/register`, POST `api/EmailVerification/resend` |
| Password recovery request | Login · `ui/LoginScreen.kt` → `LoginScreen` recovery dialog | Guest entry | POST `api/password-reset/request` |
| Browse and filter rooms | Explore Rooms · `ui/RoomsScreen.kt` → `RoomsScreen`, `filterRooms`; `ui/venue_booking_app.kt` → `loadRooms` | Guest or signed-in user | GET `api/Venue`; filters run locally |
| Daily availability | Availability · `ui/DailyAvailabilityScreen.kt` → `DailyAvailabilityScreen` | Guest or signed-in user | GET `api/Venue/daily-availability?date=…` |
| View/filter/export timetable | Timetable · `ui/TimetableScreen.kt` → `TimetableScreen` | Guest or signed-in user | GET `api/Timetable/all`, GET `api/Venue`, GET `api/Timetable/export` |
| Check a booking slot, submit a one-off or weekly booking, attach a document to a one-off booking | Explore Rooms → booking editor · `ui/BookingEditorDialog.kt` → `BookingEditorDialog`; room callbacks in `venue_booking_app` | Sign-in needed to open editor; availability call carries no explicit bearer header | GET `api/Feature`, GET `api/DocumentType`, POST `api/Booking/check-availability`, POST `api/Booking/upload-document`, POST `api/Booking`, POST `api/Booking/recurring` |
| Search and filter own bookings, edit, cancel, request a reminder | My Bookings · `ui/BookingScreen.kt` → `BookingsScreen`; `ui/venue_booking_app.kt` → `loadBookings`; `ui/BookingEditorDialog.kt` → `BookingEditorDialog` | Session and booking ID required for actions. Edit/cancel for pending, confirmed or approved. Reminder for confirmed. | GET `api/Booking/my-bookings`, PUT `api/Booking/{id}`, POST `api/Booking/{id}/cancel`, POST `api/Booking/{id}/send-reminder` |
| View own import requests, request import from a document or original timetable | Timetable · `ui/TimetableScreen.kt` → `TimetableScreen` | Signed-in non-admin branch | GET `api/Timetable/my-requests`, POST `api/Timetable/request-import-document`, POST `api/Timetable/request-import-original` |
| Profile, avatar, change password and sign out | Profile · `ui/ProfileScreen.kt` → `ProfileScreen`; `ui/EditProfileDialog.kt` → `EditProfileDialog`; sign out also in home and admin portal | Profile route is reachable from home, account actions use a session | GET/PUT `api/user/profile`, POST `api/user/upload-avatar`, POST `api/Auth/change-password`; sign-out clears local state |

## Administrator workflows

Home exposes admin navigation for roles named `Administrator` or `Admin` (case-insensitive). Audit Trail and Room Catalog also redirect non-admins at their routes. The Admin Portal route itself has no equivalent explicit role redirect. The authenticated calls below pass a bearer header where declared.

| Feature | Screen, source and function | Client access | API |
|---|---|---|---|
| List users, load roles, change role, activate/deactivate, verify email, delete | Admin Portal → Users · `ui/AdminPortalScreen.kt` → `AdminPortalScreen`; `ui/ConnectedUsersPanel.kt` → `ConnectedUsersPanel` | Admin portal entry | GET `api/user`, GET `api/role`, PUT `api/user/{id}/role`, PUT `api/user/{id}/status`, POST `api/admin/users/{id}/verify-email`, DELETE `api/user/{id}` |
| List, approve, reject, reallocate and unconfirm reservations | Admin Portal → Reservations · `ui/ConnectedReservationsPanel.kt` → `ConnectedReservationsPanel`, `reservationActions` | Admin entry; actions depend on status | GET `api/Booking/all`, GET `api/Venue`, POST `api/Booking/{id}/{action}` with `approve`, `reject`, `reallocate` or `cancel-with-comment` |
| Statistics, venue utilization and CSV export, service health and bulk reminders | Admin Portal → Reports · `ui/AdminReportsPanel.kt` → `AdminReportsPanel` | Admin portal entry | GET `api/Booking/statistics`, GET `api/Booking/utilization-report`, GET `api/Health`, POST `api/Booking/trigger-reminders`; CSV written on device |
| Manage document types and add room features | Admin Portal → Settings · `ui/AdminSettingsPanel.kt` → `AdminSettingsPanel` | Admin portal entry | GET/POST `api/DocumentType`, PUT/DELETE `api/DocumentType/{id}`, GET/POST `api/Feature` |
| List/search rooms, add/edit, upload images, toggle maintenance, delete | Room Catalog · `ui/AdminRoomCatalogScreen.kt` → `AdminRoomCatalogScreen`; `ui/AddRoomDialog.kt` → `AddRoomDialog` | Admin route check | GET/POST `api/Venue`, GET/PUT/DELETE `api/Venue/{id}`, GET `api/Feature`, POST `api/Venue/upload-image`, PUT `api/Venue/{id}/toggle-maintenance` |
| Read and filter audit records | System Audit Trail · `ui/AdminAuditTrailScreen.kt` → `AdminAuditTrailScreen`, `filterAuditTrail`, `auditTrailPaths` | Admin route check | Dynamic GET tries candidates beginning with `api/Admin/audit-trail`. See `auditTrailPaths` for the full list. Working server route unverified. |
| Review pending timetable import requests | Timetable → Import Approvals · `ui/TimetableScreen.kt` → `TimetableScreen` | Signed-in admin branch | GET `api/Timetable/admin/requests`, POST `api/Timetable/admin/requests/{id}/{action}` for approve/reject |
| Direct timetable import and allocation options | Admin Portal → import dialog · `ui/TimetableImportRoomAllocationDialog.kt` → `TimetableImportRoomAllocationDialog` | Admin portal entry | POST `api/Timetable/admin/import-document`, POST `api/Timetable/admin/import-original` |

## Placeholders and inactive code

- Enterprise SSO buttons in `LoginScreen` query GET `api/Auth/sso-config` and show a message directing users to email and password. OAuth login is a placeholder in the Android UI.
- The legacy sample users and reservations and local mutation helpers in `AdminPortalScreen.kt` are outside the active tab flow. Current tabs call the connected panels.
- The sign-in screen has demo buttons that prefill local fields. Their presence does not establish that the configured API accepts those credentials. [Login screen](../app/src/main/java/com/example/venue_booking_app/ui/LoginScreen.kt)

## Backend-only capabilities and boundaries

- Verification-link handling and password reset completion have no corresponding Android destination in the inspected navigation. The Android app requests resend and recovery emails. Local verification helper files exist under [backend-email-fix](../backend-email-fix), with deployment and delivery unverified.
- The API is expected to enforce authentication, ownership, roles, conflicts and booking state transitions. Timetable parsing, room allocation, reminder delivery and storage are inferred server responsibilities from the client requests. The deployed implementation, data store and job schedules are unverified.

