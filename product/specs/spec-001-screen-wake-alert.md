---
id: spec-001
title: Screen Wake + Lock-Screen Alert via Foreground Service
epic: epic-001
status: draft
author: ArchitectAgent
created: 2026-06-02
updated: 2026-06-02
related_specs: []
---

## Overview

Add an Android foreground service that continuously monitors battery level even when the app is backgrounded or killed. When the charging threshold is reached, the service triggers a full-screen notification intent that wakes the screen, shows the alert over the lock screen, and provides Stop + 30-second auto-dismiss behavior. The alert fires only once per charging session.

## Architecture

### Component Diagram

```
┌───────────────────────┐     MethodChannel      ┌──────────────────────────────┐
│  Flutter App          │ ◄──────────────────►  │  Android Native              │
│                       │                        │                              │
│  ForegroundService    │  startMonitoring()     │  BatteryForegroundService    │
│  Bridge               │ ────────────────────►  │  - Polls battery every 15s   │
│                       │                        │  - Checks threshold           │
│  HomeDashboardScreen  │  serviceState stream   │  - Tracks session state       │
│  (monitoring toggle)  │ ◄────────────────────  │  - Posts notification         │
│                       │                        │                              │
│  AlertScreen          │  Intent (via notif)    │  MainActivity                │
│  (Stop + auto-dismiss)│ ◄────────────────────  │  - showWhenLocked             │
│                       │                        │  - setTurnScreenOn            │
└───────────────────────┘                        │  - Routes to alert screen    │
                                                 └──────────────────────────────┘
```

### State Machine — Alert Lifecycle

```
[IDLE] ──power connected──► [MONITORING]
                               │
                               ├── threshold reached ──► [ALERTING]
                               │                            │
                               │                    ┌───────┴───────┐
                               │                    │               │
                               │               [AUTO_DISMISS]  [USER_STOP]
                               │                    │               │
                               │                    └───────┬───────┘
                               │                            ▼
                               │                       [DISMISSED]
                               │                            │
                               ├── power disconnected ──► [IDLE] (reset)
                               │
                               ▼ (service stop)
                           [STOPPED]
```

## Technical Approach

### 1. BatteryForegroundService (Native Android)

**File**: `android/app/src/main/kotlin/com/example/batterybuddy/BatteryForegroundService.kt`

```kotlin
class BatteryForegroundService : Service() {
    // Constants
    private val CHANNEL_ID = "batterybuddy_foreground"
    private val NOTIFICATION_ID = 1001
    private val ALERT_NOTIFICATION_ID = 1002
    private val POLL_INTERVAL_MS = 15000L

    // State
    private var isCharging = false
    private var alertFiredThisSession = false
    private var currentBatteryPercent = 0

    // Components
    private lateinit var notificationHelper: AlertNotificationHelper
    private var pollHandler: Handler? = null
    private var powerReceiver: BroadcastReceiver? = null

    // SharedPreferences for cross-process state
    private val prefs: SharedPreferences by lazy {
        getSharedPreferences("batterybuddy_prefs", MODE_PRIVATE)
    }

    override fun onCreate() {
        super.onCreate()
        notificationHelper = AlertNotificationHelper(this)
        createNotificationChannel()
        registerPowerReceiver()
        pollHandler = Handler(Looper.getMainLooper())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            ACTION_DISMISS_ALERT -> dismissAlert()
            else -> {
                // Show persistent notification
                startForeground(NOTIFICATION_ID, notificationHelper.buildPersistentNotification())
                // Start polling
                startPolling()
            }
        }
        return START_STICKY  // Restart if killed
    }

    private fun startPolling() {
        pollHandler?.post(object : Runnable {
            override fun run() {
                checkBattery()
                pollHandler?.postDelayed(this, POLL_INTERVAL_MS)
            }
        })
    }

    private fun checkBattery() {
        val batteryStatus = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: return
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = level * 100 / scale

        val plugged = batteryStatus?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val charging = plugged != 0

        currentBatteryPercent = percent
        isCharging = charging

        // Alert logic
        val threshold = prefs.getInt("alertThreshold", 80)
        if (charging && percent >= threshold && !alertFiredThisSession) {
            fireAlert()
        }

        // Reset on unplug
        if (!charging && alertFiredThisSession) {
            alertFiredThisSession = false
            saveSessionState(false)
        }
    }

    private fun fireAlert() {
        alertFiredThisSession = true
        saveSessionState(true)
        notificationHelper.showFullScreenAlert(currentBatteryPercent)
    }

    private fun dismissAlert() {
        notificationHelper.cancelAlert()
    }

    private fun saveSessionState(fired: Boolean) {
        prefs.edit().putBoolean("alertFiredThisSession", fired).apply()
    }

    private fun registerPowerReceiver() {
        powerReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_POWER_CONNECTED -> {
                        alertFiredThisSession = false
                        saveSessionState(false)
                    }
                    Intent.ACTION_POWER_DISCONNECTED -> {
                        alertFiredThisSession = false
                        saveSessionState(false)
                        stopSelf()  // No need for service when not charging
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        registerReceiver(powerReceiver, filter)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        unregisterReceiver(powerReceiver)
        pollHandler?.removeCallbacksAndMessages(null)
        notificationHelper.cancelAll()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.batterybuddy.action.STOP"
        const val ACTION_DISMISS_ALERT = "com.batterybuddy.action.DISMISS_ALERT"
    }
}
```

**Key behaviors**:
- `START_STICKY`: Automatically restarts if OS kills the service (e.g., memory pressure)
- On power disconnected: Stops service since monitoring is no longer needed
- Polls every 15 seconds using Handler (not Timer) — Handler is bound to Looper and survives configuration changes
- Session state persisted to SharedPreferences (survives service restart)

### 2. AlertNotificationHelper (Native Android)

**File**: `android/app/src/main/kotlin/com/example/batterybuddy/AlertNotificationHelper.kt`

```kotlin
class AlertNotificationHelper(private val context: Context) {

    fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Battery Monitoring",
                NotificationManager.IMPORTANCE_LOW  // Low — no sound for persistent
            ).apply {
                description = "Shows when BatteryBuddy is monitoring your battery"
                setShowBadge(false)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)

            // Alert channel — high importance for full-screen intent
            val alertChannel = NotificationChannel(
                ALERT_CHANNEL_ID,
                "Battery Alerts",
                NotificationManager.IMPORTANCE_HIGH  // High — needed for full-screen intent
            ).apply {
                description = "Alerts when charging threshold is reached"
                enableVibration(true)
            }
            manager.createNotificationChannel(alertChannel)
        }
    }

    fun buildPersistentNotification(): Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("BatteryBuddy")
            .setContentText("Monitoring battery level...")
            .setSmallIcon(android.R.drawable.ic_dialog_info)  // Replace with custom icon
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun showFullScreenAlert(batteryPercent: Int) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "alert")
            putExtra("thresholdReached", batteryPercent)
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build high-priority notification with full-screen intent
        val alertNotification = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Threshold Reached!")
            .setContentText("Battery at $batteryPercent% — unplug to protect battery health")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pendingIntent, true)  // true = high priority, auto-show
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)  // Show on lock screen
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(ALERT_NOTIFICATION_ID, alertNotification)
    }

    fun cancelAlert() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancel(ALERT_NOTIFICATION_ID)
    }

    fun cancelAll() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancelAll()
    }

    companion object {
        const val CHANNEL_ID = "batterybuddy_foreground"
        const val ALERT_CHANNEL_ID = "batterybuddy_alerts"
        const val ALERT_NOTIFICATION_ID = 1002
    }
}
```

**Key behaviors**:
- Two notification channels: `batterybuddy_foreground` (LOW importance, persistent) and `batterybuddy_alerts` (HIGH importance, full-screen)
- `setFullScreenIntent(pendingIntent, true)` — `highPriority=true` ensures screen wakes even in Doze
- `VISIBILITY_PUBLIC` — Shows content on lock screen
- `CATEGORY_ALARM` — Proper categorization for alarm-like behavior

### 3. MainActivity Updates

**Changes to**: `android/app/src/main/kotlin/com/example/batterybuddy/MainActivity.kt`

```kotlin
class MainActivity : FlutterActivity() {
    // Existing channels...
    private val FOREGROUND_CHANNEL = "com.batterybuddy/foreground_svc"

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        // ... existing battery_info and alert_sound channels ...

        // ── Foreground service bridge ────────────────────────────
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, FOREGROUND_CHANNEL)
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "startService" -> {
                        val intent = Intent(this, BatteryForegroundService::class.java)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            startForegroundService(intent)
                        } else {
                            startService(intent)
                        }
                        result.success(true)
                    }
                    "stopService" -> {
                        val intent = Intent(this, BatteryForegroundService::class.java)
                        stopService(intent)
                        result.success(true)
                    }
                    "dismissAlert" -> {
                        val intent = Intent(this, BatteryForegroundService::class.java).apply {
                            action = BatteryForegroundService.ACTION_DISMISS_ALERT
                        }
                        startService(intent)
                        result.success(true)
                    }
                    "isServiceRunning" -> {
                        val isRunning = isServiceRunning(BatteryForegroundService::class.java)
                        result.success(isRunning)
                    }
                    "getAlertFiredState" -> {
                        val prefs = getSharedPreferences("batterybuddy_prefs", MODE_PRIVATE)
                        result.success(prefs.getBoolean("alertFiredThisSession", false))
                    }
                    else -> result.notImplemented()
                }
            }
    }

    private fun isServiceRunning(serviceClass: Class<*>): Boolean {
        val manager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        return manager.getRunningServices(Integer.MAX_VALUE)
            .any { it.service.className == serviceClass.name }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAlertIntent(intent)
    }

    private fun handleAlertIntent(intent: Intent) {
        if (intent.hasExtra("navigate_to") && intent.getStringExtra("navigate_to") == "alert") {
            // Tell Flutter to navigate to alert screen
            val channel = MethodChannel(flutterEngine?.dartExecutor?.binaryMessenger!!, FOREGROUND_CHANNEL)
            channel.invokeMethod("onAlertFromNotification", mapOf(
                "thresholdReached" to intent.getIntExtra("thresholdReached", 80)
            ))
        }
    }
}
```

**Lock-screen behavior** (via AndroidManifest, not code):
```xml
<activity
    android:name=".MainActivity"
    android:showWhenLocked="true"
    android:turnScreenOn="true"
    ...>
```

### 4. ForegroundServiceBridge (Dart)

**File**: `lib/services/foreground_service_bridge.dart`

```dart
import 'dart:async';
import 'package:flutter/services.dart';

/// Dart-side bridge to the native Android BatteryForegroundService.
///
/// Provides a clean API for starting/stopping the foreground service
/// and receiving alert intents from the native side.
class ForegroundServiceBridge {
  static const _channel = MethodChannel('com.batterybuddy/foreground_svc');

  final _alertController = StreamController<Map<String, dynamic>>.broadcast();

  /// Stream of alert events fired from the native side
  /// (when app is opened via full-screen intent from notification).
  Stream<Map<String, dynamic>> get alertStream => _alertController.stream;

  /// Initialize the bridge and set up method call handler
  /// for callbacks from native side.
  Future<void> init() async {
    _channel.setMethodCallHandler((call) async {
      if (call.method == 'onAlertFromNotification') {
        final args = Map<String, dynamic>.from(call.arguments as Map);
        _alertController.add(args);
      }
    });
  }

  /// Start the foreground service for battery monitoring.
  Future<bool> startService() async {
    try {
      await _channel.invokeMethod('startService');
      return true;
    } on PlatformException catch (e) {
      print('Failed to start foreground service: $e');
      return false;
    }
  }

  /// Stop the foreground service.
  Future<bool> stopService() async {
    try {
      await _channel.invokeMethod('stopService');
      return true;
    } on PlatformException catch (e) {
      print('Failed to stop foreground service: $e');
      return false;
    }
  }

  /// Dismiss the current alert notification.
  Future<bool> dismissAlert() async {
    try {
      await _channel.invokeMethod('dismissAlert');
      return true;
    } on PlatformException catch (e) {
      print('Failed to dismiss alert: $e');
      return false;
    }
  }

  /// Check if the foreground service is currently running.
  Future<bool> isServiceRunning() async {
    try {
      return await _channel.invokeMethod('isServiceRunning') ?? false;
    } on PlatformException catch (e) {
      print('Failed to check service status: $e');
      return false;
    }
  }

  /// Check if the alert has already been fired this charging session.
  Future<bool> getAlertFiredState() async {
    try {
      return await _channel.invokeMethod('getAlertFiredState') ?? false;
    } on PlatformException catch (e) {
      print('Failed to get alert state: $e');
      return false;
    }
  }

  void dispose() {
    _alertController.close();
  }
}
```

### 5. AndroidManifest.xml Changes

**Add to**: `<manifest>` block
```xml
<!-- Foreground service permissions -->
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />

<!-- Notification permission (API 33+) -->
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

<!-- Full-screen intent permission (API 34+) -->
<uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT" />

<!-- Power management (prevent Doze from stopping us) -->
<uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />
```

**Add to**: `<application>` block
```xml
<!-- Foreground service declaration -->
<service
    android:name=".BatteryForegroundService"
    android:exported="false"
    android:foregroundServiceType="specialUse" />

<!-- Activity config for lock-screen display -->
<activity
    android:name=".MainActivity"
    android:showWhenLocked="true"
    android:turnScreenOn="true"
    ...>
```

### 6. HomeDashboardScreen Integration

**Changes**: Start/stop foreground service on monitoring toggle + listen for alert from notification

```dart
// In _HomeDashboardScreenState, add:

final ForegroundServiceBridge _foregroundBridge = ForegroundServiceBridge();
StreamSubscription<Map<String, dynamic>>? _alertFromNotifSub;

@override
void initState() {
  super.initState();
  _foregroundBridge.init();
  _listenForAlertFromNotification();
  // ... existing init
}

void _listenForAlertFromNotification() {
  _alertFromNotifSub = _foregroundBridge.alertStream.listen((alertData) {
    if (!mounted) return;
    // Navigate to alert screen when launched from notification
    _alertTriggered = true;
    _triggerAlert();
  });
}

// Modify _toggleMonitoring to start/stop service:
void _toggleMonitoring() {
  setState(() {
    _isMonitoring = !_isMonitoring;
    if (!_isMonitoring) {
      _foregroundBridge.stopService();
      // ... existing
    } else if (_isCharging) {
      _foregroundBridge.startService();
      // ... existing
    }
  });
}

// Also start service when charging starts and monitoring is on:
if (!wasCharging && newCharging && _isMonitoring) {
  _foregroundBridge.startService();
  _resetSession(data.percent);
}

// Stop service when charging ends:
if (wasCharging && !newCharging) {
  _foregroundBridge.stopService();
  // ... existing
}
```

## Data Models

### SharedPreferences Keys (shared between Flutter and Native)
| Key | Type | Default | Owner | Description |
|-----|------|---------|-------|-------------|
| `alertThreshold` | int | 80 | Flutter (Settings) | Charging threshold percent |
| `alertFiredThisSession` | boolean | false | Native Service | Whether alert fired this session |

### Intent Extras
| Key | Type | Description |
|-----|------|-------------|
| `navigate_to` | String | Route target: `"alert"` |
| `thresholdReached` | int | Battery percent at threshold (for display) |

## Dependencies

### build.gradle.kts additions
```kotlin
dependencies {
    // ... existing
    implementation("androidx.core:core-ktx:1.13.1")
}
```

### pubspec.yaml — No changes needed (pure MethodChannel, no new packages)

## Implementation Details

### Polling Mechanism
- **Interval**: 15 seconds (matches current Dart timer)
- **Method**: `Handler.postDelayed` (not `Timer`) — alive as long as service process is alive
- **Data source**: `Intent.ACTION_BATTERY_CHANGED` via `registerReceiver(null, ...)` — no extra battery drain
- **Thread**: Main looper (adequate for lightweight battery reads)

### Full-Screen Intent Behavior
- **Android 8-9 (API 26-28)**: Full-screen intents work reliably, no special permissions
- **Android 10-12 (API 29-31)**: Full-screen intents work, `USE_FULL_SCREEN_INTENT` permission request shown from system
- **Android 13+ (API 33+)**: Need `POST_NOTIFICATIONS` runtime permission
- **Android 14+ (API 34+)**: Need `USE_FULL_SCREEN_INTENT` declared in manifest + runtime permission

### Permission Flow (API 33+)
```
app starts → check POST_NOTIFICATIONS
  ├── granted → check USE_FULL_SCREEN_INTENT (API 34+)
  │               ├── granted → Full functionality
  │               └── denied → Full-screen not available, fallback to high-priority notification
  └── denied → Monitoring works, no notification. Show rational in app.
```

### Once-Per-Charging-Session Logic (Defense-in-Depth)
1. Native service tracks `alertFiredThisSession` in memory
2. Persisted to SharedPreferences (survives service restart)
3. Reset on `ACTION_POWER_DISCONNECTED` broadcast
4. Flutter side also tracks `_alertTriggered` for foreground sessions
5. If service detects threshold exceeded but alert already fired this session → don't re-fire

## Security Considerations

| Concern | Approach |
|---------|----------|
| **Lock-screen data exposure** | Alert only shows battery percentage — no personal data |
| **Service hijacking** | `android:exported="false"` on service |
| **Permission request timing** | Request POST_NOTIFICATIONS when user enables monitoring |
| **Notification tapping** | PendingIntent is explicit and FLAG_IMMUTABLE |

## Performance Considerations

| Aspect | Impact |
|--------|--------|
| **CPU** | One handler post every 15s — negligible (< 0.01% CPU) |
| **Memory** | Service + notifications < 10MB |
| **Battery** | No wake locks, uses passive battery broadcasts |
| **Network** | None — all local |
| **Storage** | ~2KB SharedPreferences |

## Testing Strategy

### Unit Tests (Dart)
- `ForegroundServiceBridge` method invocation verification
- HomeDashboardScreen service coordination

### Instrumentation Tests (Android)
- Service lifecycle (start/stop/restart)
- Battery polling correctness
- Full-screen intent delivery
- Power connected/disconnected state transitions
- Permission denial graceful degradation

### Manual Test Scenarios
1. App in foreground → alert appears normally
2. App backgrounded (screen on) → alert appears within 5s of threshold
3. Screen off → screen wakes + alert shows
4. Lock screen → alert shows over lock screen
5. App swiped away → service continues + alert fires
6. Tap Stop → alert dismisses immediately
7. No action → auto-dismiss after 30s
8. Unplug → reset session → plug again → alert fires again
9. Multiple threshold crosses within session → only one alert
10. Permission denied → graceful fallback

## Open Questions

1. **Custom notification icon**: Should we add a custom transparent icon for the persistent notification, or use Android built-in icons initially?
   - **Decision**: Use `android.R.drawable.ic_dialog_info` for now. Custom icon can be added later as asset.

2. **BOOT_COMPLETED receiver**: Should the foreground service auto-start after phone reboot?
   - **Decision**: No for v1. User must open app to resume monitoring. Can add later.

3. **Battery optimization exemption**: Should we request `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`?
   - **Decision**: No for v1. Foreground service already exempt from most Doze restrictions. Can revisit.

4. **minSdk**: Current Flutter default is typically API 21. We need API 26+ for foreground service features. Should we bump minSdk?
   - **Decision**: Yes, set `minSdk = 26` explicitly in `build.gradle.kts`. This matches the epic requirement and simplifies code (no API < 26 compatibility branches).
