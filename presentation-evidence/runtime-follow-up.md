# AIS Android runtime follow-up

Prepared 20 November 2026 at 02:28 NZDT (Pacific/Auckland). Branch `master`. HEAD `999bf9bead652ed4e6e5a278d0c5ccc3088c4c59`. Git reported 21 modified tracked files and 28 untracked entries with directory collapsing, including the evidence folder. Project source files were left untouched.

## Device and API evidence

| Check | Expected | Observed | Result |
|---|---|---|---|
| ADB state and Android version | `emulator-5554` reports device and version properties | `device`, Android 10, API 29 | Passed |
| Host readiness | Local readiness returns HTTP 200 | HTTP 200 from `/health/ready` | Passed |
| Identify installed APK endpoint | Inspect emulator APK itself | Installed APK SHA-256 `4a4c16690dda011f1dcbe2caa08c18ae82d5ee2ffc21baf91d4503831fae4645`. DEX contained `http://127.0.0.1:5298/` and did not contain the checked `10.0.2.2:5298` alternative. Installed APK hash differed from the workspace artifact, so the latter was not used as a proxy. | Passed |
| Initial port-forward check | Device loopback 5298 forwards to host 5298 | `adb -s emulator-5554 reverse --list` initially returned no entries | Failed |
| Port-forward retest | Reverse listing contains TCP 5298 on both sides | Ran `adb -s emulator-5554 reverse tcp:5298 tcp:5298`. Listing returned `host-11 tcp:5298 tcp:5298` | Passed |

The readiness response and reverse listing verify the host service and transport setup. They do not verify a signed-in request.

## Runtime results

| ID | Steps | Expected | Observed | Result |
|---|---|---|---|---|
| R09 | Sign in directly as Lecturer. Inspect Home, User Profile and My Bookings. | All three views load and no Administrator entry points are visible. | The user confirmed the approved Lecturer session. Home, User Profile (Lecturer role label), and My Bookings rendered. No administrator shortcuts or connection errors were observed in the inspected views. [Lecturer evidence](lecturer-runtime-log.txt) | Passed |
| R10 | From Explore Rooms open the booking editor, enter synthetic start/end values, then tap Check Availability. | Availability result or actionable validation appears. | Selected the first venue in Explore Rooms. Synthetic input: 23 Nov 2026, start 10:30 and end 10:00 NZDT. Check availability displayed “End time must be after start time.” The second check used the same venue, start 10:00 and end 10:30 NZDT, and displayed “Available.” No booking was submitted. [Cropped screenshot](screenshots/07-lecturer-availability-validation.png) | Passed |
| R11 | Confirm designated account, venue, slot and permitted edit. Create one booking, verify, edit, verify, cancel, then verify final state. | The same test booking reflects each transition. | Lecturer test session confirmed. Waiting for confirmation of the proposed venue, slot and purpose-only edit. No booking created, edited or cancelled. | Not Run |
| R12 | Sign in directly as Administrator and open Users, Reservations, Reports, Settings, Room Catalog, Audit Trail and Timetables → Import approvals. | Each view renders. Data, valid empty states and errors are recorded individually. | All seven views rendered across the two sessions. Users, Reservations and Settings displayed record controls. Audit Trail displayed event-row labels. Import Approvals displayed “No import requests.” Reports and Room Catalog rendered, with populated result data unverified. [Initial attempt and retest](administrator-runtime-log.txt) | Passed |
| R13 | Identify designated reservation or import record, agree exact action, apply it once, refresh and verify. | The designated record reflects the approved action. | User requested creating one reservation and importing it. The inspected client imports timetable documents to generate reservations and accepts no existing reservation ID. Local backend source shows a single timetable row can generate multiple weekly bookings and update room location. The single-record import action could not be exercised. No change attempted. [Import investigation](administrator-runtime-log.txt) | Not Run |
| L01 | Log out from Lecturer workflow, verify Sign In, then press Android Back. | Sign In appears and Back cannot reopen protected screens. | Lecturer session remains open pending R11 slot confirmation. Logout was deferred to preserve it. | Not Run |
| L02 | Log out from Administrator workflow, verify Sign In, then press Android Back. | Sign In appears and Back cannot reopen protected screens. | Explicit Logout returned to Sign In. Android Back left the app and no protected activity was visible. [Retest](administrator-runtime-log.txt) | Passed |

Device for all runtime rows is `emulator-5554`, Android 10 / API 29. Authenticated evidence consists of allowlisted labels and a screenshot cropped to the validation message. No credentials, tokens or account details are stored in this report. The ADB reverse mapping remains enabled. No server records were changed.

### Manual evidence route

If direct emulator control is unavailable, follow the steps above and record the visible result for each step. For Lecturer, return to Home between User Profile and My Bookings and record whether Administrator shortcuts appear. For Administrator, report **renders with data**, **renders with empty state**, or **renders with error** per view. For Check Availability, record the synthetic inputs and the safe result text. Use the date-time format shown in the editor, and leave Submit untouched until R11 has explicit approval. For each role, record the exact screen reached after Logout and after Android Back. Omit personal details from notes and crop screenshots to remove account and record details. Any such results will be labeled manual evidence. Visibility of an entry point only establishes observed UI behavior.

Client trace: [navigation](../app/src/main/java/com/example/venue_booking_app/ui/venue_booking_app.kt), [booking editor](../app/src/main/java/com/example/venue_booking_app/ui/BookingEditorDialog.kt), [My Bookings](../app/src/main/java/com/example/venue_booking_app/ui/BookingScreen.kt), [Administrator portal](../app/src/main/java/com/example/venue_booking_app/ui/AdminPortalScreen.kt), [timetable approvals](../app/src/main/java/com/example/venue_booking_app/ui/TimetableScreen.kt).

## Debug unit tests

Command from repository root with Android Studio JBR as JAVA_HOME:

```powershell
.\gradlew.bat :app:testDebugUnitTest --rerun-tasks
```

**Passed.** Gradle executed `:app:testDebugUnitTest` and reported a successful build with 26 tasks executed. Fresh XML written on 20 November 2026 at 02:29 NZDT records **69 tests across 13 suites, 0 failures, 0 errors and 0 skips**. The task was freshly executed in this run.

- [HTML report](../app/build/reports/tests/testDebugUnitTest/index.html)
- [JUnit XML directory](../app/build/test-results/testDebugUnitTest)

[Redacted preparation and Gradle extract](runtime-follow-up-log.txt)
