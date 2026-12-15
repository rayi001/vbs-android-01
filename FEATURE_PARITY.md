# Android feature comparison

Compared the local API controllers, application request/response models, and Web `wwwroot/js/app.js` with the Android app. Reference checkout: `C:/Users/admin/Source/Repos/venue-booking-system`. Changes in this pass are in the Android workspace.

## Added to Android

| Area | Functions | Where to find them |
| --- | --- | --- |
| Account | Edit first/last name and email, upload/display profile photo, change password with confirmation | User Profile |
| Booking | Enter purpose and document type, select required equipment, check exact availability, attach/open documents | Explore Rooms → Book |
| Recurrence | 1–52 weekly occurrences, .NET weekday mapping, inclusive last occurrence, display skipped dates from the API | Booking form → Repeat weekly |
| Existing bookings | Edit times/purpose/type/equipment, cancel with confirmation, refresh, search and filter status | My Bookings |
| Reminders | Confirm before sending an individual reminder or processing upcoming reminders | My Bookings; Admin Portal → Reports |
| Daily availability | Choose date, search rooms, view hourly slots and conflict reasons | Home → Daily availability |
| Timetable | View/search course and lecturer entries, filter by room, save ICS/CSV/PDF/HTML/TXT | Home → Timetables |
| Lecturer imports | Submit document or stored-semester import request, view request status and admin notes | Timetables → My import requests |
| Admin imports | Connect the existing file/semester import buttons, assign a lecturer, show imported rows/reservations and row errors | Admin Portal → Timetable Import & Room Allocation |
| Import review | Approve pending requests and generate reservations, reject with notes | Timetables → Import approvals |
| Room management | Edit existing rooms including photos/equipment, toggle maintenance, delete with confirmation | Room Catalog |
| Reports | Booking totals, room utilization, peak hours, cancellation rate, save utilization CSV, system health | Admin Portal → Reports |
| Settings | Create/edit/delete document types, active status, add equipment | Admin Portal → Settings |
| Roles | Load role names and IDs from the API instead of assuming two fixed IDs | Admin Portal → Users |

Existing login, registration, verification resend, password-reset email request, room filters, admin account actions, booking approval/rejection/reallocation, and audit-log viewing are retained.

## API findings

- Use `GET api/Venue/daily-availability?date=YYYY-MM-DD`, with response field `venues` and nested `hourlySlots`. One web helper uses a different route and field names; Android uses the implemented API contract.
- The current booking list endpoints return the complete list even though their headers describe pagination. Android does not issue repeated page requests that would duplicate these results.
- A blank lecturer ID on an administrator import means the current administrator owns the generated reservations. The Android label now states this instead of claiming it imports for every lecturer.
- Timetable document imports accept PDF/Word/CSV/text. The Android picker matches those formats; uploads are capped at 10 MB in the client.
- Booking edits send the required feature IDs reconstructed from the existing feature names, because the edit endpoint replaces that field. Failed feature loading blocks saving to avoid silently clearing requirements.
- Recurring booking requests do not support a document attachment in the backend model. Attachments are offered for single bookings.
- Backend authorization and conflict validation remain authoritative. Availability checks do not reserve a slot.

## Boundaries

- Microsoft/Google sign-in remains dependent on a real Android OAuth integration and verified identity-provider tokens. This pass does not implement native SSO.
- Password-reset emails continue to open the web reset flow; there is no new Android reset-link handler.
- The backend refresh/revocation endpoints are not integrated into Android session handling in this pass. Existing in-memory login and sign-out behavior is retained.
- Administrative screens use the existing administrator navigation checks; each request is also authorized by the backend. This pass does not introduce a new permission-management system.
- Reminder buttons call the existing email endpoints only after the app user confirms. No reminder emails, booking mutations, imports, deletions, or account changes were executed during development verification.

## Verification

- All 69 Android unit tests passed and the debug APK built successfully; new tests cover recurrence boundaries/weekday encoding, invalid date ranges, edit-field deserialization, server validation errors, and CSV quoting.
- Read-only local checks returned HTTP 200 for health, venues, features, document types, timetable entries, and daily availability.
- Installed the APK on the connected emulator. Verified home navigation, timetable empty state and export save picker, and daily availability displaying real rooms and hourly slots. No AndroidRuntime errors appeared during these checks. The physical phone was not connected during this pass.
- Authenticated writes and actual email delivery require a signed-in functional test; a successful build does not establish those outcomes.

For a local PC backend, keep the backend running and run `Connect-Phone.ps1` (or its documented adb command) after reconnecting the emulator/phone. See `PHYSICAL_PHONE.md`.
