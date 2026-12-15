# Android runtime test results

Tested 19 November 2026 NZDT on Medium_Phone (`emulator-5554`), Android 10 / API 29, x86. The debug APK was rebuilt from the inspected working tree. Passed applies to the expected result in that row. Initial observations and retests are recorded separately.

| ID | Test steps | Expected result | Observed result | Result | Device and supporting evidence |
|---|---|---|---|---|---|
| R01 | Attempt to deploy to the AVD after Quick Boot | ADB reports an online device that accepts launch commands | ADB reported offline before and after reconnect | Failed | Medium_Phone · [redacted log](emulator-status.txt) |
| R02 | Cold boot, wait for Android, reinstall debug APK and launch MainActivity for user 0 | ADB online, app launches to Sign In | Boot completed, install succeeded and explicit launch returned Status OK. Sign In was visible | Passed | Medium_Phone · [log](emulator-status.txt) · [Sign In](screenshots/01-sign-in.png) |
| R03 | Open Create an account, then press Android Back with fields untouched | Register Account renders and Back returns to Sign In | Both screens appeared in order | Passed | Medium_Phone · [Register](screenshots/02-register.png) |
| R04 | Close Sign In, open Explore Rooms and tap Filter | Guest Home opens, Rooms renders and Filter opens | Guest Home and Rooms rendered, and the filter opened. No filtered-result count was verified | Passed | Medium_Phone · [guest Home](screenshots/03-guest-home.png) · [Rooms before connectivity recovery](screenshots/04-explore-rooms.png) |
| R05 | Open Daily Availability and Timetables before restoring local forwarding | Screens load their data or a valid empty result | Both screens rendered and reported a connection failure. Timetables also rendered its empty-state label | Failed | Medium_Phone · [availability header](screenshots/05-daily-availability.png) · [Timetables connection error](screenshots/06-timetables.png) |
| R06 | Restore local API forwarding, reopen Explore Rooms | Catalog displays rooms without a connection error | 11 of 11 rooms displayed with no visible connection error | Passed | Medium_Phone · [retest extract](emulator-status.txt) |
| R07 | Reopen Daily Availability after forwarding is restored | Availability results display for the current date | At least one row showing hourly availability was visible, with no visible connection error | Passed | Medium_Phone · [retest extract](emulator-status.txt) |
| R08 | Reopen Timetables after forwarding is restored | Schedule displays data or a valid empty state without a connection error | No matching timetable entries appeared and no connection error was visible. Populated results and export were not exercised | Passed | Medium_Phone · [retest extract](emulator-status.txt) |
| R09 | Sign in as an approved Lecturer and inspect Home, Profile and My Bookings | Lecturer views load and administrator entry points are absent | No approved session was exercised | Not Run | Medium_Phone · pending direct sign-in |
| R10 | Open a booking editor as Lecturer and use Check Availability | Availability result or actionable validation appears | No approved session was exercised | Not Run | Medium_Phone · pending direct sign-in |
| R11 | Create, edit and cancel a designated test booking | Each permitted change appears in My Bookings | No test account and records were confirmed for mutations | Not Run | Medium_Phone · test records required |
| R12 | Sign in as approved Administrator and inspect user, reservation, report, settings, room, audit and import approval views | Administrator entry points and corresponding view states appear | No approved session was exercised | Not Run | Medium_Phone · pending direct sign-in |
| R13 | Execute reservation or import actions on designated test records | Permitted changes appear after refresh | No test account and records were confirmed for mutations | Not Run | Medium_Phone · test records required |

Screenshots are emulator captures. The status bar and editable fields are masked in the account screens. Public data views are cropped to their headers and controls to avoid including record details. The timetable error capture shows emulator loopback only. The guest Home uses the app's generic fallback label. Retests R06–R08 are supported by a redacted UI hierarchy extract, rather than updated screenshots.

- [20 November follow-up for R09–R13, role logout and fresh unit-test evidence](runtime-follow-up.md)
