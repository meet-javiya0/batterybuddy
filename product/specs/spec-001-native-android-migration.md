---
id: spec-001
title: Native Android (Kotlin + Jetpack Compose) Migration — Implementation Spec
epic: epic-001
status: draft
author: ArchitectAgent
created: 2026-06-03
updated: 2026-06-03
related_specs: []
---

## 1. Overview

Implementation specification for rewriting BatteryBuddy from Flutter to native Android (Kotlin + Jetpack Compose). This document provides exact package names, class names, file-by-file content descriptions, Gradle dependency versions, notification configurations, intent actions, screen specifications, method signatures, and implementation order.

---

## 2. Project Identity

| Property | Value |
|---|---|
| Application ID | `com.batterybuddy` |
| App Name | Battery Buddy |
| Package Name | `com.batterybuddy` |
| Min SDK | 26 (Android 8.0 Oreo) |
| Target SDK | 34 (Android 14) |
| Version Code | 2 |
| Version Name | 2.0.0-native |

---

## 3. Gradle Configuration

### 3.1 Root `settings.gradle.kts`

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "BatteryBuddy"
include(":app")
```

### 3.2 Root `build.gradle.kts`

```kotlin
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}
```

### 3.3 App `build.gradle.kts`

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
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
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
        }
    }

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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.runtime:runtime-livedata")

    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.13.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
```

### 3.4 ProGuard (`proguard-rules.pro`)

```
# Keep app classes (all)
-keep class com.batterybuddy.** { *; }

# Kotlin coroutines
-dontwarn kotlinx.coroutines.**
-keep class kotlinx.coroutines.** { *; }

# Compose
-dontwarn androidx.compose.**
```

---

## 4. Complete File Manifest

Below is every file to be created, organized by package, with a description of its contents.

### 4.1 DI Layer

| # | File | Description |
|---|---|---|
| 1 | `com/batterybuddy/di/AppModule.kt` | Singleton factory. Creates and wires all dependencies: `PreferenceManager`, `BatteryDataSource`, `BatteryRepository`, `NotificationHelper`, `PermissionManager`, `AlarmScheduler`. Provides `get()` methods for each. Initialized in `Application.onCreate()`. |

**AppModule.kt** contents:
```kotlin
package com.batterybuddy.di

import android.content.Context
import com.batterybuddy.alarm.AlarmScheduler
import com.batterybuddy.data.repository.BatteryRepository
import com.batterybuddy.data.source.BatteryDataSource
import com.batterybuddy.data.source.PreferenceManager
import com.batterybuddy.notification.AlertManager
import com.batterybuddy.notification.NotificationChannels
import com.batterybuddy.notification.NotificationHelper
import com.batterybuddy.permission.PermissionManager

class AppModule(private val appContext: Context) {

    private val preferenceManager: PreferenceManager by lazy { PreferenceManager(appContext) }
    private val batteryDataSource: BatteryDataSource by lazy { BatteryDataSource(appContext) }

    fun provideBatteryRepository(): BatteryRepository =
        BatteryRepository(batteryDataSource, preferenceManager)

    fun providePreferenceManager(): PreferenceManager = preferenceManager

    fun provideNotificationHelper(): NotificationHelper = NotificationHelper(appContext)
    fun provideAlertManager(): AlertManager = AlertManager(appContext, provideNotificationHelper())
    fun providePermissionManager(): PermissionManager = PermissionManager(appContext)
    fun provideAlarmScheduler(): AlarmScheduler = AlarmScheduler(appContext)

    fun createNotificationChannels() {
        NotificationChannels.createChannels(appContext)
    }
}
```

### 4.2 App & Activity Layer

| # | File | Description |
|---|---|---|
| 2 | `com/batterybuddy/BatteryBuddyApp.kt` | `Application` subclass. Initializes `AppModule` singleton. Calls `createNotificationChannels()`. |
| 3 | `com/batterybuddy/MainActivity.kt` | Single-activity host. Uses `setContent { BatteryBuddyTheme { HomeScreen() } }`. Handles permission results via `registerForActivityResult`. Launcher activity. |
| 4 | `com/batterybuddy/ui/alert/AlertActivity.kt` | Full-screen intent activity. Shows battery percentage, stop button, auto-dismiss countdown. Window flags: `FLAG_SHOW_WHEN_LOCKED`, `FLAG_TURN_SCREEN_ON`, `FLAG_KEEP_SCREEN_ON`. Exported=false, taskAffinity="". |

### 4.3 UI Layer — Home Screen

| # | File | Description |
|---|---|---|
| 5 | `com/batterybuddy/ui/home/HomeViewModel.kt` | State: `batteryState: StateFlow<BatteryState>`, `isMonitoring: StateFlow<Boolean>`, `permissionState: StateFlow<PermissionState>`. Actions: `toggleMonitoring()`, `requestPermissions(Activity)`, `openSettings(Activity)`. |
| 6 | `com/batterybuddy/ui/home/HomeScreen.kt` | `@Composable` function. Column layout with BatteryIndicator, ChargingStatusLabel, MonitoringToggle, AppInfoFooter. Observes HomeViewModel states. |
| 7 | `com/batterybuddy/ui/home/components/BatteryIndicator.kt` | `@Composable fun BatteryIndicator(percentage: Int, isCharging: Boolean)`. Circular gauge using `Canvas` with arc and percentage text center. |
| 8 | `com/batterybuddy/ui/home/components/ChargingStatusLabel.kt` | `@Composable fun ChargingStatusLabel(status: BatteryStatus)`. Shows "Charging", "Not Charging", "Full" with icon. |
| 9 | `com/batterybuddy/ui/home/components/MonitoringToggle.kt` | `@Composable fun MonitoringToggle(isEnabled: Boolean, onToggle: (Boolean) -> Unit)`. Switch with descriptive text. |
| 10 | `com/batterybuddy/ui/home/components/AppInfoFooter.kt` | `@Composable fun AppInfoFooter()`. Shows app name, version from `BuildConfig`. |

### 4.4 UI Layer — Alert Screen

| # | File | Description |
|---|---|---|
| 11 | `com/batterybuddy/ui/alert/AlertViewModel.kt` | State: `batteryPercentage: StateFlow<Int>`, `remainingSeconds: StateFlow<Int>`. Actions: `dismiss()`, `stopAndCancelSession()`, `startAutoDismissTimer()`. Uses coroutine delay for countdown. |

### 4.5 Service Layer

| # | File | Description |
|---|---|---|
| 12 | `com/batterybuddy/service/BatteryMonitorService.kt` | `Service()` subclass. Foreground service with `foregroundServiceType="specialUse"`. Lifecycle: `onCreate()` → register receivers + create notification; `onStartCommand()` → handle START/STOP/ALARM actions; `onDestroy()` → unregister receivers + cancel alarm. Returns `START_STICKY`. |
| 13 | `com/batterybuddy/service/BatteryReceiver.kt` | Broadcast receiver class. Receives `ACTION_BATTERY_CHANGED`, `ACTION_POWER_CONNECTED`, `ACTION_POWER_DISCONNECTED`. Forwards to repository. Registered/unregistered by the service. |

### 4.6 Data Layer

| # | File | Description |
|---|---|---|
| 14 | `com/batterybuddy/data/model/BatteryState.kt` | `data class BatteryState(val level: Int, val status: BatteryStatus, val isCharging: Boolean)` |
| 15 | `com/batterybuddy/data/model/BatteryStatus.kt` | `enum class BatteryStatus { CHARGING, DISCHARGING, FULL, NOT_CHARGING, UNKNOWN }` |
| 16 | `com/batterybuddy/data/model/ChargingSession.kt` | `data class ChargingSession(val isActive: Boolean, val alertShown: Boolean)` |
| 17 | `com/batterybuddy/data/source/BatteryDataSource.kt` | Wraps `BatteryManager` and sticky `ACTION_BATTERY_CHANGED` intent. Provides `getCurrentBatteryState(): BatteryState` (one-shot) and `observeBatteryChanges(): SharedFlow<BatteryState>`. |
| 18 | `com/batterybuddy/data/source/PreferenceManager.kt` | Wraps `SharedPreferences` with properties: `isAlertShownForSession`, `isCharging`, `isMonitoringEnabled`, `alertCancelledForSession`. Functions: `resetAlertSession()`, `clearAll()`. |
| 19 | `com/batterybuddy/data/repository/BatteryRepository.kt` | Combines `BatteryDataSource` + `PreferenceManager`. Exposes `batteryState: SharedFlow<BatteryState>`, `chargingState: Flow<Boolean>`, and session tracking methods. |

### 4.7 Notification Layer

| # | File | Description |
|---|---|---|
| 20 | `com/batterybuddy/notification/NotificationChannels.kt` | Object with channel constants and `createChannels(Context)`. Two channels: `MONITORING_CHANNEL` (LOW importance, no sound) and `ALERT_CHANNEL` (HIGH importance, vibration, full-screen intent). |
| 21 | `com/batterybuddy/notification/NotificationHelper.kt` | Builds and shows notifications. Methods: `createChannels()`, `buildMonitoringNotification(BatteryState): Notification`, `buildAlertNotification(BatteryState): Notification`, `showAlertNotification(Notification)`, `cancelAlertNotification()`. |
| 22 | `com/batterybuddy/notification/AlertManager.kt` | Orchestrates the full alert flow. Methods: `triggerAlert(BatteryState)`, `dismissAlert()`, `stopSession()`. Uses `AtomicBoolean` to prevent duplicate alerts. |

### 4.8 Permission Layer

| # | File | Description |
|---|---|---|
| 23 | `com/batterybuddy/permission/PermissionManager.kt` | Runtime permission checks. Methods: `hasPostNotifications(): Boolean`, `hasUseFullScreenIntent(): Boolean`, `hasExactAlarmPermission(): Boolean`, `shouldShowRationale(String): Boolean`, `openAppSettings(Activity)`. |

### 4.9 Alarm Layer

| # | File | Description |
|---|---|---|
| 24 | `com/batterybuddy/alarm/AlarmScheduler.kt` | Manages `AlarmManager` heartbeat. Methods: `scheduleHeartbeat(intervalMs: Long)`, `cancelHeartbeat()`. Uses `setExactAndAllowWhileIdle()`. PendingIntent targets `BatteryMonitorService` with `ACTION_ALARM_HEARTBEAT`. |

### 4.10 Android Resources

| # | File | Description |
|---|---|---|
| 25 | `res/values/strings.xml` | App name: "Battery Buddy". Strings for: monitoring status, alert text, dismiss button, stop button, permission rationale, settings button. |
| 26 | `res/values/themes.xml` | Material3 theme. No custom theming. Base `Theme.Material3.DayNight.NoActionBar`. |
| 27 | `AndroidManifest.xml` | See Section 6 below. |

**Total: 27 files (25 Kotlin + 2 resources)**

---

## 5. AndroidManifest.xml

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <!-- Permissions -->
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT" />
    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM"
        android:minSdkVersion="31" />
    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />

    <application
        android:name=".BatteryBuddyApp"
        android:label="Battery Buddy"
        android:icon="@mipmap/ic_launcher"
        android:supportsRtl="true"
        android:theme="@style/Theme.BatteryBuddy">

        <!-- Main Launcher Activity -->
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:launchMode="singleTop">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <!-- Alert Activity (full-screen intent target) -->
        <activity
            android:name=".ui.alert.AlertActivity"
            android:exported="false"
            android:taskAffinity=""
            android:excludeFromRecents="true"
            android:showWhenLocked="true"
            android:turnScreenOn="true"
            android:theme="@style/Theme.BatteryBuddy.Alert" />

        <!-- Foreground Service -->
        <service
            android:name=".service.BatteryMonitorService"
            android:exported="false"
            android:foregroundServiceType="specialUse" />

    </application>
</manifest>
```

---

## 6. Intent Actions and Extras

### 6.1 Intent Actions

| Action String | Purpose | Sent By | Received By |
|---|---|---|---|
| `com.batterybuddy.action.START_MONITORING` | Start foreground monitoring | `HomeViewModel` (toggle on) | `BatteryMonitorService` |
| `com.batterybuddy.action.STOP_MONITORING` | Stop foreground monitoring | `HomeViewModel` (toggle off) | `BatteryMonitorService` |
| `com.batterybuddy.action.ALARM_HEARTBEAT` | AlarmManager tick; re-check battery | `AlarmScheduler` (PI) | `BatteryMonitorService` |
| `com.batterybuddy.action.ALERT_DISMISS` | Alert was dismissed/timed out | `AlertActivity` | (internal, via AlertManager) |
| `com.batterybuddy.action.ALERT_CANCEL_SESSION` | User cancelled this session's alerts | `AlertActivity` (STOP button) | `BatteryMonitorService` (via PI) |

### 6.2 Intent Extras

| Extra Key | Type | Used By |
|---|---|---|
| `extra_battery_level` | `Int` | Passed from service → AlertActivity via notification PI |
| `extra_is_charging` | `Boolean` | Passed from service → AlertActivity via notification PI |

### 6.3 PendingIntent Configuration

```kotlin
// Alert notification PendingIntent (opens AlertActivity)
val alertIntent = Intent(context, AlertActivity::class.java).apply {
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
    putExtra("extra_battery_level", batteryState.level)
}
val alertPendingIntent = PendingIntent.getActivity(
    context, REQUEST_CODE_ALERT, alertIntent,
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)

// Alarm heartbeat PendingIntent (reaches service)
val alarmIntent = Intent(context, BatteryMonitorService::class.java).apply {
    action = ACTION_ALARM_HEARTBEAT
}
val alarmPendingIntent = PendingIntent.getService(
    context, REQUEST_CODE_ALARM, alarmIntent,
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)
```

---

## 7. Notification Channel IDs and Configurations

### 7.1 Monitoring Channel

| Property | Value |
|---|---|
| Channel ID | `battery_monitoring` |
| Name | "Battery Monitoring" |
| Description | "Shows current battery percentage while monitoring is active" |
| Importance | `IMPORTANCE_LOW` (no sound, no heads-up, no vibration) |
| Lockscreen visibility | `VISIBILITY_PUBLIC` (show percentage on lock screen) |
| Show badge | `false` |
| Sound | `null` (silent) |
| Vibration | disabled |

### 7.2 Alert Channel

| Property | Value |
|---|---|
| Channel ID | `battery_alert` |
| Name | "Battery Alerts" |
| Description | "Alerts when battery reaches 80% while charging" |
| Importance | `IMPORTANCE_HIGH` (heads-up, sound, full-screen intent) |
| Lockscreen visibility | `VISIBILITY_PUBLIC` |
| Show badge | `true` |
| Sound | Default notification sound |
| Vibration pattern | Default |
| Full-screen intent | Enabled (set to AlertActivity) |

### 7.3 Notification IDs

| ID | Purpose |
|---|---|
| `1` | Ongoing monitoring notification (foreground service) |
| `2` | Alert notification (high-priority, full-screen intent) |

---

## 8. Screen Specifications

### 8.1 Home Dashboard Screen (Jetpack Compose)

```
┌─────────────────────────────┐
│                             │
│       ┌───────────┐        │
│       │   ┌───┐   │        │  Large circular battery gauge
│       │   │85%│   │        │  Canvas arc (background gray, fill green/orange/red)
│       │   └───┘   │        │  Percentage text centered
│       │  CHARGING │        │  Status text below percentage
│       └───────────┘        │
│                             │
│  ┌───────────────────────┐  │
│  │  Battery Monitoring   │  │  Toggle row
│  │  [ON/OFF Switch]      │  │  Switch triggers foreground service start/stop
│  └───────────────────────┘  │
│                             │
│  ─────────────────────────  │  Divider
│                             │
│  Battery Buddy v2.0.0      │  Footer text (small, gray)
│                             │
└─────────────────────────────┘
```

**Layout structure:**
```kotlin
@Composable
fun HomeScreen(viewModel: HomeViewModel = viewModel()) {
    val batteryState by viewModel.batteryState.collectAsState()
    val isMonitoring by viewModel.isMonitoring.collectAsState()
    val permissionState by viewModel.permissionState.collectAsState()

    // Permission state handling
    LaunchedEffect(permissionState) {
        when (val state = permissionState) {
            is PermissionState.Needed -> viewModel.requestPermissions(...)
            is PermissionState.Rationale -> showRationaleDialog(state.permission)
            is PermissionState.Denied -> showSettingsDialog(state.permission)
            else -> {}
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top: Battery gauge
        BatteryIndicator(batteryState.level, batteryState.isCharging)
        ChargingStatusLabel(batteryState.status)

        Spacer(Modifier.height(24.dp))

        // Middle: Monitoring toggle
        MonitoringToggle(isMonitoring) { enabled ->
            viewModel.toggleMonitoring(enabled)
        }

        Spacer(Modifier.weight(1f))

        // Bottom: App info
        AppInfoFooter()
    }
}
```

### 8.2 Alert Screen (Full-Screen Intent Activity)

```
┌─────────────────────────────────────┐
│                                     │
│           ⚠️ BATTERY FULL          │  Warning header
│                                     │
│            ┌────────┐              │
│            │  80%   │              │  Large battery icon (drawable) + percentage
│            │  🔋    │              │  Or Canvas-drawn battery shape
│            └────────┘              │
│                                     │
│     Your battery has reached        │
│     80%. Unplug your charger!       │
│                                     │
│         ┌─────────────────┐        │
│         │   STOP ALERTS   │        │  Red/destructive button
│         └─────────────────┘        │  → Cancels alerts for this session
│                                     │
│     Auto-dismiss in 30 seconds      │  Countdown text
│                                     │
└─────────────────────────────────────┘
```

**Window flags** (set in `AlertActivity.onCreate()` before `setContentView`/`setContent`):
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Wake screen + show over lock screen
    window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
    window.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    window.addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)

    setContent { AlertScreen(viewModel = alertViewModel) }
}
```

**AlertScreen composable:**
```kotlin
@Composable
fun AlertScreen(viewModel: AlertViewModel) {
    val percentage by viewModel.batteryPercentage.collectAsState()
    val secondsLeft by viewModel.remainingSeconds.collectAsState()

    Column(/* centered, full screen */) {
        Text("Battery Full!", style = MaterialTheme.typography.headlineLarge)
        Text("$percentage%", style = MaterialTheme.typography.displayLarge)
        Text("Unplug your charger!")
        Button(/* STOP ALERTS */) { viewModel.stopAndCancelSession() }
        Text("Auto-dismiss in ${secondsLeft}s")
    }
}
```

---

## 9. Key Method Signatures

### `BatteryDataSource.kt`
```kotlin
class BatteryDataSource(private val context: Context) {
    fun getCurrentBatteryState(): BatteryState
    fun observeBatteryChanges(): SharedFlow<BatteryState>
}
```

### `BatteryRepository.kt`
```kotlin
class BatteryRepository(
    private val batteryDataSource: BatteryDataSource,
    private val preferenceManager: PreferenceManager
) {
    val batteryState: SharedFlow<BatteryState>
    val chargingState: Flow<Boolean>
    suspend fun isAlertShownThisSession(): Boolean
    suspend fun markAlertShown()
    suspend fun cancelAlertSession()
    suspend fun resetAlertSession()
    suspend fun isCurrentlyCharging(): Boolean
    suspend fun setChargingStatus(charging: Boolean)
}
```

### `BatteryMonitorService.kt`
```kotlin
class BatteryMonitorService : Service() {
    override fun onCreate()
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int
    override fun onDestroy()
    override fun onBind(intent: Intent?): IBinder? = null

    private fun startMonitoring()
    private fun stopMonitoring()
    private fun handleBatteryUpdate(state: BatteryState)
    private fun checkThresholdAndAlert(state: BatteryState)
    private fun updateOngoingNotification(state: BatteryState)
    private fun scheduleAlarmHeartbeat()

    companion object {
        fun start(context: Context)
        fun stop(context: Context)
    }
}
```

### `HomeViewModel.kt`
```kotlin
class HomeViewModel(
    private val batteryRepository: BatteryRepository,
    private val permissionManager: PermissionManager,
    private val appModule: AppModule,
    private val context: Context
) : ViewModel() {

    val batteryState: StateFlow<BatteryState>
    val isMonitoring: StateFlow<Boolean>
    val permissionState: StateFlow<PermissionState>

    fun startMonitoring()
    fun stopMonitoring()
    fun checkPermissions(activity: Activity): Boolean
    fun handlePermissionResult(requestCode: Int, grantResults: IntArray)
    fun openSettings(activity: Activity)
}
```

### `AlertViewModel.kt`
```kotlin
class AlertViewModel(
    private val batteryRepository: BatteryRepository,
    private val alertManager: AlertManager,
    batteryLevel: Int
) : ViewModel() {

    val batteryPercentage: StateFlow<Int>
    val remainingSeconds: StateFlow<Int>

    fun dismiss()
    fun stopAndCancelSession()
    fun startAutoDismissTimer(delayMs: Long = 30_000L)
}
```

### `BatteryReceiver.kt`
```kotlin
class BatteryReceiver(
    private val onBatteryChanged: (BatteryState) -> Unit,
    private val onPowerConnected: () -> Unit,
    private val onPowerDisconnected: () -> Unit
) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent)
    fun register(context: Context)
    fun unregister(context: Context)
}
```

### `AlarmScheduler.kt`
```kotlin
class AlarmScheduler(private val context: Context) {
    fun scheduleHeartbeat(intervalMs: Long = 900_000L)
    fun cancelHeartbeat()
    fun canScheduleExactAlarms(): Boolean
}
```

### `AlertManager.kt`
```kotlin
class AlertManager(
    private val context: Context,
    private val notificationHelper: NotificationHelper
) {
    private val isAlertActive = AtomicBoolean(false)

    fun triggerAlert(state: BatteryState): Boolean  // returns true if alert shown
    fun dismissAlert()
    fun cancelSession()
    fun isAlertCurrentlyActive(): Boolean
}
```

### `PermissionManager.kt`
```kotlin
class PermissionManager(private val context: Context) {
    fun hasPostNotifications(): Boolean
    fun hasUseFullScreenIntent(): Boolean
    fun hasExactAlarmPermission(): Boolean
    fun requestPostNotifications(activity: Activity, requestCode: Int)
    fun requestUseFullScreenIntent(activity: Activity, requestCode: Int)
    fun shouldShowRationale(permission: String): Boolean
    fun openAppSettings(activity: Activity)
    fun areAllPermissionsGranted(): Boolean
}
```

### `PreferenceManager.kt`
```kotlin
class PreferenceManager(context: Context) {
    var isAlertShownForSession: Boolean
    var isCharging: Boolean
    var isMonitoringEnabled: Boolean
    var alertCancelledForSession: Boolean
    fun resetAlertSession()
    fun clearAll()
}
```

---

## 10. Data Models

### `BatteryState.kt`
```kotlin
package com.batterybuddy.data.model

data class BatteryState(
    val level: Int,           // 0-100
    val status: BatteryStatus,
    val isCharging: Boolean,
    val isFull: Boolean       // status == BatteryStatus.FULL
)
```

### `BatteryStatus.kt`
```kotlin
package com.batterybuddy.data.model

enum class BatteryStatus {
    CHARGING,
    DISCHARGING,
    FULL,
    NOT_CHARGING,
    UNKNOWN;

    companion object {
        fun fromBatteryStatus(batteryStatus: Int): BatteryStatus = when (batteryStatus) {
            BatteryManager.BATTERY_STATUS_CHARGING -> CHARGING
            BatteryManager.BATTERY_STATUS_DISCHARGING -> DISCHARGING
            BatteryManager.BATTERY_STATUS_FULL -> FULL
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> NOT_CHARGING
            else -> UNKNOWN
        }
    }
}
```

### `PermissionState.kt` (sealed class in `HomeViewModel` or separate file)
```kotlin
sealed class PermissionState {
    data object Granted : PermissionState()
    data object Needed : PermissionState()
    data class Rationale(val permission: String) : PermissionState()
    data class Denied(val permission: String) : PermissionState()
    data class Loading(val permission: String) : PermissionState()
}
```

---

## 11. Theme Configuration (`res/values/themes.xml`)

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.BatteryBuddy" parent="Theme.Material3.DayNight.NoActionBar">
        <item name="colorPrimary">@color/green_500</item>
        <item name="colorPrimaryVariant">@color/green_700</item>
        <item name="colorOnPrimary">@color/white</item>
        <item name="colorSecondary">@color/green_200</item>
        <item name="colorOnSecondary">@color/black</item>
    </style>

    <style name="Theme.BatteryBuddy.Alert" parent="Theme.BatteryBuddy">
        <item name="android:windowBackground">@color/alert_red_background</item>
        <item name="android:statusBarColor">@color/alert_red_background</item>
    </style>
</resources>
```

**Colors** (`res/values/colors.xml`):
```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="green_500">#FF4CAF50</color>
    <color name="green_700">#FF388E3C</color>
    <color name="green_200">#FFA5D6A7</color>
    <color name="alert_red_background">#FFD32F2F</color>
    <color name="white">#FFFFFFFF</color>
    <color name="black">#FF000000</color>
</resources>
```

---

## 12. Implementation Order

### Phase 1: Project Skeleton (Do First — Buildable Project)
1. Create `android/` directory at repo root
2. Create `settings.gradle.kts` with plugin management and `:app` include
3. Create root `build.gradle.kts` with plugin declarations
4. Create `gradle.properties`, `local.properties`
5. Create `android/app/build.gradle.kts` with all dependencies
6. Create `android/app/proguard-rules.pro`
7. Create `AndroidManifest.xml` with permissions, activities, service
8. Create `res/values/strings.xml`, `themes.xml`, `colors.xml`
9. Create placeholder `BatteryBuddyApp.kt` (empty Application class)
10. Create placeholder `MainActivity.kt` (empty Compose with "Hello World")
11. Verify: `./gradlew assembleDebug` succeeds, APK is generated

**DoD for Phase 1:** Clean build produces a runnable APK that shows a placeholder screen.

### Phase 2: Data Layer
12. Create `BatteryStatus.kt` (enum with `fromBatteryStatus()` converter)
13. Create `BatteryState.kt` (data class)
14. Create `ChargingSession.kt` (data class)
15. Create `PreferenceManager.kt` (SharedPreferences wrapper with all properties)
16. Create `BatteryDataSource.kt` (one-shot + flow from sticky intent)
17. Create `BatteryRepository.kt` (combine data source + preferences)
18. Create `AppModule.kt` (wire data layer dependencies)
19. Wire `AppModule` into `BatteryBuddyApp.onCreate()`
20. Verify: Write a quick test printing `BatteryDataSource.getCurrentBatteryState()`

**DoD for Phase 2:** Can read battery state and preferences from code.

### Phase 3: Notification System
21. Create `NotificationChannels.kt` (object with channel constants + createChannels)
22. Create `NotificationHelper.kt` (build monitoring + alert notifications)
23. Verify: Create a one-shot test from `MainActivity` that shows a test notification

**DoD for Phase 3:** Notifications appear correctly with expected importance/look.

### Phase 4: Service Layer
24. Create `BatteryReceiver.kt` (register/unregister, forward to callbacks)
25. Create `BatteryMonitorService.kt` (full lifecycle)
26. Verify: Start service from `MainActivity`, see ongoing notification. Check `dumpsys activity services | grep BatteryMonitor`

**DoD for Phase 4:** Foreground service starts, shows ongoing notification, collects battery updates.

### Phase 5: Permission Handling
27. Create `PermissionManager.kt` with all permission checks + request methods
28. Add permission request flow to `MainActivity` using `registerForActivityResult`
29. Verify: Fresh install → permission dialog appears. Deny → rationale shown. Deny permanently → settings redirect.

**DoD for Phase 5:** Permissions requested in correct order with proper fallback behaviors.

### Phase 6: Alert Triggering
30. Create `AlertManager.kt` with `AtomicBoolean` guard
31. Wire threshold check in `BatteryMonitorService.handleBatteryUpdate()`
32. Create `AlertActivity.kt` (full-screen intent target)
33. Verify: Set threshold to test value (e.g., 50% while charging) → trigger alert. Check full-screen intent behavior.

**DoD for Phase 6:** Alert notification fires at threshold; tap opens AlertActivity with screen wake.

### Phase 7: Alert Activity
34. Create `AlertViewModel.kt` with countdown timer
35. Build `AlertScreen` in AlertActivity
36. Wire STOP button → cancel session
37. Wire auto-dismiss → dismiss after 30s
38. Verify: Alert appears full-screen when device locked. STOP button works. Auto-dismiss works.

**DoD for Phase 7:** Full-screen alert works correctly with all interactions.

### Phase 8: Home Dashboard UI
39. Create `HomeViewModel.kt`
40. Create `BatteryIndicator.kt` composable (Canvas arc)
41. Create `ChargingStatusLabel.kt` composable
42. Create `MonitoringToggle.kt` composable
43. Create `AppInfoFooter.kt` composable
44. Create `HomeScreen.kt` (compose all components)
45. Wire `HomeScreen` into `MainActivity.setContent()`
46. Verify: Dashboard shows real battery data. Toggle starts/stops service.

**DoD for Phase 8:** Full dashboard works with live battery data.

### Phase 9: AlarmManager Fallback
47. Create `AlarmScheduler.kt`
48. Wire into `BatteryMonitorService` (schedule on destroy, cancel on create)
49. Handle `ACTION_ALARM_HEARTBEAT` in service
50. Verify: Kill service via `adb shell am force-stop`, wait for alarm heartbeat → service restarts

**DoD for Phase 9:** AlarmManager restarts monitoring after service is killed.

### Phase 10: Polish & Optimization
51. Add ABI split in `build.gradle.kts` (arm64-v8a only for release)
52. Add R8 minification + resource shrinking
53. Add `resourceConfigurations "en"`
54. Verify APK size: `apkanalyzer apk summary build/outputs/apk/release/*.apk` < 10MB
55. Test DOZE mode behavior: `adb shell dumpsys deviceidle force-idle`
56. Test aggressive OEM kill (use `adb shell am kill`)

**DoD for Phase 10:** Release APK < 10MB, all features work on fresh install with standard permission flow.

---

## 13. Testing Strategy (Out of Scope for MVP, Documented for Future)

### Unit Tests (Future)
| Class | What to Test |
|---|---|
| `BatteryState` | `fromBatteryStatus()` mapping for all status values |
| `PreferenceManager` | Read/write/clear round trip |
| `BatteryDataSource` | Mock intent → correct `BatteryState` |
| `BatteryRepository` | Combine flow → correct state emission |
| `AlertManager` | `AtomicBoolean` guard prevents double alerts |
| `AlarmScheduler` | Scheduling calls `AlarmManager.setExactAndAllowWhileIdle()` |
| `HomeViewModel` | Toggle monitoring → correct state updates |

### Integration Tests (Future)
- Foreground service start/stop lifecycle
- Alert trigger at threshold
- Permission denied flow
- Once-per-session logic across service restart

### Manual Acceptance Tests (Now)
| Test Case | Steps | Expected Result |
|---|---|---|
| Fresh install | Install + launch | Permission dialog appears |
| Grant permissions | Tap "Allow" | Main dashboard shows |
| Start monitoring | Toggle ON | Foreground notification appears with battery % |
| Charge to 80% | Plug in, wait for 80% | Full-screen alert appears (even if locked) |
| Dismiss alert | Wait 30s | Alert auto-dismisses |
| Stop monitoring | Toggle OFF | Service stops, notification removed |
| Deny permissions | Reinstall, deny | Rationale dialog appears |
| Kill service | Force-stop via settings | Service restarts via AlarmManager (within 15 min) |

---

## 14. Flutter Feature Parity Checklist

| Feature | Flutter File | Native File | Status |
|---|---|---|---|
| Battery percentage display | `lib/presentation/...` | `BatteryIndicator.kt` | To implement |
| Charging status detection | `lib/services/...` | `BatteryReceiver.kt` | To implement |
| Foreground service | `lib/services/...` (via method channel) | `BatteryMonitorService.kt` | To implement |
| 80% alert notification | `lib/services/...` | `AlertManager.kt` + `NotificationHelper.kt` | To implement |
| Once-per-session tracking | `lib/services/...` | `PreferenceManager.kt` + `AlertManager.kt` | To implement |
| Full-screen alert activity | `lib/presentation/...` | `AlertActivity.kt` + `AlertViewModel.kt` | To implement |
| Home dashboard | `lib/presentation/...` | `HomeScreen.kt` + `HomeViewModel.kt` | To implement |
| Permission handling | `lib/services/...` | `PermissionManager.kt` | To implement |
| AlarmManager fallback | (no existing Flutter equivalent — new feature) | `AlarmScheduler.kt` | To implement |
| Monitoring toggle | `lib/widgets/...` | `MonitoringToggle.kt` | To implement |

---

## 15. Open Questions

1. **AlertActivity layout**: Should AlertActivity use Jetpack Compose (consistent with rest of app) or a lightweight XML layout (avoids Compose overhead for a single screen)? **Recommendation**: Use Compose for consistency — the overhead is negligible for this use case, and it avoids maintaining two UI paradigms.

2. **Battery icon drawable**: Should we use Android's built-in battery icons from platform (e.g., `android.R.drawable.ic_lock_idle_alarm`) or create custom drawables? **Recommendation**: For MVP, a simple Canvas-drawn battery shape in Compose. No custom drawables needed.

3. **Service re-registration after alarm heartbeat**: When AlarmManager fires and service restarts, should we re-register receivers immediately or only if the user is charging? **Recommendation**: Always re-register on alarm — call `startMonitoring()` which checks current charge state and either starts monitoring loop or exits silently.

4. **Alert sound customization**: Notification channel sound will use system default. No custom sound for MVP.

All open questions resolved in recommendations above.
