# ServeEasy Ops

Android operations app for managing service bookings — built with Kotlin + Jetpack Compose, with a Flutter module for the Service Catalogue.

---

## Versions

| Tool / SDK          | Version          |
|---------------------|------------------|
| Android Studio      | Ladybug 2024.2+  |
| JDK                 | 17               |
| Kotlin              | 2.3.21           |
| AGP                 | 9.0.1            |
| Gradle              | 9.3.1            |
| Flutter             | 3.38.9 (stable)  |
| Dart                | 3.10.8           |
| minSdk              | 26 (Android 8)   |
| targetSdk / compileSdk | 36            |

---

## Setup

### 1. Clone & open

```bash
git clone <repo-url>
cd serveeasy-ops
```

Open in Android Studio. Let Gradle sync complete.

### 2. Flutter SDK

Install Flutter 3.38.9 and set the path in `local.properties`:

```
flutter.sdk=/path/to/flutter
```

Verify: `flutter --version` should show `3.38.9`.

### 3. Maps API Key

Get a free key from [console.cloud.google.com](https://console.cloud.google.com):

1. Select your Firebase project
2. APIs & Services → Library → enable **Maps SDK for Android**
3. APIs & Services → Credentials → **Create API key**
4. Restrict it: Android apps → add package `com.serveasy.ops` + your release SHA-1

Add to `local.properties`:

```
MAPS_API_KEY=AIzaSy...your_key_here...
```

> Without a real key, the map screen loads but tiles show a "For development purposes only" watermark. All other features work normally.

### 4. Firebase

The app compiles without `google-services.json`. To activate FCM push notifications, Crashlytics, and Analytics:

1. Go to [console.firebase.google.com](https://console.firebase.google.com)
2. Select your project → Project settings → Your apps
3. Download `google-services.json`
4. Place it at `app/google-services.json`

> `google-services.json` is in `.gitignore` and must never be committed.

### 5. Release signing

The release keystore is already generated at `app/serveeasy-release.jks`. Add credentials to `local.properties`:

```
KEYSTORE_PATH=app/serveeasy-release.jks
KEYSTORE_PASSWORD=<password>
KEY_ALIAS=serveeasy
KEY_PASSWORD=<password>
```

> `local.properties` and `*.jks` are in `.gitignore` and must never be committed.

---

## Build Commands

```bash
# Mock debug APK (uses local MockWebServer on port 8080)
./gradlew assembleMockDebug

# Staging release AAB (signed, uses https://api.staging.serveasy.com)
./gradlew bundleStagingRelease

# Run unit tests
./gradlew test

# Run instrumented tests (requires connected device or emulator)
./gradlew connectedAndroidTest

# Lint + ktlint
./gradlew ktlintCheck

# Flutter analyze
cd flutter_catalogue && flutter analyze
```

---

## Mock Credentials

| Role  | Email            | Password |
|-------|------------------|----------|
| ADMIN | admin@test.com   | password |
| STAFF | staff@test.com   | password |

The mock build starts a local `MockWebServer` on `http://localhost:8080` with all API endpoints pre-populated with 3 bookings (PENDING, CONFIRMED, IN_PROGRESS) and 2 services.

---

## Send a Test Push Notification

1. Open [console.firebase.google.com](https://console.firebase.google.com) → Engage → Messaging
2. Click **Create your first campaign** → Firebase Notification messages
3. Enter a title and body
4. Under **Target** → select your Android app
5. Click **Send test message** → paste the FCM registration token from Logcat:
   ```
   Logcat filter: tag:ServeEasyFirebaseService  message:"FCM token"
   ```
6. Click **Test** → notification should appear on the device
7. Tap the notification → app deep-links to the booking detail screen

---

## Emulators Tested On

| Emulator   | API | Notes                    |
|------------|-----|--------------------------|
| Pixel 2    | 26  | minSdk compatibility     |
| Pixel 7    | 34  | Latest behaviour, predictive back |

---

## Architecture

### Package Structure

```
com.serveasy.ops/
├── data/
│   ├── local/          # Room DB — entities, DAOs, converters
│   ├── mock/           # MockWebServer (mock flavor only)
│   ├── remote/         # Retrofit APIs, interceptors, WebSocket
│   ├── repository/     # BookingRepository, AuthRepository, mappers
│   └── security/       # EncryptedSharedPreferences token store
├── di/                 # Hilt modules (Database, Network, App, Repository)
├── domain/
│   ├── model/          # Pure Kotlin data classes and enums
│   └── usecase/        # BookingStatusMachine
├── service/            # LocationForegroundService, FCM service
├── ui/
│   ├── auth/           # Login screen + ViewModel
│   ├── bookings/       # List + detail screens + ViewModels
│   ├── dashboard/      # Dashboard screen + ViewModel
│   ├── map/            # Map screen + ViewModel
│   ├── navigation/     # NavHost, Routes, deep links
│   └── theme/          # Material 3 colour scheme and typography
├── worker/             # StatusSyncWorker (WorkManager)
└── catalogue/          # CatalogueBridge — Flutter channel wiring

flutter_catalogue/
├── lib/
│   ├── bridge/         # MethodChannel + EventChannel Dart wrappers
│   ├── data/           # ApiClient, ServiceRepository
│   ├── features/
│   │   ├── service_list/   # BLoC + screen
│   │   └── service_form/   # BLoC + screen (create / edit)
│   └── app.dart / main.dart
└── test/features/      # BLoC unit tests
```

### Data Flow

```
UI (Compose)
  └── ViewModel (StateFlow)
        └── Repository
              ├── Room (single source of truth — observed as Flow)
              └── Retrofit (network sync → upserts Room)
```

ViewModels observe Room `Flow`s. They never read directly from the network — the repository fetches from the API and writes to Room, which then propagates to all active observers automatically.

### Offline Strategy

Status update flow:

1. `BookingStatusMachine.canTransition()` validates the transition — fails fast if invalid.
2. Try the API call.
   - **200** → upsert server response into Room.
   - **409 Conflict** → return `ConflictException` → UI shows a conflict dialog, no Room change.
   - **Other HTTP error** → return failure, UI shows error snackbar.
3. **IOException (no network)** → apply the update optimistically in Room so the UI feels instant, insert a `PendingActionEntity` into the offline queue, and enqueue `StatusSyncWorker` with a `NetworkType.CONNECTED` constraint.

When connectivity returns, `StatusSyncWorker` replays each queued action:
- **200** → delete the queued action.
- **409** → fetch the server's current state, upsert Room (rollback), delete the action, show a notification.
- **Network error** → `Result.retry()` with exponential backoff.

### WebSocket — Live Updates

`BookingWebSocketManager` connects on login and streams `WsEvent` messages. On `NEW_BOOKING` or `STATUS_CHANGED`, it upserts Room directly — the UI Flow picks up the change with no polling needed.

Reconnection uses exponential backoff starting at 1 s, doubling up to a 30 s cap. The connection is torn down cleanly on logout.

### Background Work

| Component | Purpose |
|-----------|---------|
| `LocationForegroundService` | Runs while a booking is IN_PROGRESS — posts GPS coordinates to `/staff/location` every 60 s via a persistent foreground notification |
| `StatusSyncWorker` | WorkManager one-time worker, enqueued offline, drains the pending action queue when network returns |

### Kotlin ↔ Flutter Bridge

Three channels are set up on a pre-warmed `FlutterEngine` cached in `ServeEasyApp.onCreate()`:

| Channel | Type | Direction | Purpose |
|---------|------|-----------|---------|
| `serveeasy/auth` | MethodChannel | Flutter → Native | Flutter requests JWT token and base URL |
| `serveeasy/events` | MethodChannel | Flutter → Native | Flutter notifies when a service is saved; native logs `service_saved` Analytics event |
| `serveeasy/connectivity` | EventChannel | Native → Flutter | Streams `{ connected: Boolean, pendingCount: Int }` using `combine()` of network state + pending action count |

The Flutter module uses **BLoC** (flutter_bloc) for state management. `ServiceListBloc` and `ServiceFormBloc` communicate with the native API through `AuthChannel.getToken()` and `AuthChannel.getBaseUrl()` before making HTTP calls.

---

## Known Issues

- Map tiles show a development watermark until a valid Maps SDK for Android API key is added to `local.properties`.
- `flutter test` requires `flutter_tester` to be downloaded on first run (needs internet); `flutter analyze` works immediately.
- AGP 9 + Flutter add-to-app requires `android.builtInKotlin=false` and `android.newDsl=false` in `gradle.properties` — these will be removed when Flutter's Gradle plugin supports AGP 10.
