# Technical challenges and development contribution

## Issues supported by local evidence

| Symptom | Investigation and confirmed failure point | Code change | Retest |
|---|---|---|---|
| Kotlin incremental compilation failed with EOF and a later analysis failure during room-screen compilation. | `.kotlin/errors/errors-1790293317901.log` shows EOF while reading persistent compiler data. `.kotlin/errors/errors-1790298074702.log` explicitly reports corruption of the Kotlin incremental `proto.tab_i` store. What caused the corruption is unknown. | No attributable source fix in Git. | No issue-specific before/after run found. |
| Daily Availability and Timetables could not load public API data. | The running APK contacted emulator loopback port 5298. The host listener accepted TCP connections and readiness returned HTTP 200. ADB had no reverse mapping. Adding that mapping restored reads, confirming the local transport problem for this APK and emulator. [Runtime extract](emulator-status.txt) | No source change. Restored ADB reverse forwarding for TCP 5298. | Passed for the public read retest. Rooms showed 11 items, Availability showed a result, and Timetables showed its empty state with no visible connection error. |
| Android Studio could not deploy to Medium Phone. | Studio logged a restored Quick Boot snapshot followed by repeated ADB offline responses, including the boot property check. Direct ADB calls confirmed an offline transport. The reason ADB failed after snapshot restore remains unknown. [ADB evidence](emulator-status.txt) | No app source change. Reconnect failed. Cold boot with snapshot loading disabled restored ADB; the debug APK was rebuilt and reinstalled. | Passed on 19 November. ADB reported device, Android completed boot, installation succeeded and explicit activity launch returned Status OK. |

The 18 November 2026 archived debug unit test XML under `app/build/test-results` records 69 tests across 13 suites, with zero failures, errors or skips. This is prior artifact evidence without a verified source snapshot or a fresh run. It does not establish resolution of the historical compiler issue or Android runtime performance.

## Commit and milestones

| Milestone | Trace | Attribution |
|---|---|---|
| Android baseline captured in Git | `999bf9b`, 15 October 2026, “Initial commit”. Includes the Compose app, API wiring, room and booking screens, admin surfaces and baseline unit tests. | Git records the author display name `srimanreddy229-netizen`. The name is commit metadata. Presenter identity and feature ownership are pending confirmation. |
| Expanded account and booking flows | Working tree relative to `999bf9b`. See `LoginScreen.kt`, `RegistrationStatus.kt`, `EditProfileDialog.kt`, `BookingEditorDialog.kt`, `BookingFeaturesTest.kt`. | Local working-tree changes have no commit-level attribution or verified date. |
| API-connected admin workflows and timetable tools | Working tree relative to `999bf9b`. See `ConnectedUsersPanel.kt`, `ConnectedReservationsPanel.kt`, `AdminReportsPanel.kt`, `AdminSettingsPanel.kt`, `TimetableScreen.kt`, and `TimetableImportRoomAllocationDialog.kt`. | Local working-tree changes have no commit-level attribution or verified date. |

Use `git show --stat 999bf9b` to check the baseline and `git status --short` to locate untracked additions. Personal contribution should be tied to the presenter’s confirmation and, where available, a matching file, test artifact, or commit.

Use the archived unit-test counts as historical evidence only. The same-day Gradle build used an up-to-date Kotlin compile task, so it does not retest the historical Kotlin cache failure. The local history inspected with `git log --all` contains one commit. Individual implementation dates and contributions cannot be derived from the working-tree changes.
