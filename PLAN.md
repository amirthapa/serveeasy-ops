# ServeEasy Ops — Implementation Plan
**Deadline: Dec 3, 2026 @ 1:00 PM NPT**
**Status legend: [ ] todo | [x] done | [~] in progress**

---

## BLOCK 2 — Version Catalog + Build Config
**File:** `gradle/libs.versions.toml` + `app/build.gradle.kts` + `build.gradle.kts`
**Goal:** All dependencies declared, build variants (mock/staging) working, app compiles

### Tasks
- [ ] Replace `gradle/libs.versions.toml` with full version catalog (Hilt, Room, Retrofit, OkHttp, WorkManager, Maps, Firebase, Security, Coroutines, Turbine)
- [ ] Update project-level `build.gradle.kts` (add KSP, Hilt, Google Services, Crashlytics plugins)
- [ ] Update `app/build.gradle.kts`:
  - Add all plugins (KSP, Hilt, Google Services, Crashlytics)
  - Add `mock` and `staging` productFlavors with separate BASE_URL
  - Add `BuildConfig` and `buildConfig = true`
  - Add `manifestPlaceholders` for MAPS_API_KEY
  - Add all dependencies
- [ ] Update `settings.gradle.kts` (add plugin repos if needed)
- [ ] Sync Gradle — fix errors until green
- [ ] Run app → empty Compose screen shows = success

**Commit:** `chore: setup version catalog, build variants, all dependencies`

---

## BLOCK 3 — Hilt + App Class + Package Structure
**File:** `ServeEasyApp.kt` + `AndroidManifest.xml`
**Goal:** Hilt wired, StrictMode active in debug, all empty packages created

### Tasks
- [ ] Create `ServeEasyApp.kt` with `@HiltAndroidApp`, `Configuration.Provider` for WorkManager, StrictMode in debug
- [ ] Register `android:name=".ServeEasyApp"` in `AndroidManifest.xml`
- [ ] Add `@AndroidEntryPoint` to `MainActivity`
- [ ] Create all empty packages under `com.serveasy.ops/`:
  - `data/local/entity`
  - `data/local/dao`
  - `data/local/converter`
  - `data/remote/api`
  - `data/remote/interceptor`
  - `data/remote/websocket`
  - `data/security`
  - `data/mock`
  - `data/repository`
  - `domain/model`
  - `domain/usecase`
  - `di`
  - `ui/auth`
  - `ui/dashboard`
  - `ui/bookings`
  - `ui/map`
  - `ui/theme`
  - `ui/navigation`
  - `worker`
  - `service`
- [ ] Build succeeds with Hilt

**Commit:** `feat: add Hilt application class, StrictMode, package structure`

---

## BLOCK 4 — Domain Models + Status Machine + Unit Tests
**Files:** `domain/model/` + `domain/usecase/BookingStatusMachine.kt` + test
**Goal:** Pure Kotlin business logic, fully unit tested

### Tasks
- [ ] `domain/model/BookingStatus.kt` — enum: PENDING, CONFIRMED, IN_PROGRESS, COMPLETED, CANCELLED
- [ ] `domain/model/Booking.kt` — data class (id, customerName, customerPhone, serviceName, serviceSlot, address, lat, lng, notes, status, statusHistory, lastUpdated)
- [ ] `domain/model/StatusHistoryEntry.kt` — data class (status, changedAt, changedBy)
- [ ] `domain/model/User.kt` + `UserRole.kt` — enum: ADMIN, STAFF
- [ ] `domain/model/Service.kt` — data class (id, name, description, price, durationMinutes, isActive)
- [ ] `domain/usecase/BookingStatusMachine.kt`:
  - `transitions` map (PENDING→[CONFIRMED,CANCELLED], CONFIRMED→[IN_PROGRESS,CANCELLED], IN_PROGRESS→[COMPLETED], COMPLETED→[], CANCELLED→[])
  - `allowedTransitions(current): List<BookingStatus>`
  - `canTransition(from, to): Boolean`
  - `label(status): String`
- [ ] `test/.../BookingStatusMachineTest.kt` — 9 test cases covering all valid + invalid transitions
- [ ] Run `./gradlew test` → all green ✅

**Commit:** `feat: add domain models and BookingStatusMachine with unit tests`

---

## BLOCK 5 — Room Database
**Files:** `data/local/`
**Goal:** Full Room setup — entities, DAOs, database class, type converters

### Tasks
- [ ] `data/local/entity/BookingEntity.kt` — `@Entity(tableName="bookings")` with all fields, status as BookingStatus enum
- [ ] `data/local/entity/PendingActionEntity.kt` — `@Entity(tableName="pending_actions")` offline queue rows
- [ ] `data/local/converter/Converters.kt` — `@TypeConverter` BookingStatus ↔ String
- [ ] `data/local/dao/BookingDao.kt`:
  - `upsert(booking)` / `upsertAll(bookings)`
  - `observeAll(): Flow<List<BookingEntity>>`
  - `observeById(id): Flow<BookingEntity?>`
  - `observeCountByStatus(status): Flow<Int>`
  - `getTodayBookings(start, end): List<BookingEntity>`
  - `getFiltered(status, query, limit, offset): List<BookingEntity>`
  - `clearAll()`
- [ ] `data/local/dao/PendingActionDao.kt`:
  - `insert(action)`
  - `getAll(): List<PendingActionEntity>`
  - `deleteById(id)`
  - `observeCount(): Flow<Int>`
- [ ] `data/local/AppDatabase.kt` — `@Database(entities=[BookingEntity, PendingActionEntity], version=1)`, `@TypeConverters(Converters::class)`

**Commit:** `feat: add Room database with entities, DAOs, type converters`

---

## BLOCK 6 — Hilt DI Modules
**Files:** `di/`
**Goal:** All dependencies provided via Hilt modules

### Tasks
- [ ] `di/DatabaseModule.kt`:
  - `provideDatabase()` → Room.databaseBuilder
  - `provideBookingDao(db)`
  - `providePendingActionDao(db)`
- [ ] `di/NetworkModule.kt`:
  - `provideOkHttpClient(tokenStore)` — adds AuthInterceptor + logging interceptor
  - `provideRetrofit(client)` — uses `BuildConfig.BASE_URL`
  - `provideAuthApi(retrofit)`
  - `provideBookingApi(retrofit)`
  - `provideServiceApi(retrofit)`
- [ ] `di/AppModule.kt`:
  - `provideGson()`
  - `provideTokenStore(context)`
- [ ] Build succeeds, Hilt compiles

**Commit:** `feat: add Hilt DI modules for database and network`

---

## BLOCK 7 — Security + API Interfaces
**Files:** `data/security/` + `data/remote/api/` + `data/remote/interceptor/`
**Goal:** Encrypted token storage, auth header on every request, all API endpoints declared

### Tasks
- [ ] `data/security/TokenStore.kt`:
  - `EncryptedSharedPreferences` with `MasterKey.KeyScheme.AES256_GCM`
  - `saveToken(token)`, `getToken(): String?`, `clearToken()`, `hasToken(): Boolean`
- [ ] `data/remote/interceptor/AuthInterceptor.kt`:
  - Adds `Authorization: Bearer <token>` to every request
  - Clears token on 401 response
- [ ] `data/remote/api/AuthApi.kt` — `LoginRequest`, `LoginResponse`, `UserDto`, `POST /auth/login`
- [ ] `data/remote/api/BookingApi.kt`:
  - `GET /admin/bookings` (paginated + filters)
  - `GET /admin/bookings/{id}`
  - `PATCH /admin/bookings/{id}/status`
  - `POST /staff/location`
  - `POST /devices`
  - DTOs: `BookingDto`, `StatusHistoryDto`, `PaginatedBookingsResponse`, `UpdateStatusRequest`, `LocationRequest`
- [ ] `data/remote/api/ServiceApi.kt`:
  - `GET /services`
  - `POST /services`
  - `PUT /services/{id}`
  - `PATCH /services/{id}/active`
  - DTO: `ServiceDto`

**Commit:** `feat: add encrypted token storage, auth interceptor, all Retrofit API interfaces`

---

## BLOCK 8 — Mock API Server
**File:** `data/mock/MockApiServer.kt`
**Goal:** Local HTTP server responding to all endpoints with realistic data and errors

### Tasks
- [ ] `data/mock/MockApiServer.kt` with `Dispatcher`:
  - `POST /auth/login` → admin token (admin@test.com) | staff token (staff@test.com) | 401 (wrong creds)
  - `GET /admin/bookings` → paginated list (3 bookings: PENDING, CONFIRMED, IN_PROGRESS)
  - `GET /admin/bookings/{id}` → booking detail with status history
  - `PATCH /admin/bookings/{id}/status` → 200 success | 409 conflict (simulate for one booking)
  - `POST /staff/location` → 200
  - `POST /devices` → 200
  - `GET /services` → list of 2 services
  - `POST /services` → create service 201
  - `PUT /services/{id}` → update 200
  - `PATCH /services/{id}/active` → toggle 200
  - Any unknown path → 404
- [ ] Add error simulation: 500 for specific paths
- [ ] Start `MockApiServer` in `ServeEasyApp.onCreate()` only in `mock` build flavor
- [ ] Stop server in `onTerminate()`
- [ ] Test: run mock build → Logcat shows server starting on port 8080

**Commit:** `feat: add MockWebServer with all endpoints, errors, and realistic mock data`

---

## BLOCK 9 — Repository Layer
**Files:** `data/repository/`
**Goal:** Repository is single source of truth — UI reads Room, Repository syncs from API

### Tasks
- [ ] Mapper extension functions:
  - `BookingDto.toEntity(): BookingEntity`
  - `BookingEntity.toDomain(): Booking`
  - `StatusHistoryDto.toDomain(): StatusHistoryEntry`
- [ ] `data/repository/BookingRepository.kt`:
  - `observeBookings(): Flow<List<Booking>>` — from Room
  - `observeBookingById(id): Flow<Booking?>` — from Room
  - `observeCountByStatus(status): Flow<Int>` — from Room
  - `syncFromNetwork(): Result<Unit>` — fetch API → upsert Room
  - `updateStatus(bookingId, newStatus): Result<Unit>`:
    - Validate via `BookingStatusMachine.canTransition()`
    - Try API → on success update Room
    - On network error → optimistic Room update + enqueue `PendingActionEntity` + trigger WorkManager
    - On 409 → return failure with conflict message
  - `getTodayBookingsForMap(): List<Booking>`
- [ ] `data/repository/AuthRepository.kt`:
  - `login(email, password): Result<User>`  → calls API → saves token
  - `logout()` → clears token + disconnects WebSocket
- [ ] Add `@Provides` for both repositories in a `di/RepositoryModule.kt`

**Commit:** `feat: add BookingRepository with offline-first pattern, optimistic updates, and DTO mappers`

---

## BLOCK 10 — Theme + Navigation + MainActivity
**Files:** `ui/theme/` + `ui/navigation/` + `MainActivity.kt`
**Goal:** App shell works — can navigate between placeholder screens

### Tasks
- [ ] `ui/theme/Theme.kt` — Material 3, light + dark colour schemes, `ServeEasyTheme` composable
- [ ] `ui/theme/Color.kt` — brand colours
- [ ] `ui/navigation/Routes.kt` — constants: LOGIN, DASHBOARD, BOOKINGS, BOOKING_DETAIL, MAP, FLUTTER_CATALOGUE
- [ ] `ui/navigation/AppNavigation.kt`:
  - `NavHost` with all 6 composable destinations
  - Argument for BOOKING_DETAIL: `{bookingId}` (StringType)
  - Deep link for BOOKING_DETAIL: `serveeasy-ops://bookings/{bookingId}`
- [ ] Update `MainActivity.kt`:
  - `@AndroidEntryPoint`
  - `@Inject lateinit var tokenStore: TokenStore`
  - `startDestination` = DASHBOARD if `hasToken()` else LOGIN
  - `setContent { ServeEasyTheme { AppNavigation(...) } }`
- [ ] Add deep link `intent-filter` in `AndroidManifest.xml`
- [ ] Run app → navigates to login (no token yet)

**Commit:** `feat: add Material 3 theme, navigation graph with deep links, session-aware MainActivity`

---

## BLOCK 11 — Login Screen + ViewModel
**Files:** `ui/auth/`
**Goal:** Full login flow working end-to-end with mock server

### Tasks
- [ ] `ui/auth/LoginUiState.kt` — data class (email, password, isLoading, errorMessage, isLoginSuccess)
- [ ] `ui/auth/LoginViewModel.kt`:
  - `@HiltViewModel`
  - `StateFlow<LoginUiState>` (private Mutable, public read-only)
  - `onEmailChange()`, `onPasswordChange()`
  - `validate()` — email format + password length
  - `login()` — call `AuthRepository.login()` → save token → set `isLoginSuccess = true`
  - Only ADMIN/STAFF roles allowed
- [ ] `ui/auth/LoginScreen.kt`:
  - Email `OutlinedTextField`
  - Password `OutlinedTextField` with `PasswordVisualTransformation`
  - Error message text (red)
  - Login `Button` with `CircularProgressIndicator` while loading
  - `LaunchedEffect(isLoginSuccess)` → navigate to DASHBOARD, `popUpTo(LOGIN) { inclusive=true }`
- [ ] Wire `LoginScreen` into `NavHost`
- [ ] Test: login with `admin@test.com / password` → goes to Dashboard placeholder

**Commit:** `feat: add Login screen with ViewModel, validation, role check, and navigation`

---

## BLOCK 12 — Dashboard Screen
**Files:** `ui/dashboard/`
**Goal:** Live counts from Room, pull-to-refresh, navigation to other screens

### Tasks
- [ ] `ui/dashboard/DashboardUiState.kt` — (pendingCount, confirmedCount, inProgressCount, lastSyncedAt, isRefreshing, error)
- [ ] `ui/dashboard/DashboardViewModel.kt`:
  - `@HiltViewModel`
  - `combine()` three `observeCountByStatus()` Flows into one `StateFlow<DashboardUiState>`
  - `refresh()` → `syncFromNetwork()` → update `lastSyncedAt`
  - `init { }` → start collecting + call `refresh()`
- [ ] `ui/dashboard/DashboardScreen.kt`:
  - `TopAppBar` with "Last synced X min ago"
  - 3 status count cards in a Row (Pending=yellow, Confirmed=blue, InProgress=orange)
  - Pull-to-refresh (`PullToRefreshBox`)
  - Buttons → "View All Bookings", "Open Map", "Service Catalogue"
  - Error snackbar if `error != null`
- [ ] Wire into `NavHost`
- [ ] Test: open app → login → see real counts from mock data

**Commit:** `feat: add Dashboard with live booking status counts and pull-to-refresh`

---

## BLOCK 13 — Booking List + Detail Screens
**Files:** `ui/bookings/`
**Goal:** Full booking management — list, filter, search, detail, status transitions

### Tasks

#### Booking List
- [ ] `ui/bookings/list/BookingListUiState.kt` — (bookings, selectedStatus, searchQuery, isLoading, currentPage, hasMore)
- [ ] `ui/bookings/list/BookingListViewModel.kt`:
  - `observeBookings()` with filter + search applied
  - `onStatusFilterChange(status)`, `onSearchChange(query)`
  - `loadMore()` for pagination
  - `refresh()` → `syncFromNetwork()`
- [ ] `ui/bookings/list/BookingListScreen.kt`:
  - `LazyColumn` of booking cards
  - Filter chips row (All, Pending, Confirmed, In Progress, Completed, Cancelled)
  - Search `OutlinedTextField`
  - Each `BookingCard`: customerName, serviceName, slot, status chip (colour-coded)
  - Tap card → navigate to `BOOKING_DETAIL/{id}`
  - Pull-to-refresh

#### Booking Detail
- [ ] `ui/bookings/detail/BookingDetailUiState.kt` — (booking, allowedActions, isUpdating, error, conflictMessage)
- [ ] `ui/bookings/detail/BookingDetailViewModel.kt`:
  - `observeBookingById(id)` from Room
  - Compute `allowedActions = BookingStatusMachine.allowedTransitions(current)`
  - `updateStatus(newStatus)`:
    - Call `BookingRepository.updateStatus()`
    - On IN_PROGRESS → start `LocationForegroundService`
    - On COMPLETED/CANCELLED → stop `LocationForegroundService`
    - On conflict (409) → show conflict message
  - Log `booking_status_changed` Analytics event
- [ ] `ui/bookings/detail/BookingDetailScreen.kt`:
  - Customer info section (name, phone)
  - Service info section (name, slot)
  - Address section
  - Notes section
  - Status history timeline (`LazyColumn`)
  - Action buttons row — only allowed transitions shown
  - Loading overlay while `isUpdating`
  - Conflict dialog when `conflictMessage != null`
- [ ] Wire both screens into `NavHost`
- [ ] Test: tap booking → see detail → tap "Confirm" → status updates in Room → list refreshes

**Commit:** `feat: add Booking list with filters/search and detail screen with status transitions`

---

## BLOCK 14 — WebSocket Live Updates
**File:** `data/remote/websocket/BookingWebSocketManager.kt`
**Goal:** Live booking changes arrive via WebSocket and update Room automatically

### Tasks
- [ ] `data/remote/websocket/WsEvent.kt` — data class (type: String, data: JsonElement)
- [ ] `data/remote/websocket/BookingWebSocketManager.kt`:
  - `connect(wsUrl)` → `OkHttpClient.newWebSocket()`
  - `onOpen()` → reset retry delay to 1000ms
  - `onMessage()` → parse `WsEvent` → on `NEW_BOOKING` or `STATUS_CHANGED` → `bookingDao.upsert()`
  - `onFailure()` → `delay(retryDelayMs)` → double delay (max 30s) → `connect()` again
  - `onClosed(code != 1000)` → reconnect
  - `disconnect()` → `webSocket.close(1000, ...)`
- [ ] Add WS endpoint to `MockApiServer` — simulate an event every 15 seconds
- [ ] `di/NetworkModule.kt` — `@Provides` `BookingWebSocketManager`
- [ ] Start WebSocket in `AuthRepository.login()` after token saved
- [ ] Stop WebSocket in `AuthRepository.logout()`
- [ ] Test: watch booking list → mock server sends event → list updates without pull-to-refresh

**Commit:** `feat: add WebSocket manager with auto-reconnect and exponential backoff`

---

## BLOCK 15 — WorkManager Offline Sync
**File:** `worker/StatusSyncWorker.kt`
**Goal:** Offline status changes sync to server when network returns; 409 rolls back

### Tasks
- [ ] `worker/StatusSyncWorker.kt` (`@HiltWorker`, `@AssistedInject`):
  - `doWork()`:
    - `pendingActionDao.getAll()`
    - For each: `bookingApi.updateStatus()` → delete on 200
    - On 409: fetch server state → `bookingDao.upsert()` (rollback) → delete action → show notification
    - On 401: `Result.failure()`
    - On network error: `hadFailure = true`
  - Return `Result.retry()` if any failure, else `Result.success()`
  - `companion object` with `buildRequest()` → `OneTimeWorkRequest` with `NetworkType.CONNECTED` constraint + exponential backoff
- [ ] In `BookingRepository.updateStatus()` when offline: call `WorkManager.enqueueUniqueWork(KEEP, StatusSyncWorker.buildRequest())`
- [ ] Test: turn off WiFi → change status → see optimistic update → turn WiFi on → WorkManager syncs

**Commit:** `feat: add WorkManager StatusSyncWorker with offline queue and 409 conflict rollback`

---

## BLOCK 16 — Map Screen + Location Foreground Service
**Files:** `ui/map/` + `service/LocationForegroundService.kt`
**Goal:** Google Maps with booking markers, live location sharing while IN_PROGRESS

### Tasks

#### Map Screen
- [ ] `ui/map/MapUiState.kt` — (todayBookings, userLocation, permissionState)
- [ ] `ui/map/MapViewModel.kt`:
  - Load today's bookings from `BookingRepository.getTodayBookingsForMap()`
  - Request location permission
  - Start `FusedLocationProviderClient` for user location
  - Log `map_opened` Analytics event
- [ ] `ui/map/MapScreen.kt`:
  - `rememberLauncherForActivityResult` for location permission
  - Handle denied + "don't ask again" states (show rationale dialog)
  - `GoogleMap` composable
  - `Marker` per booking coloured by status (use `BitmapDescriptorFactory.HUE_*`)
  - Staff location marker
  - Tap marker → `navController.navigate("booking_detail/$id")`
- [ ] Add `MAPS_API_KEY` to `local.properties`: `MAPS_API_KEY=YOUR_KEY`
- [ ] Add to `AndroidManifest.xml`: `<meta-data android:name="com.google.android.geo.API_KEY" android:value="${MAPS_API_KEY}"/>`
- [ ] Wire into `NavHost`

#### Location Foreground Service
- [ ] `service/LocationForegroundService.kt`:
  - `onStartCommand()` → `startForeground(NOTIFICATION_ID, buildNotification())`
  - Coroutine loop: every 60s → `fusedLocationClient.getCurrentLocation()` → `bookingApi.postLocation()`
  - `onDestroy()` → cancel scope
  - `START_STICKY` return
- [ ] Declare in `AndroidManifest.xml`:
  ```xml
  <uses-permission android:name="android.permission.FOREGROUND_SERVICE"/>
  <uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION"/>
  <service android:name=".service.LocationForegroundService"
           android:foregroundServiceType="location"/>
  ```
- [ ] In `BookingDetailViewModel.updateStatus()`:
  - `IN_PROGRESS` → start service with `bookingId`
  - `COMPLETED` / `CANCELLED` → stop service

**Commit:** `feat: add map screen with status-coloured markers and location foreground service`

---

## BLOCK 17 — Firebase + Push Notifications
**Files:** `service/ServeEasyFirebaseService.kt`
**Goal:** FCM push notifications with deep links, Crashlytics, Analytics

### Tasks
- [ ] Create Firebase project at console.firebase.google.com
  - Add Android app: `com.serveasy.ops`
  - Download `google-services.json` → place in `app/` (already in .gitignore)
  - Enable: FCM, Crashlytics, Analytics
- [ ] Add `google-services` and `firebase-crashlytics` plugins to both `build.gradle.kts` files
- [ ] `service/ServeEasyFirebaseService.kt`:
  - `onNewToken(token)` → `bookingApi.registerFcmToken(mapOf("token" to token))`
  - `onMessageReceived(message)`:
    - Fetch booking from API → upsert Room
    - Build and show notification with deep link `PendingIntent`
    - Log Analytics event
- [ ] Create notification channels in `ServeEasyApp.onCreate()`:
  - `new_booking` channel (IMPORTANCE_HIGH)
  - `booking_cancelled` channel (IMPORTANCE_HIGH)
- [ ] `AndroidManifest.xml` — declare `ServeEasyFirebaseService`
- [ ] Add Analytics calls:
  - `booking_status_changed` (from BookingDetailViewModel)
  - `map_opened` (from MapViewModel)
  - `service_saved` (from Flutter bridge handler)
- [ ] Add `Firebase.crashlytics.recordException(e)` in all network catch blocks
- [ ] Add debug-only "Test Crash" button in a debug settings screen
- [ ] Android 13+ — ask `POST_NOTIFICATIONS` permission after login success
- [ ] Test: send test push from Firebase Console → notification appears → tap → opens booking detail

**Commit:** `feat: add Firebase FCM push notifications, Crashlytics error reporting, Analytics events`

---

## BLOCK 18 — Flutter Module (Service Catalogue)
**Files:** `flutter_catalogue/` + Android bridge files
**Goal:** Flutter add-to-app working with MethodChannel + EventChannel bridge

### Tasks

#### Flutter Module Setup
- [ ] Run: `flutter create --template=module flutter_catalogue`
- [ ] Add packages: `flutter pub add flutter_bloc equatable http`
- [ ] Wire Flutter into Android `settings.gradle.kts`

#### Bridge Files (Kotlin side)
- [ ] In `ServeEasyApp.kt` — cache `FlutterEngine` on startup
- [ ] Setup `MethodChannel("serveeasy/auth")`:
  - `getToken` → returns `tokenStore.getToken()`
  - `getBaseUrl` → returns `BuildConfig.BASE_URL`
- [ ] Setup `MethodChannel("serveeasy/events")`:
  - `serviceSaved` → refresh dashboard + log `service_saved` Analytics
- [ ] Setup `EventChannel("serveeasy/connectivity")`:
  - Stream: `{ connected: Boolean, pendingCount: Int }` using `combine()` of network + pending action count

#### Bridge Files (Dart side)
- [ ] `lib/bridge/auth_channel.dart` — `getToken()`, `getBaseUrl()` via MethodChannel
- [ ] `lib/bridge/connectivity_channel.dart` — stream from EventChannel
- [ ] `lib/bridge/events_channel.dart` — `notifyServiceSaved(id)` via MethodChannel

#### Flutter Screens + BLoC
- [ ] `lib/data/api_client.dart` — HTTP client using token from `AuthChannel`
- [ ] `lib/data/service_repository.dart` — `getServices()`, `createService()`, `updateService()`, `toggleActive()`
- [ ] `lib/features/service_list/` — BLoC + Screen (list + search field)
- [ ] `lib/features/service_detail/` — Screen (read-only detail)
- [ ] `lib/features/service_form/` — BLoC + Screen (create/edit form + activate toggle)
  - On save success: call `EventsChannel.notifyServiceSaved(id)` → Android refreshes
- [ ] `lib/app.dart` — `MaterialApp` with routes
- [ ] `lib/main.dart` — entry point

#### Android Integration
- [ ] `ui/catalogue/FlutterCatalogueScreen.kt` — Compose screen that launches `FlutterActivity` with cached engine
- [ ] Wire into `NavHost` for `Routes.FLUTTER_CATALOGUE`
- [ ] Test: tap "Service Catalogue" on Dashboard → Flutter opens → list shows mock services

**Commit:** `feat: add Flutter service catalogue with BLoC, cached engine, and MethodChannel+EventChannel bridge`

---

## BLOCK 19 — Tests
**Files:** `test/` + `androidTest/` + `flutter_catalogue/test/`
**Goal:** All minimum required tests passing

### Android Tests (Priority order — do in this sequence)
- [ ] `BookingStatusMachineTest.kt` — 9 cases ✅ (done in Block 4)
- [ ] `androidTest/.../BookingDaoTest.kt`:
  - In-memory Room DB
  - `insertAndObserveBooking()` — upsert → observe → verify
  - `statusCountFlow()` — multiple inserts → count matches
- [ ] `LoginViewModelTest.kt` (Turbine):
  - Successful login → `isLoginSuccess = true`
  - Wrong credentials → `errorMessage` set
  - Blank email → validation error
- [ ] `BookingRepositoryTest.kt` (MockK + Turbine):
  - `syncFromNetwork()` → upserts Room
  - `updateStatus()` with invalid transition → returns failure
- [ ] `BookingListScreenTest.kt` (Compose UI):
  - Filter chips displayed
  - Search input works

### Flutter Tests (minimum 2)
- [ ] `test/features/service_list/service_list_bloc_test.dart`:
  - `LoadServices` event → emits `ServiceListLoading` then `ServiceListLoaded`
- [ ] `test/features/service_form/service_form_bloc_test.dart`:
  - Empty name → emits `ServiceFormValidationError`
  - Valid form → emits `ServiceFormSaving` then `ServiceFormSaved`

### Run all tests
- [ ] `./gradlew test` → green ✅
- [ ] `./gradlew connectedAndroidTest` → green ✅
- [ ] `cd flutter_catalogue && flutter test` → green ✅

**Commit:** `test: add DAO test, ViewModel tests with Turbine, Compose UI test, Flutter widget tests`

---

## BLOCK 20 — Code Quality + Build
**Goal:** Lint clean, app tested on 2 emulators, signed AAB built

### Tasks
- [ ] Add `ktlint` plugin to project `build.gradle.kts`
- [ ] Run `./gradlew ktlintCheck` → fix all violations
- [ ] Run `flutter analyze` → "No issues found"
- [ ] Check StrictMode Logcat — fix any main-thread violations found
- [ ] Test on **API 26 emulator** (Pixel 2) — minSdk compatibility
- [ ] Test on **API 34 emulator** (Pixel 7) — latest behaviour
- [ ] Generate keystore:
  ```bash
  keytool -genkey -v -keystore serveeasy-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias serveeasy
  ```
- [ ] Add signing config to `app/build.gradle.kts` (reads from `local.properties`)
- [ ] Add keystore path/pass to `local.properties` (never commit)
- [ ] `./gradlew bundleStagingRelease` → AAB built ✅
- [ ] `./gradlew assembleMockDebug` → debug APK built ✅

**Commit:** `chore: fix ktlint violations, add signing config, build signed AAB`

---

## BLOCK 21 — README + Architecture Write-up
**File:** `README.md`
**Goal:** Reviewer can clone and run with zero guessing

### README Sections
- [ ] Versions table (Android Studio, JDK, Kotlin, Flutter, minSdk, targetSdk)
- [ ] Setup: Maps API key (local.properties entry)
- [ ] Setup: Firebase (steps to add google-services.json)
- [ ] Build commands (mock debug, staging release)
- [ ] How to send test push notification (Firebase Console steps)
- [ ] Architecture write-up (~half page):
  - Modules and package structure
  - Data flow: UI → ViewModel → Repository → Room/API
  - Offline strategy: optimistic update + WorkManager + 409 rollback
  - WebSocket: Room as truth, exponential backoff
  - Background work: foreground service for location, WorkManager for sync
  - Kotlin ↔ Flutter: MethodChannel (request/response) + EventChannel (stream)
- [ ] Mock credentials table
- [ ] Emulators tested on
- [ ] Known issues (if any)

**Commit:** `docs: add complete README with setup instructions and architecture write-up`

---

## BLOCK 22 — Screenshots + Screen Recording
**Goal:** Visual proof of key flows for reviewers

### Record these flows (keep under 3 min total)
- [ ] **Offline → sync flow**: WiFi off → change status (optimistic update) → WiFi on → WorkManager syncs
- [ ] **Map screen**: markers visible, coloured by status, tap marker → opens booking detail
- [ ] **Push notification**: receive notification → tap → deep links to booking detail
- [ ] **Flutter catalogue**: open → list → create service → activate toggle
- [ ] **Location sharing**: booking moves to IN_PROGRESS → ongoing notification appears

- [ ] Save to `screenshots/` folder in repo
- [ ] Add screenshot links to README

**Commit:** `chore: add screenshots and screen recording for submission`

---

## BLOCK 23 — GitHub Release + Final Submission
**Goal:** Clean public repo with release artifacts

### Tasks
- [ ] Final check: `git log --oneline` — all commits show YOUR name
- [ ] Final check: `google-services.json` NOT in repo
- [ ] Final check: `local.properties` NOT in repo
- [ ] Final check: `*.jks` NOT in repo
- [ ] Create GitHub Release:
  - Tag: `v1.0.0`
  - Attach: `app-mock-debug.apk`
  - Attach: `app-staging-release.aab`
  - Write brief release notes
- [ ] Verify README renders correctly on GitHub
- [ ] Push all tags:
  ```bash
  git tag v1.0.0
  git push && git push --tags
  ```

**Commit:** `chore: v1.0.0 submission release`

---

## BONUS — Do Only If Time Allows
- [ ] GitHub Actions CI (`.github/workflows/ci.yml`) — runs tests + builds APK on every push
- [ ] Jetpack Glance home screen widget showing pending booking count
- [ ] Refresh token via `OkHttp Authenticator` (more robust than interceptor)
- [ ] Baseline Profile for cold-start optimisation
- [ ] Multi-module Gradle (`:core`, `:feature-bookings`, `:flutter-catalogue`)
- [ ] Tablet / foldable adaptive layout for booking list + detail

---

## CUT LIST — If Running Out of Time
```
Cut first (all bonus):
- Glance widget
- Refresh token Authenticator
- GitHub Actions CI
- Crashlytics test crash button

Cut second (do minimum version):
- Flutter: list + create form only (skip edit + detail screens)
- Tests: status machine + 1 DAO test + 1 Flutter test only
- Map: static markers only (skip live user location update)

NEVER cut:
- Auth with encrypted token storage
- Status machine with unit tests
- Offline queue + WorkManager
- Flutter module with MethodChannel bridge
- Signed AAB build
- README with architecture write-up
```

---

## Mock Credentials
| Role  | Email            | Password |
|-------|------------------|----------|
| ADMIN | admin@test.com   | password |
| STAFF | staff@test.com   | password |

## API Endpoints Summary
| Method    | Endpoint                        | Purpose                        |
|-----------|---------------------------------|--------------------------------|
| POST      | /auth/login                     | Login → returns JWT            |
| GET       | /admin/bookings                 | Paginated bookings list        |
| GET       | /admin/bookings/{id}            | Booking detail + history       |
| PATCH     | /admin/bookings/{id}/status     | Update booking status          |
| POST      | /staff/location                 | Post location (IN_PROGRESS)    |
| POST      | /devices                        | Register FCM token             |
| GET       | /services                       | Service list                   |
| POST      | /services                       | Create service                 |
| PUT       | /services/{id}                  | Update service                 |
| PATCH     | /services/{id}/active           | Toggle active/inactive         |
| WS        | /ws/admin/bookings              | Live booking events            |

## Status Transition Rules
| From        | Allowed Next           |
|-------------|------------------------|
| PENDING     | CONFIRMED, CANCELLED   |
| CONFIRMED   | IN_PROGRESS, CANCELLED |
| IN_PROGRESS | COMPLETED              |
| COMPLETED   | — (final)              |
| CANCELLED   | — (final)              |
