# Architecture and data

- [MainActivity.kt](../app/src/main/java/com/example/venue_booking_app/MainActivity.kt) hosts the Compose app. [venue_booking_app.kt](../app/src/main/java/com/example/venue_booking_app/ui/venue_booking_app.kt) uses `rememberNavController` and `NavHost`, starting at Login. Login can open Register or close into Home. Home connects rooms, bookings, availability, timetable, profile and admin destinations. The room editor opens as a dialog. Returning from a successful create opens My Bookings.
- The root holds token, current user, room/booking lists and loading/error flags in Compose `remember` state. Screens have local state, including the selected admin tab and edit dialogs. `LaunchedEffect` drives loads or refreshes and coroutine scopes drive submissions. The inspected flow keeps session state in memory and clears it on sign-out. There is no ViewModel, durable session store or separate repository in the inspected Android flow.
- Login posts credentials and reads a token and optional user from the response. Authenticated endpoints receive an explicit `Authorization: Bearer …` header. Home checks the role name from the user model. My Bookings handles an invalid/expired session by clearing state and returning to sign-in. The server's token issuance, expiry policy, role authorization and ownership checks require backend evidence. [Login flow](../app/src/main/java/com/example/venue_booking_app/ui/venue_booking_app.kt)
- [RetrofitClient.kt](../app/src/main/java/com/example/venue_booking_app/RetrofitClient.kt) reads the base URL from `BuildConfig.API_BASE_URL`, uses an OkHttp client with a 60-second read timeout, uses BASIC logging in debug and NONE in release, and installs Gson conversion. [VenueApiService.kt](../app/src/main/java/com/example/venue_booking_app/VenueApiService.kt) defines suspend calls using typed bodies, JSON trees, multipart uploads and a timetable export response body. Screens or flow helpers handle HTTP responses and exceptions.
- [ApiModels.kt](../app/src/main/java/com/example/venue_booking_app/ApiModels.kt) contains request/response DTOs, including `LoginResponse`, `RegisterResponse`, `UserResponse`, `RoomResponse`, `BookingResponse`, `BookingListResponse` and `AvailabilityResponse`. Aliases accommodate different JSON property names. My Bookings accepts an array or a wrapped object. Admin panels parse JSON into display models. The venue reference on a booking and optional nested fields indicate API-level associations. Database tables, keys, constraints and cardinalities are unverified.
- Libraries include Kotlin and coroutines, Jetpack Compose UI and Material 3, Activity Compose, Navigation Compose 2.9.8, AndroidX Core and Lifecycle runtime, Retrofit and its Gson converter 3.0.0, OkHttp logging interceptor 5.1.0, and JUnit and AndroidX testing dependencies. [App Gradle configuration](../app/build.gradle.kts) · [Version catalog](../gradle/libs.versions.toml)

## Use cases

```mermaid
flowchart LR
  Guest[Guest] --> Browse[Browse rooms, availability and timetable]
  Lecturer[Signed-in lecturer] --> Browse
  Lecturer --> Own[Submit bookings and manage own requests]
  Lecturer --> Profile[Manage own profile]
  Admin[Administrator] --> Browse
  Admin --> Profile
  Admin --> Manage[Manage users, rooms and reservations]
  Admin --> Audit[Review audit, reports and timetable imports]
```

Lecturer represents the normal signed-in non-admin workflow. Booking controls generally check session presence. Android does not exclusively bind that workflow to the Lecturer role.

## Components

```mermaid
flowchart LR
  A[MainActivity] --> B[Compose NavHost and session state]
  B --> C[Screens and dialogs]
  C --> D[VenueApiService via RetrofitClient]
  D --> E[OkHttp transport and Gson conversion]
  E --> F[Configured API]
  F -. inferred .-> G[Server processing, data storage and email]
```

## One-off booking sequence

```mermaid
sequenceDiagram
  actor U as Signed-in user
  participant UI as Room booking editor
  participant API as Venue API
  U->>UI: Select room and enter slot and purpose
  opt User chooses Check Availability
    UI->>API: POST api/Booking/check-availability
    API-->>UI: Availability result or error
  end
  U->>UI: Submit
  opt Document attached
    UI->>API: POST api/Booking/upload-document
    API-->>UI: Document URL or error
  end
  UI->>API: POST api/Booking with bearer header
  API-->>UI: HTTP success or error
  alt Success
    UI-->>U: Show submission confirmation
    U->>UI: Acknowledge
    UI->>API: My Bookings loads GET api/Booking/my-bookings
  else Error
    UI-->>U: Display error
  end
```

The sequence depicts the client flow. Server-side conflict checking, persistence and final status were unverified during source inspection. Weekly recurrence and edits use separate endpoints. [Booking editor](../app/src/main/java/com/example/venue_booking_app/ui/BookingEditorDialog.kt) · [Navigation and refresh](../app/src/main/java/com/example/venue_booking_app/ui/venue_booking_app.kt)
