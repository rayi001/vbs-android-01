# AIS Venue Booking Android capstone

Inspected 19 November 2026 at 22:19 NZDT (Pacific/Auckland). Branch `master` tracks `origin/master`. HEAD is `999bf9bead652ed4e6e5a278d0c5ccc3088c4c59`. At inspection start, Git reported 21 modified tracked files and 27 untracked entries with its default directory collapsing, including this evidence folder. Android findings describe the working tree at inspection. The commit is the traceable baseline.

The Android app provides campus room discovery, daily availability and timetable browsing. Signed-in users can submit and manage their bookings. Administrator entry points expose room, reservation, user and timetable management. Source inspection established how these flows are wired. The runtime table records the specific actions observed on the emulator.

| Minutes | Presentation |
|---|---|
| 0–2 | Explain the campus room booking problem and the Lecturer and Administrator workflows. |
| 2–6 | Show the public Android screens, then explain the signed-in booking flow. |
| 6–10 | Walk through the administrator feature inventory and route checks. |
| 10–14 | Explain navigation, the API boundary and the booking sequence. |
| 14–17 | Present the emulator outcomes and remaining coverage. |
| 17–20 | Discuss technical challenges, milestones and contribution evidence. |

- [Android features, roles and endpoints](features.md)
- [Architecture, response models and Mermaid diagrams](architecture.md)
- [Runtime test results and screenshots](test-results.md)
- [Technical challenges and development contribution](development.md)
- [Redacted emulator observations](emulator-status.txt)
