# Architecture Design: Migrate BatteryBuddy from Flutter to Native Android (Kotlin)

**Epic**: epic-001 — Migrate BatteryBuddy from Flutter to Native Android (Kotlin)
**Status**: Draft
**Author**: ArchitectAgent
**Date**: 2026-06-03

---

## 1. System Overview

### 1.1 Purpose

BatteryBuddy is an Android-only utility app that monitors battery percentage while charging and displays a full-screen notification alert when the battery reaches 80%. The app runs as a foreground service to survive app backgrounding, uses BroadcastReceivers to detect charging state changes, and leverages Android's notification system for high-priority alerts.

### 1.2 Key Requirements

| Requirement | Decision |
|---|---|
| Language | Kotlin (no Java) |
| UI Framework | Jetpack Compose |
| Architecture | MVVM (ViewModel + Repository) |
| Background | Foreground Service (BatteryMonitorService) |
| State Persistence | SharedPreferences |
| Min SDK | 26 (Android 8.0 Oreo) |
| Target SDK | 34 (Android 14) |
| Build System | Gradle Kotlin DSL |
| Compose BOM | Latest stable (2024+) |
| Concurrency | Kotlin Coroutines + Flow |
| DI | Manual constructor injection |
| Target APK Size | < 10MB release |

---

## 2. Architecture Type Determination

**Verdict: Single-module Android application (Monolithic within the app module)**

This is an Android application, not a distributed system. The MVVM architecture provides clean separation of concerns within a single APK. Microservices, multi-module, or distributed patterns are not applicable — this is a standard Android app with one foreground service, two activities, and a handful of repositories.

---

## 3. Package Structure

```
android/app/src/main/
├── java/com/batterybuddy/                          # Root package
│   ├── BatteryBuddyApp.kt                          # Application class (init, DI setup)
│   ├── MainActivity.kt                             # Single Activity host for Compose
│   │
│   ├── ui/                                         # UI Layer (Compose Screens + ViewModels)
│   │   ├── home/
│   │   │   ├── HomeScreen.kt                       # @Composable home dashboard
│   │   │   ├── HomeViewModel.kt                    # ViewModel for home screen
│   │   │   └── components/
│   │   │       ├── BatteryIndicator.kt             # Circular battery gauge composable
│   │   │       ├── ChargingStatusLabel.kt          # "Charging" / "Not Charging" / "Full"
│   │   │       ├── MonitoringToggle.kt             # Switch to start/stop service
│   │   │       └── AppInfoFooter.kt                # Version + app name footer
│   │   └── alert/
│   │       ├── AlertActivity.kt                    # Full-screen intent activity (or Compose)
│   │       └── AlertViewModel.kt                   # ViewModel for alert activity
│   │
│   ├── service/                                    # Background Services
│   │   ├── BatteryMonitorService.kt                # Foreground service (core loop)
│   │   └── BatteryReceiver.kt                      # BroadcastReceivers (charging, battery change)
│   │
│   ├── data/                                       # Data Layer
│   │   ├── repository/
│   │   │   ├── BatteryRepository.kt                # Interface + impl for battery data
│   │   │   └── SettingsRepository.kt               # Interface + impl for preferences
│   │   ├── model/
│   │   │   ├── BatteryState.kt                     # Data class: level, charging status, etc.
│   │   │   └── ChargingSession.kt                  # Data class: session tracking state
│   │   └── source/
│   │       ├── BatteryDataSource.kt                # Wraps BatteryManager + sticky intent
│   │       └── PreferenceManager.kt                # Wraps SharedPreferences CRUD
│   │
│   ├── notification/                               # Notification Layer
│   │   ├── NotificationChannels.kt                 # Channel creation + constants
│   │   ├── NotificationHelper.kt                   # Build + show notifications
│   │   └── AlertManager.kt                         # Orchestrates full-screen intent logic
│   │
│   ├── permission/                                 # Permission Handling
│   │   └── PermissionManager.kt                    # Request + rationale + settings redirect
│   │
│   ├── alarm/                                      # AlarmManager Fallback
│   │   └── AlarmScheduler.kt                       # Exact alarm scheduling for heartbeat
│   │
│   └── di/                                         # Manual Dependency Injection
│       └── AppModule.kt                            # Singleton factory wiring
│
├── res/                                            # Resources
│   ├── drawable/                                   # Battery icons, app icon
│   ├── values/strings.xml                          # English strings only
│   ├── values/themes.xml                           # Base theme
│   └── mipmap-*/                                   # Launcher icons
│
├── AndroidManifest.xml                             # Manifest with permissions + service decl.
├── build.gradle.kts                                # App module build config
└── proguard-rules.pro                              # R8 keep rules (minimal)

android/
├── build.gradle.kts                                # Root build file
├── settings.gradle.kts                             # Project settings
├── gradle.properties                               # JVM + Android properties
├── gradle/
│   └── libs.versions.toml                          # Version catalog (dependencies)
└── local.properties                                # SDK location
```

---

## 4. Component Architecture — Detailed Layer Diagram

```
┌──────────────────────────────────────────────────────────────┐
│                     UI LAYER (Process: main)                  │
│                                                              │
│  ┌─────────────────────┐    ┌───────────────────────────┐    │
│  │    MainActivity      │    │     AlertActivity          │    │
│  │  (Compose Host)      │    │  (Full-Screen Intent)     │    │
│  │  - setContent {      │    │  - Shows battery alert    │    │
│  │      HomeScreen()    │    │  - Stop button            │    │
│  │    }                 │    │  - 30s auto-dismiss       │    │
│  └──────────┬───────────┘    └──────────┬────────────────┘    │
│             │                            │                     │
│  ┌──────────▼───────────┐    ┌──────────▼────────────────┐    │
│  │    HomeViewModel      │    │    AlertViewModel          │    │
│  │  - batteryState: StateFlow│  │  - dismiss()              │    │
│  │  - isMonitoring: StateFlow│  │  - stopMonitoring()      │    │
│  │  - toggleMonitoring()│    │  - autoDismissTimer()      │    │
│  │  - observeBattery()  │    │                            │    │
│  └──────────┬───────────┘    └──────────┬────────────────┘    │
│             │                            │                     │
├─────────────┼────────────────────────────┼─────────────────────┤
│             │      DOMAIN/REPOSITORY     │                     │
│  ┌──────────▼────────────────────────────▼────────────────┐   │
│  │                 BatteryRepository                       │   │
│  │  - getBatteryState(): Flow<BatteryState>                │   │
│  │  - observeChargingChanges(): Flow<Boolean>              │   │
│  │  - isAlertShownThisSession(): Boolean                   │   │
│  │  - markAlertShown()                                     │   │
│  │  - resetAlertSession()                                  │   │
│  └──────────┬──────────────────────────────────────┬───────┘   │
│             │                                      │           │
├─────────────┼──────────────────────────────────────┼───────────┤
│             │          DATA SOURCE LAYER           │           │
│  ┌──────────▼──────────────────────┐ ┌─────────────▼────────┐ │
│  │     BatteryDataSource           │ │   PreferenceManager  │ │
│  │  - getCurrentBatteryState()     │ │  - isAlertShown()    │ │
│  │  - registerBatteryReceiver()    │ │  - setAlertShown()   │ │
│  │  - unregisterReceiver()         │ │  - resetSession()    │ │
│  │  - batteryChanges: Flow         │ │  - isMonitoring()    │ │
│  └──────────┬──────────────────────┘ └─────────────┬────────┘ │
│             │                                      │           │
├─────────────┼──────────────────────────────────────┼───────────┤
│             │       PLATFORM / SERVICE LAYER       │           │
│  ┌──────────▼──────────────────────────────────────▼────────┐ │
│  │              BatteryMonitorService (Foreground)           │ │
│  │  - Monitors battery in background                        │ │
│  │  - Checks threshold (80%)                                │ │
│  │  - Triggers AlertManager                                 │ │
│  │  - Updates ongoing notification                          │ │
│  │  - Schedules AlarmManager heartbeat                       │ │
│  └──────────────────────────────────────────────────────────┘ │
│             │                                      │           │
│  ┌──────────▼──────────────────────┐ ┌─────────────▼────────┐ │
│  │   BatteryReceiver (Registered)  │ │   AlarmScheduler    │ │
│  │  - ACTION_POWER_CONNECTED       │ │  - scheduleNext()   │ │
│  │  - ACTION_POWER_DISCONNECTED    │ │  - cancel()         │ │
│  │  - ACTION_BATTERY_CHANGED       │ │  - onAlarm()        │ │
│  └─────────────────────────────────┘ └──────────────────────┘ │
│                                                              │
│  ┌──────────────────────────────────────────────────────────┐ │
│  │   NotificationChannels + NotificationHelper              │ │
│  │  - MONITORING_CHANNEL (low importance ongoing)           │ │
│  │  - ALERT_CHANNEL (high importance, full-screen intent)   │ │
│  └──────────────────────────────────────────────────────────┘ │
│                                                              │
│  ┌──────────────────────────────────────────────────────────┐ │
│  │   PermissionManager                                       │ │
│  │  - requestPostNotifications()                             │ │
│  │  - requestUseFullScreenIntent()                           │ │
│  │  - openAppSettings()                                      │ │
│  └──────────────────────────────────────────────────────────┘ │
└──────────────────────────────────────────────────────────────┘
```

---

## 5. Data Flow: Battery Monitoring

### 5.1 BroadcastReceiver → Repository → ViewModel → UI

```
┌──────────┐   ACTION_BATTERY_CHANGED    ┌──────────────────┐
│ Android  │────────────────────────────► │ BatteryReceiver  │
│ System   │   (sticky intent)            │ (BroadcastReceiver)│
│          │                              │                  │
│          │                              │ onReceive()      │
└──────────┘                              └────────┬─────────┘
                                                   │
                                                   │ Extracts:
                                                   │ - level (int)
                                                   │ - scale (int)
                                                   │ - status (int)
                                                   │ - plugged (int)
                                                   ▼
                                          ┌──────────────────┐
                                          │ BatteryDataSource │
                                          │                  │
                                          │ Converts intent  │
                                          │ to BatteryState  │
                                          │ data class       │
                                          │                  │
                                          │ Emits via        │
                                          │ SharedFlow       │
                                          └────────┬─────────┘
                                                   │
                                                   │ Flow<BatteryState>
                                                   ▼
                                          ┌──────────────────┐
                                          │ BatteryRepository │
                                          │                  │
                                          │ May transform /  │
                                          │ combine flows    │
                                          │                  │
                                          │ Apply session    │
                                          │ tracking logic   │
                                          └────────┬─────────┘
                                                   │
                                                   │ Flow<BatteryState>
                                                   ▼
                                          ┌──────────────────┐
                                          │ HomeViewModel    │
                                          │                  │
                                          │ stateIn(scope)   │
                                          │ → StateFlow      │
                                          │                  │
                                          │ Expose to UI    │
                                          └────────┬─────────┘
                                                   │
                                                   │ collectAsState()
                                                   ▼
                                          ┌──────────────────┐
                                          │ HomeScreen      │
                                          │ (Composable)    │
                                          │                  │
                                          │ Re-renders on   │
                                          │ state change    │
                                          └──────────────────┘
```

**Key Design Decisions:**

| Decision | Rationale |
|---|---|
| `SharedFlow` from DataSource (not `StateFlow`) | Battery updates are discrete events; no need for replay-on-subscribe. ViewModel converts to `StateFlow` via `stateIn` |
| BroadcastReceiver registered in Service | The foreground service owns the receiver lifecycle. When service is destroyed, receiver is unregistered. |
| No Room/DB | Battery state is ephemeral. Only session tracking needs persistence. SharedPreferences is sufficient. |
| Flow-based architecture | Coroutines + Flow aligns with modern Android architecture. Simplifies testing and lifecycle management. |

### 5.2 Flow Signatures

```kotlin
// BatteryDataSource.kt
fun observeBatteryState(): SharedFlow<BatteryState>
fun getCurrentBatteryState(): BatteryState  // One-shot from sticky intent

// BatteryRepository.kt
fun batteryState: Flow<BatteryState>         // Continuous monitoring stream
fun chargingState: Flow<Boolean>             // true = charging, false = not charging
suspend fun isAlertShownThisSession(): Boolean
suspend fun markAlertShown()
suspend fun resetAlertSession()

// HomeViewModel.kt
val batteryState: StateFlow<BatteryState>    // UI state
val isMonitoring: StateFlow<Boolean>         // Service running state
fun toggleMonitoring()
```

---

## 6. Data Flow: Alert Triggering

### 6.1 Threshold Detection → Notification → Alert Activity

```
┌──────────────────────────────────────────────────────────┐
│              BatteryMonitorService                       │
│                                                          │
│  Collects batteryState flow                              │
│  Filters: isCharging && level >= 80                      │
│  Checks: alertNotShownThisSession()                      │
│  If threshold met:                                       │
│    1. Mark session alert shown                           │
│    2. Build high-priority notification                   │
│    3. Attach PendingIntent to AlertActivity              │
│    4. Use full-screen intent notification                │
│    5. Wake screen via FLAG_ACTIVITY_NEW_TASK             │
└──────────────────────────┬───────────────────────────────┘
                           │
                           │ NotificationManager.notify()
                           ▼
┌──────────────────────────────────────────────────────────┐
│              System Notification Tray                    │
│                                                          │
│  Receives high-priority notification                     │
│  with fullScreenIntent set                               │
│  → Displays heads-up notification                        │
│  → Opens AlertActivity (if full-screen intent allowed)   │
└──────────────────────────┬───────────────────────────────┘
                           │
                           │ Intent opens activity
                           ▼
┌──────────────────────────────────────────────────────────┐
│              AlertActivity                                │
│                                                          │
│  - Large battery percentage display                       │
│  - "Unplug your charger!" message                        │
│  - STOP button → dismiss + mark cancelled                │
│  - 30-second auto-dismiss via coroutine delay            │
│  - Screen wake: FLAG_ACTIVITY_NEW_TASK |                 │
│                 FLAG_ACTIVITY_SINGLE_TOP                  │
│  - FLAG_SHOW_WHEN_LOCKED + FLAG_TURN_SCREEN_ON           │
└──────────────────────────────────────────────────────────┘
```

**Alert Activity Flags:**
```kotlin
Intent.FLAG_ACTIVITY_NEW_TASK or
Intent.FLAG_ACTIVITY_SINGLE_TOP or
Intent.FLAG_ACTIVITY_CLEAR_TOP
// Window flags set in AlertActivity.onCreate():
window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
window.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
```

---

## 7. Service Lifecycle

### 7.1 BatteryMonitorService State Machine

```
                    ┌──────────────┐
                    │   Stopped    │
                    │ (not created)│
                    └──────┬───────┘
                           │ startForegroundService()
                           ▼
                    ┌──────────────┐
                    │  Starting    │
                    │ onCreate()   │
                    │ - create     │
                    │   notification│
                    │   channel    │
                    │ - register   │
                    │   receivers  │
                    │ - start      │
                    │   alarm      │
                    └──────┬───────┘
                           │ onStartCommand()
                           ▼
                    ┌──────────────┐
              ┌────►│   Running    │◄────┐
              │     │ - monitoring │     │
              │     │ - collect    │     │
              │     │   battery    │     │
              │     │   flow       │     │
              │     │ - update notif│     │
              │     │ - check      │     │
              │     │   threshold  │     │
              │     └──────┬───────┘     │
              │            │             │
              │   onDestroy()│           │ System kills
              │            ▼             │ (DOZE/low mem)
              │     ┌──────────────┐     │
              │     │  Destroyed   │─────┘
              │     │ - unregister │  AlarmManager
              │     │   receivers  │  fires → reboots
              │     │ - cancel     │  service
              │     │   alarm      │
              │     │ - stop       │
              │     │   foreground │
              │     └──────────────┘
              │
              │ User stops monitoring via UI:
              │ HomeViewModel.toggleMonitoring(false)
              │ → Context.stopService(intent)
              │ → onDestroy()
              └─────────────────────────────────
```

### 7.2 Android Background Execution Limits

| Android Version | Constraint | Mitigation |
|---|---|---|
| API 26+ (Oreo) | Background service restrictions | Must use `startForegroundService()` with visible notification within ~5 seconds |
| API 26+ | Implicit broadcast limits | Register receivers explicitly via `registerReceiver()` (not manifest-declared for battery events) |
| API 28+ (Pie) | App standby bucket restrictions | Use `AlarmManager.setExactAndAllowWhileIdle()` for heartbeat |
| API 31+ (12) | Foreground service type required | Declare `foregroundServiceType="specialUse"` in manifest |
| API 34+ (14) | Full-screen intent permission required | Request `USE_FULL_SCREEN_INTENT` at runtime |
| DOZE mode | No network/alarms during deep doze | `setAndAllowWhileIdle()` bypasses doze for exact alarms |

### 7.3 BatteryMonitorService Key Behaviors

```kotlin
override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
        ACTION_START_MONITORING -> startMonitoring()
        ACTION_STOP_MONITORING -> stopSelf()
        ACTION_ALARM_HEARTBEAT -> restartMonitoring()  // Re-register receivers
    }
    return START_STICKY  // Restart if killed, with null intent
}

override fun onDestroy() {
    // Save alert session state (don't reset — persists across restarts)
    // Schedule alarm for next monitoring window
    alarmScheduler.scheduleNext(/* 15 minute check */)
    batteryReceiver.unregister()
    super.onDestroy()
}
```

---

## 8. Permission Handling Strategy & State Machine

### 8.1 Permission Dependencies

| Feature | Permission Required | Since API |
|---|---|---|
| Foreground service notification | `POST_NOTIFICATIONS` | 33 (Android 13) |
| Full-screen alert | `USE_FULL_SCREEN_INTENT` | 34 (Android 14) |
| Foreground service | `FOREGROUND_SERVICE` | 28 (but works from 26) |
| Alarm heartbeat | `SCHEDULE_EXACT_ALARM` | 31 (Android 12) |

### 8.2 Permission State Machine

```
                  ┌─────────────────────┐
                  │   App Launched       │
                  └──────────┬──────────┘
                             │
                             ▼
               ┌─────────────────────────┐
               │  Check Permissions      │
               │  - Have POST_NOTIFICATIONS?│
               │  - Have USE_FULL_SCREEN? │
               └──────────┬──────────────┘
                          │
            ┌─────────────┴─────────────┐
            │                           │
            ▼                           ▼
   ┌────────────────┐        ┌────────────────────┐
   │  All Granted    │        │  Missing Some      │
   │  → Enable UI    │        │  → Show rationale  │
   └────────────────┘        │    dialog          │
                             └──────────┬─────────┘
                                        │ User taps "Allow"
                                        ▼
                             ┌────────────────────┐
                             │  System Dialog     │
                             │  appears           │
                             └──────────┬─────────┘
                              ┌─────────┴──────────┐
                              │                     │
                              ▼                     ▼
                     ┌──────────────┐    ┌────────────────┐
                     │  Granted      │    │  Denied        │
                     │  → Proceed    │    │  → Check       │
                     └──────────────┘    │    shouldShow   │
                                         │    Request      │
                                         └────────┬───────┘
                                           ┌──────┴────────┐
                                           │                │
                                           ▼                ▼
                                  ┌──────────────┐  ┌──────────────┐
                                  │ Show Re-      │  │ Never Show   │
                                  │ request       │  │ Again        │
                                  │ (rationale)   │  │ → Redirect   │
                                  └──────────────┘  │   to Settings │
                                                     └──────────────┘
```

### 8.3 PermissionManager Interface

```kotlin
class PermissionManager(private val context: Context) {
    fun hasPostNotifications(): Boolean
    fun hasUseFullScreenIntent(): Boolean
    fun requestPostNotifications(activity: Activity, requestCode: Int)
    fun requestUseFullScreenIntent(activity: Activity, requestCode: Int)
    fun shouldShowRationale(permission: String): Boolean
    fun openAppSettings(activity: Activity)
}
```

---

## 9. Once-Per-Session Alert State Machine

```
                  ┌──────────────────────────┐
                  │  Initial State           │
                  │  alertShown = false      │
                  └──────────┬───────────────┘
                             │
                             │ Device plugged in + charging
                             ▼
                  ┌──────────────────────────┐
                  │  Session Active          │
                  │  alertShown = false      │
                  │  Monitoring battery      │
                  └──────────┬───────────────┘
                             │
                  ┌──────────┴──────────┐
                  │                     │
                  ▼                     ▼
        ┌─────────────────┐   ┌──────────────────┐
        │ Battery < 80%   │   │ Battery >= 80%  │
        │ Keep monitoring │   │                  │
        └─────────────────┘   └────────┬─────────┘
                                       │
                                       ▼
                          ┌────────────────────────┐
                          │ Alert Triggered        │
                          │ alertShown = true      │
                          │ Show full-screen alert │
                          │ Start 30s auto-dismiss │
                          └──────────┬─────────────┘
                                     │
                    ┌────────────────┼─────────────────┐
                    │                │                  │
                    ▼                ▼                  ▼
           ┌──────────────┐ ┌──────────────┐ ┌──────────────┐
           │ User taps    │ │ 30s timeout  │ │ User taps   │
           │ STOP         │ │ auto-dismiss │ │ DISMISS     │
           │ → Cancel     │ │ → Dismiss    │ │ → Dismiss   │
           │   session    │ │   session    │ │   session   │
           │   alertShown │ │   remains    │ │   remains   │
           │   = false    │ │   true       │ │   true      │
           └──────┬───────┘ └──────┬───────┘ └──────┬───────┘
                  │                │                  │
                  └────────────────┼──────────────────┘
                                   │
                                   ▼
                    ┌──────────────────────────────┐
                    │  Alert Resolved              │
                    │  alertShown = true           │
                    │  Continue monitoring         │
                    │  (but won't alert again)     │
                    └──────────────┬───────────────┘
                                   │
                    ┌──────────────┴───────────────┐
                    │                              │
                    ▼                              ▼
           ┌────────────────┐           ┌──────────────────┐
           │ Disconnected   │           │ Battery drops    │
           │ → Reset        │           │ below 80%        │
           │   alertShown   │           │ → Reset          │
           │   = false      │           │   alertShown     │
           └────────────────┘           │   = false        │
                                        └──────────────────┘
```

### 9.1 Session State Persistence

```kotlin
// SharedPreferences keys
const val KEY_ALERT_SHOWN = "alert_shown_for_session"
const val KEY_IS_CHARGING = "is_currently_charging"
const val KEY_MONITORING_ENABLED = "monitoring_enabled"

// PreferenceManager.kt
class PreferenceManager(context: Context) {
    private val prefs = context.getSharedPreferences("batterybuddy", Context.MODE_PRIVATE)

    var isAlertShownForSession: Boolean
        get() = prefs.getBoolean(KEY_ALERT_SHOWN, false)
        set(value) = prefs.edit().putBoolean(KEY_ALERT_SHOWN, value).apply()

    var isCharging: Boolean
        get() = prefs.getBoolean(KEY_IS_CHARGING, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_CHARGING, value).apply()

    var isMonitoringEnabled: Boolean
        get() = prefs.getBoolean(KEY_MONITORING_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_MONITORING_ENABLED, value).apply()

    fun resetAlertSession() {
        prefs.edit().putBoolean(KEY_ALERT_SHOWN, false).apply()
    }
}
```

---

## 10. Navigation / Routing Design

### 10.1 App Navigation Structure

```
┌─────────────────────┐
│   App Launch        │
│                     │
│  ┌─────────────────┐│
│  │ Splash/Init     ││  (optional — check permissions)
│  │ Check perms     ││
│  │ → MainActivity  ││
│  └─────────────────┘│
└─────────────────────┘
         │
         ▼
┌─────────────────────────────────────┐
│         MainActivity                │
│  ┌───────────────────────────────┐  │
│  │       HomeScreen              │  │
│  │                               │  │
│  │  ┌─────────────────────┐      │  │
│  │  │  BatteryIndicator   │      │  │
│  │  │  (circular gauge)   │      │  │
│  │  └─────────────────────┘      │  │
│  │  ┌─────────────────────┐      │  │
│  │  │  ChargingStatus     │      │  │
│  │  └─────────────────────┘      │  │
│  │  ┌─────────────────────┐      │  │
│  │  │  MonitoringToggle   │      │  │
│  │  └─────────────────────┘      │  │
│  │  ┌─────────────────────┐      │  │
│  │  │  AppInfoFooter      │      │  │
│  │  └─────────────────────┘      │  │
│  └───────────────────────────────┘  │
└─────────────────────────────────────┘
         │
         │ Full-screen intent triggered
         ▼
┌─────────────────────────────────────┐
│         AlertActivity               │
│  ┌───────────────────────────────┐  │
│  │  Large battery display (80%+) │  │
│  │  "Unplug your charger!"      │  │
│  │  [STOP] button                │  │
│  │  Auto-dismiss in 30s         │  │
│  └───────────────────────────────┘  │
└─────────────────────────────────────┘
```

### 10.2 Navigation Decision

There are only **two screens** — no complex navigation graph is needed. The app uses:

1. **MainActivity**: Single activity hosting Compose UI (home dashboard). Launcher activity.
2. **AlertActivity**: Standalone activity launched via full-screen intent PendingIntent from notification.

No navigation library (NavHost, etc.) is required — the app is too simple for it. The AlertActivity is launched directly via Intent from the notification system, not from user navigation.

---

## 11. Key Class Responsibilities & Interfaces

### 11.1 `BatteryDataSource.kt`

```kotlin
class BatteryDataSource(private val context: Context) {
    // Returns current battery state from sticky intent (one-shot)
    fun getCurrentBatteryState(): BatteryState

    // Returns a SharedFlow that emits on each ACTION_BATTERY_CHANGED
    fun observeBatteryChanges(): SharedFlow<BatteryState>

    // Receiver management (called by service)
    fun registerBatteryReceiver(receiver: BroadcastReceiver)
    fun unregisterReceiver(receiver: BroadcastReceiver)
}
```

### 11.2 `BatteryRepository.kt`

```kotlin
class BatteryRepository(
    private val batteryDataSource: BatteryDataSource,
    private val preferenceManager: PreferenceManager,
    private val scope: CoroutineScope  // Service scope or ViewModel scope
) {
    // Main battery monitoring flow
    val batteryState: SharedFlow<BatteryState>

    // Charging state changes (true/false transitions)
    val chargingState: Flow<Boolean>

    // Session tracking
    suspend fun isAlertShownThisSession(): Boolean
    suspend fun markAlertShown()
    suspend fun resetAlertSession()
    suspend fun isCharging(): Boolean
    suspend fun setChargingStatus(charging: Boolean)
}
```

### 11.3 `BatteryMonitorService.kt`

```kotlin
class BatteryMonitorService : Service() {
    // Constants
    companion object {
        const val ACTION_START_MONITORING = "com.batterybuddy.action.START_MONITORING"
        const val ACTION_STOP_MONITORING = "com.batterybuddy.action.STOP_MONITORING"
        const val ACTION_ALARM_HEARTBEAT = "com.batterybuddy.action.ALARM_HEARTBEAT"
        const val NOTIFICATION_ID = 1
    }

    // Lifecycle
    override fun onCreate(): Unit
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int
    override fun onDestroy(): Unit
    override fun onBind(intent: Intent?): IBinder? = null

    // Internal
    private fun startMonitoring()
    private fun stopMonitoring()
    private fun checkThresholdAndAlert(batteryState: BatteryState)
    private fun updateOngoingNotification(batteryState: BatteryState)
    private fun createNotificationChannel()
    private fun buildOngoingNotification(batteryState: BatteryState): Notification
}
```

### 11.4 `HomeViewModel.kt`

```kotlin
class HomeViewModel(
    private val batteryRepository: BatteryRepository,
    private val permissionManager: PermissionManager,
    private val context: Context  // For starting service
) : ViewModel() {
    val batteryState: StateFlow<BatteryState>
    val isMonitoring: StateFlow<Boolean>
    val permissionState: StateFlow<PermissionState>

    fun toggleMonitoring()
    fun requestPermissions(activity: Activity)
    fun openSettings(activity: Activity)
}

sealed class PermissionState {
    object Granted : PermissionState()
    object Needed : PermissionState()
    data class Rationale(val permission: String) : PermissionState()
    data class Denied(val permission: String) : PermissionState()
}
```

### 11.5 `AlertViewModel.kt`

```kotlin
class AlertViewModel(
    private val batteryRepository: BatteryRepository,
    private val context: Context
) : ViewModel() {
    val batteryPercentage: StateFlow<Int>
    val remainingSeconds: StateFlow<Int>

    fun dismiss()
    fun stopAndCancelSession()  // Also resets alertShown for next session
    fun startAutoDismissTimer(delayMs: Long = 30_000L)
}
```

### 11.6 `NotificationHelper.kt`

```kotlin
class NotificationHelper(private val context: Context) {
    fun createChannels()  // Called once in Application.onCreate()

    fun buildMonitoringNotification(batteryState: BatteryState): Notification
    fun buildAlertNotification(batteryState: BatteryState): Notification
    fun showAlertNotification(notification: Notification)
    fun cancelAlertNotification()
}
```

### 11.7 `PermissionManager.kt`

```kotlin
class PermissionManager(private val context: Context) {
    fun hasPostNotifications(): Boolean
    fun hasUseFullScreenIntent(): Boolean
    fun hasExactAlarmPermission(): Boolean
    fun requestPostNotifications(activity: Activity, requestCode: Int)
    fun requestUseFullScreenIntent(activity: Activity, requestCode: Int)
    fun shouldShowRationale(permission: String): Boolean
    fun openAppSettings(activity: Activity)
}
```

### 11.8 `AlarmScheduler.kt`

```kotlin
class AlarmScheduler(private val context: Context) {
    fun scheduleHeartbeat(intervalMs: Long = 900_000L)  // 15 min default
    fun cancelHeartbeat()
    fun onAlarmTriggered()  // Called from BroadcastReceiver

    companion object {
        const val ACTION_ALARM_HEARTBEAT = "com.batterybuddy.action.ALARM_HEARTBEAT"
        const val ALARM_REQUEST_CODE = 1001
    }
}
```

---

## 12. Notification Channel Configuration

### 12.1 Channel Definitions

```kotlin
object NotificationChannels {
    const val MONITORING_CHANNEL_ID = "battery_monitoring"
    const val ALERT_CHANNEL_ID = "battery_alert"
    const val MONITORING_CHANNEL_NAME = "Battery Monitoring"
    const val ALERT_CHANNEL_NAME = "Battery Alerts"

    fun createChannels(context: Context) {
        val channels = listOf(
            NotificationChannel(
                MONITORING_CHANNEL_ID,
                MONITORING_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW   // No sound, no heads-up
            ).apply {
                description = "Shows current battery percentage while monitoring"
                setShowBadge(false)
            },
            NotificationChannel(
                ALERT_CHANNEL_ID,
                ALERT_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH   // Heads-up, sound, full-screen intent
            ).apply {
                description = "Alerts when battery reaches 80%"
                enableVibration(true)
                setShowBadge(true)
            }
        )
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(channels)
    }
}
```

---

## 13. Error Handling Strategy

| Scenario | Behavior | Mitigation |
|---|---|---|
| **Service killed by system** (DOZE, low memory) | `onDestroy()` called, receivers unregistered | `AlarmScheduler` fires after 15 min → re-registers receivers via `ACTION_ALARM_HEARTBEAT` intent to service |
| **Service killed, no AlarmManager** (aggressive OEM) | No battery updates until user opens app | Monitor via `onStartCommand(START_STICKY)` — restart when user opens app, HomeScreen re-checks battery |
| **POST_NOTIFICATIONS denied** | Foreground service cannot show notification → `SecurityException` | Check permission before `startForeground()`; if denied, degrade to background work only (show rationale) |
| **USE_FULL_SCREEN_INTENT denied** | Alert notification shows as heads-up but not full-screen | Graceful degradation — notification still appears, just without screen wake. AlertActivity still launches when user taps notification |
| **User denies permanently** | `shouldShowRequestPermissionRationale()` returns false | Show dialog with "Open Settings" button directing to app permission page |
| **Exact alarm not permitted** (API 31+) | `setExact()` throws `SecurityException` | Use `canScheduleExactAlarms()` check; fallback to `setWindow()` (inexact) |
| **Broadcast receiver not registered** (service killed) | No battery updates | AlarmManager heartbeat re-initializes; user reopening app also re-initializes |
| **SharedPreferences corruption** | `PreferenceManager` returns defaults | All reads have defaults (`false`, `0`); no crash possible from missing keys |
| **Race condition: alert shown while 30s timer running** | User sees duplicate alerts | Guard with atomic `AtomicBoolean` in `AlertManager` — `isAlertActive` prevents concurrent alerts |

---

## 14. Build Configuration

### 14.1 App `build.gradle.kts`

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")  // Compose compiler plugin (K2)
}

android {
    namespace = "com.batterybuddy"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.batterybuddy"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "2.0.0-native"

        // Keep only english resources
        resourceConfigurations += listOf("en")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // For smaller APK: only arm64-v8a (covers 95%+ of modern devices)
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a")
            isUniversalApk = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    // Compose BOM (latest stable as of 2026)
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.13.1")

    // Debug only
    debugImplementation("androidx.compose.ui:ui-tooling")
}
```

### 14.2 ProGuard Rules

```
# Keep notification-related classes
-keep class com.batterybuddy.notification.** { *; }
-keep class com.batterybuddy.service.** { *; }

# Keep serialized data classes (SharedPreferences values)
-keep class com.batterybuddy.data.model.** { *; }

# Keep enum values
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Compose
-dontwarn androidx.compose.**
```

### 14.3 `gradle.properties`

```properties
org.gradle.jvmargs=-Xmx2G -XX:MaxMetaspaceSize=1G
android.useAndroidX=true
android.enableJetifier=false
kotlin.code.style=official
android.nonTransitiveRClass=true
```

---

## 15. Concurrency Strategy

### 15.1 Scope Ownership

| Component | CoroutineScope | Lifetime |
|---|---|---|
| `BatteryMonitorService` | `lifecycleScope` or custom `supervisorScope` | Service onCreate → onDestroy |
| `HomeViewModel` | `viewModelScope` (auto-cancelled on clear) | ViewModel lifecycle |
| `AlertViewModel` | `viewModelScope` | AlertActivity lifecycle |
| `BatteryRepository` | Receives scope from owner (service or ViewModel) | Matches owner |

### 15.2 Threading Model

- **Main thread**: Compose UI, ViewModel state updates (`StateFlow` collection)
- **Main thread**: BroadcastReceiver `onReceive()` (it runs on main thread by default — move processing off via `Flow`)
- **IO dispatcher**: SharedPreferences read/writes via `Dispatchers.IO`
- **Service main thread**: Coroutine collection in service uses `Dispatchers.Default` for computation

```kotlin
// In BatteryMonitorService:
serviceScope.launch(Dispatchers.Default) {
    batteryRepository.batteryState.collect { state ->
        checkThresholdAndAlert(state)
        updateOngoingNotification(state)
    }
}
```

---

## 16. Risk Assessment & Mitigations

| Risk | Probability | Impact | Mitigation |
|---|---|---|---|
| **Service killed on aggressive OEM** (Xiaomi, Huawei, OnePlus) | High | Medium | AlarmManager heartbeat every 15 min + user education to disable battery optimization for app |
| **Full-screen intent blocked by Android 14+** | Medium | Medium | Runtime permission request; graceful degradation to heads-up notification |
| **POST_NOTIFICATIONS denied on first launch** | High | Low | Show rationale dialog before request; if denied, show settings redirect |
| **Missing features compared to Flutter original** | Medium | High | Cross-reference Flutter app behavior during acceptance testing; keep original codebase as reference |
| **Battery monitoring stops in DOZE mode** | High | Medium | AlarmManager.setExactAndAllowWhileIdle() ensures periodic wakeup |
| **APK size exceeds 10MB** | Low | Medium | ABI split (arm64-v8a only), resource shrinking, R8 minification, English-only resources |
| **Compose BOM version conflicts** | Low | Low | Use `platform()` dependency for BOM; avoid mixing Compose versions |
| **Permission request in wrong lifecycle state** | Medium | Low | All permission requests initiated from Activity using `registerForActivityResult` |
| **Race condition: alert fired twice** | Low | Low | `AtomicBoolean` guard in service + SharedPreferences check before alerting |
| **User revokes permissions while monitoring** | Low | Medium | Service handles `SecurityException` in notification calls; fallback to silent monitoring |

---

## 17. SLOs & Performance Targets

| Metric | Target | Measurement |
|---|---|---|
| Release APK size | < 10MB | `apkanalyzer apk summary build/outputs/apk/release/*.apk` |
| Debug APK size | < 15MB | Same tool |
| Service startup time | < 500ms | `Log.d` timestamp in `onCreate()` |
| Alert trigger latency | < 2s from battery change | Log in `onReceive()` → `checkThresholdAndAlert()` |
| Memory usage (idle) | < 50MB | Android Profiler or `adb shell dumpsys meminfo` |
| Battery drain impact | < 1% per hour | Measure with `batterystats` or AccuBattery |

---

## 18. Dependencies Summary

### Runtime Dependencies
```
androidx.compose:compose-bom:2024.12.01  (platform)
├── androidx.compose.ui:ui
├── androidx.compose.ui:ui-graphics
├── androidx.compose.ui:ui-tooling-preview
├── androidx.compose.material3:material3
├── androidx.compose.foundation:foundation
androidx.activity:activity-compose:1.9.3
androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7
androidx.lifecycle:lifecycle-runtime-compose:2.8.7
androidx.core:core-ktx:1.13.1
```

### Debug Dependencies
```
androidx.compose.ui:ui-tooling
```

### Plugins
```
com.android.application (AGP 8.7.0+)
org.jetbrains.kotlin.android (Kotlin 2.0+)
org.jetbrains.kotlin.plugin.compose (Kotlin 2.0+)
```

**No other runtime dependencies.** No Hilt, Dagger, Retrofit, OkHttp, Room, WorkManager, or third-party libraries. This keeps APK size minimal and avoids dependency complexity.

---

## 19. Architecture Decision Records

### ADR-001: No Navigation Library
**Context**: App has only 2 screens (Home + Alert).  
**Decision**: Avoid NavHost, Jetpack Navigation, or any routing library. AlertActivity is launched via notification PendingIntent directly.  
**Consequence**: Simpler code, fewer dependencies. No navigation graph to maintain.

### ADR-002: No WorkManager
**Context**: Battery monitoring requires continuous real-time updates, not periodic work.  
**Decision**: Use Foreground Service + BroadcastReceivers. WorkManager is designed for deferrable, guaranteed work — not real-time monitoring.  
**Consequence**: More battery drain during monitoring (acceptable — user opts in). Service can be killed by system; mitigated by AlarmManager.

### ADR-003: SharedPreferences over DataStore
**Context**: Only 3 boolean values need persistence.  
**Decision**: SharedPreferences (not DataStore, not Room). DataStore adds complexity (coroutines, error handling) for trivial state.  
**Consequence**: Synchronous reads (acceptable on main thread for 3 booleans). No coroutine overhead for preference access.

### ADR-004: Manual DI over Hilt/Dagger
**Context**: ~8 classes in DI graph.  
**Decision**: Manual constructor injection via `AppModule` singleton factory. Hilt/Dagger adds APK size and annotation processing overhead.  
**Consequence**: More boilerplate in `AppModule.kt`, but full compile-time safety without annotation processors.

### ADR-005: Kotlin Flow over LiveData
**Context**: MVVM architecture with service-level event streams.  
**Decision**: Use Kotlin Coroutines + Flow for all reactive streams. LiveData is tightly coupled to Android lifecycle; Flow is lifecycle-agnostic.  
**Consequence**: Services can safely collect flows. ViewModel converts SharedFlow to StateFlow for UI. Simpler testing.

---

## 20. Next Steps

1. Review and approve this architecture design
2. Proceed to implementation using `/product/specs/spec-001-native-android-migration.md`
3. Implementation order (recommended):
   - Phase 1: Project skeleton, package structure, manifest, build config
   - Phase 2: Data layer (BatteryDataSource, PreferenceManager, models)
   - Phase 3: Repository layer (BatteryRepository, SettingsRepository)
   - Phase 4: Notification system (Channels, Helper, AlertManager)
   - Phase 5: Service layer (BatteryMonitorService, BatteryReceiver)
   - Phase 6: Permission handling
   - Phase 7: UI layer (HomeScreen, HomeViewModel)
   - Phase 8: Alert activity (AlertActivity, AlertViewModel)
   - Phase 9: AlarmManager fallback
   - Phase 10: Polish, proguard, ABI splits, size optimization
4. Use `/design-api` for detailed API contracts if needed
5. Use `/implement` for TDD-based implementation
6. Use `/code-review` for PR review before merge
