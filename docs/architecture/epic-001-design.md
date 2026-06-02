# Epic-001: Screen Wake + Lock-Screen Alert Architecture Design

## Context Analysis

### Current State
The BatteryBuddy app has a **critical architectural gap**: battery monitoring and alert triggering are tied entirely to the Flutter widget lifecycle.

| Component | Current Behavior | Problem |
|-----------|-----------------|---------|
| `BatteryService` | Dart Timer-based polling in `BatteryService` class | Dies when app is backgrounded or killed |
| `HomeDashboardScreen` | Owns `BatteryService` lifecycle | Disposed when screen off or app backgrounded |
| `AlertScreen` | Pushed via GoRouter navigation | Only works when app is in foreground |
| `_alertTriggered` flag | In-memory widget state | Lost when state is disposed |
| Native Android | Only handles sound + battery detail channel | No foreground service, no persistent notification |

### Requirements Analysis
| Requirement | Implication |
|-------------|-------------|
| Alert within 5s of crossing threshold | Continuous monitoring must survive app lifecycle |
| Screen wake + lock-screen display | Full-screen notification intent + Activity config |
| Foreground service persists after app swiped | Android `Service` with `START_STICKY` |
| 30s auto-dismiss | Timer in native AlertActivity or Flutter alert screen |
| Once per charging session | State must survive in native service, not Flutter memory |
| Android API 26+ | Notification channels required. Full-screen intents available |

## Research Findings

### Android Foreground Service for Battery Monitoring
- **Android 8+ (API 26+)**: Background execution limits introduced — foreground service with `FOREGROUND_SERVICE_TYPE_SPECIAL_USE` is the standard pattern for ongoing monitoring.
- **Android 13+ (API 33+)**: `POST_NOTIFICATIONS` runtime permission required before showing any notification, including foreground service notification.
- **Android 14+ (API 34+)**: `USE_FULL_SCREEN_INTENT` permission required for full-screen notification intents. Must be declared in manifest and requested at runtime.
- **Service Survival**: Foreground services survive app process death (swipe-to-dismiss) on API 26+. The notification is mandatory and prevents OS from killing the service.

### Screen Wake + Lock-Screen Patterns
- **`setFullScreenIntent()`** on `NotificationCompat.Builder` — Posts a high-priority notification that auto-expands and launches an intent. Android handles screen wake automatically for `CATEGORY_ALARM` or `CATEGORY_CALL` notifications.
- **Activity `showWhenLocked` + `setTurnScreenOn`** — Modern approach (API 27+). No deprecated flags needed.
- **`FLAG_SHOW_WHEN_LOCKED` + `FLAG_TURN_SCREEN_ON`** — Legacy approach, deprecated in API 35 but still functional for older targets.

### Alternative Approaches Considered

| Approach | Pros | Cons |
|----------|------|------|
| **A: Native Foreground Service + Full-Screen Intent → Flutter Activity** | Full Flutter UI, consistent experience | Need to handle lock-screen in Flutter, complexity |
| **B: Native Foreground Service + Native AlertActivity** | Most reliable for lock-screen, minimal Flutter changes | UI divergence (native vs Flutter), two UIs to maintain |
| **C: WorkManager periodic task** | No persistent notification | Unreliable timing (min 15min interval), no screen wake |
| **D: Keep current approach + wake lock** | Minimal changes | Still dies on app swipe, Android restrictions on wake locks |

**Selected: Option A + B Hybrid** — Foreground service handles monitoring, full-screen intent launches Flutter's `MainActivity` (configured for lock-screen display), which navigates to the existing Flutter `AlertScreen`.

## Architectural Options

### Option 1: Native Foreground Service + Flutter Full-Screen Intent (Recommended)
- **Description**: Create native Android `BatteryForegroundService` that runs independently. It monitors battery level via Android APIs, posts a persistent notification, and fires a full-screen notification intent when threshold is reached. The intent launches the existing `MainActivity` with `showWhenLocked` + `turnScreenOn`, which navigates to the Flutter `AlertScreen`.
- **Pros**: 
  - Most reliable for background monitoring and screen-wake
  - Reuses existing Flutter AlertScreen UI
  - Proper Android pattern — works across all targeted API levels
  - Service survives app swipe on API 26+
- **Cons**:
  - Requires Android native code (Kotlin)
  - Permission handling for POST_NOTIFICATIONS (API 33+) and USE_FULL_SCREEN_INTENT (API 34+)
  - Flutter navigation from cold start needs careful intent handling
- **Use Cases**: Foreground monitoring, persistent alerting, screen-off detection

### Option 2: Pure Flutter with Native Wake Lock Plugin
- **Description**: Use a Flutter plugin to acquire a partial wake lock, allowing Dart timer to continue polling when screen is off. Use Android AlarmManager to schedule exact alarm for alert.
- **Pros**: No native code changes, stays in Flutter
- **Cons**: 
  - Does NOT survive app swipe-to-dismiss
  - Wake locks are restricted on newer Android versions
  - No persistent notification (app appears dead to user)
  - "Battery optimization" kills timer aggressively
- **Use Cases**: Simple foreground-only polling enhancement

### Option 3: Native Service + Native AlertActivity (Separate UI)
- **Description**: Same foreground service approach, but the alert is a native Android Activity with its own layout (not Flutter). After dismissal, opens Flutter app for details.
- **Pros**: 
  - Most reliable lock-screen behavior
  - Faster alert display (no Flutter engine warm-up)
- **Cons**: 
  - Duplicate UI — must maintain native alert layout
  - Feature divergence risk over time
  - No access to Flutter state/theming

## Recommendation

**Chosen Approach**: Option 1 — Native Foreground Service + Flutter Full-Screen Intent

**Justification**:
1. **Survives app swipe** — Foreground service continues running per Android design
2. **Reuses existing Flutter UI** — The `AlertScreen` already has Stop button and 30s auto-dismiss. We keep it.
3. **Screen wake + lock-screen** — Full-screen notification intent + Activity config handles this reliably
4. **Once per session** — Track in SharedPreferences from native side, reset on power disconnected
5. **Proper Android citizenship** — Persistent notification tells user monitoring is active
6. **Minimal Flutter changes** — Mostly additive native code, small Flutter bridge

**Trade-offs**:
- ✅ Reliability > Complexity trade-off accepted (native code is worth it)
- ✅ Notification visible in status bar (required for foreground service, also provides user awareness)
- ✅ Permission requests on newer Android versions (standard UX pattern)
- ❌ Slight delay on first alert (Flutter engine may need cold start if app was killed)

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                        FLUTTER LAYER                            │
│                                                                  │
│  ┌─────────────────────┐       ┌────────────────────────────┐   │
│  │ HomeDashboardScreen  │       │      AlertScreen           │   │
│  │  (monitoring UI)     │       │  (Stop btn, auto-dismiss)  │   │
│  └─────────┬───────────┘       └─────────────┬──────────────┘   │
│            │                                  │                  │
│  ┌─────────▼──────────────────────────────────▼──────────────┐  │
│  │              ForegroundServiceBridge (Dart)                │  │
│  │   startService | stopService | isServiceRunning | stream  │  │
│  └──────────────────────────┬────────────────────────────────┘  │
│                             │ MethodChannel                      │
│                             │ "com.batterybuddy/foreground_svc"  │
├─────────────────────────────┼───────────────────────────────────┤
│                     ANDROID NATIVE LAYER                         │
│                             │                                    │
│  ┌──────────────────────────▼────────────────────────────────┐  │
│  │              MainActivity.kt                               │  │
│  │  • showWhenLocked + turnScreenOn                          │  │
│  │  • Intent handling (from notification)                     │  │
│  │  • Existing battery_info + alert_sound channels            │  │
│  └──────────────────────────┬────────────────────────────────┘  │
│                             │                                    │
│  ┌──────────────────────────▼────────────────────────────────┐  │
│  │         BatteryForegroundService.kt                        │  │
│  │  ● onCreate: Show persistent notification                 │  │
│  │  ● onStartCommand: Start polling (15s interval)           │  │
│  │  ● Poll battery level via BatteryManager                  │  │
│  │  ● Check threshold → fire full-screen intent              │  │
│  │  ● Track session state (once-per-charging-session)         │  │
│  │  ● Detect power connected/disconnected via IntentFilter   │  │
│  │  ● onDestroy: Clean up timer + notification               │  │
│  └──────────────────────┬────────────────────────────────────┘  │
│                         │                                        │
│  ┌──────────────────────▼────────────────────────────────────┐  │
│  │         AlertNotificationHelper.kt                         │  │
│  │  ● Create notification channel (BatteryBuddyAlert)        │  │
│  │  ● Build full-screen notification via NotificationCompat  │  │
│  │  ● Full-screen intent → MainActivity with alert extras   │  │
│  │  ● Handle 30s auto-dismiss timer                          │  │
│  │  ● Cancel notification on dismiss                         │  │
│  └────────────────────────────────────────────────────────────┘  │
│                                                                  │
│  ┌────────────────────────────────────────────────────────────┐  │
│  │              AndroidManifest.xml                            │  │
│  │  ● <service> with FOREGROUND_SERVICE_TYPE_SPECIAL_USE      │  │
│  │  ● RECEIVER_BOOT_COMPLETED (future)                        │  │
│  │  ● POST_NOTIFICATIONS + USE_FULL_SCREEN_INTENT             │  │
│  │  ● showWhenLocked on MainActivity                          │  │
│  └────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
```

## Communication Patterns

| From | To | Pattern | Data | Reason |
|------|----|---------|------|--------|
| `ForegroundServiceBridge` (Dart) | `BatteryForegroundService` (Native) | MethodChannel | `startMonitoring`, `stopMonitoring` | Request-response for service lifecycle |
| `BatteryForegroundService` (Native) | `ForegroundServiceBridge` (Dart) | Event channel stream | `BatteryData`, service state | Async updates while app is in foreground |
| `BatteryForegroundService` (Native) | `MainActivity` (Native) | Intent | Alert extras (threshold, percent) | Full-screen notification launches activity |
| `MainActivity` (Native) | `AlertScreen` (Flutter) | Intent extra → route param | Alert data | Navigate to alert screen on launch |

## Data Architecture

### State Ownership
| State | Owner | Persistence | Notes |
|-------|-------|-------------|-------|
| Battery level | `BatteryForegroundService` | Transient (in-memory) | Polled every 15s |
| Is charging | `BatteryForegroundService` | Transient | Detected via `ACTION_POWER_CONNECTED/DISCONNECTED` |
| Alert fired this session | `BatteryForegroundService` | `SharedPreferences` | Reset on `ACTION_POWER_DISCONNECTED` |
| Session active | `BatteryForegroundService` | Transient | Lifetime of service |
| Alert threshold | Shared by Flutter & Native | `SharedPreferences` | Written by Flutter settings, read by native service |
| Monitoring toggle | `BatteryForegroundService` | `SharedPreferences` | User can disable monitoring |

### Data Flow — Threshold Reached
```
1. BatteryForegroundService polls battery → level = 82%, threshold = 80%
2. Check: level >= threshold && isCharging && !alertFiredThisSession
3. Set alertFiredThisSession = true (in SharedPreferences)
4. Build notification with setFullScreenIntent()
5. Create PendingIntent → MainActivity (with extras)
6. Post notification → Android wakes screen
7. MainActivity receives intent → checks extras → navigates to /alert-screen
8. AlertScreen shown with lock-screen overlay (showWhenLocked)
9. Native 30s timer starts → if no Stop → dismiss intent
10. User taps Stop → MethodChannel → native service dismisses notification
```

## Resilience Design

### Edge Cases
| Scenario | Handling |
|----------|----------|
| **App swiped away** | Foreground service continues (API 26+). Service restarts if killed via `START_STICKY`. |
| **Phone reboot** | Service does NOT auto-start. User must open app. (v1 — can add `BOOT_COMPLETED` receiver later) |
| **Permission denied (POST_NOTIFICATIONS)** | Service runs silently — no persistent notification shown. Threshold still monitored. |
| **Permission denied (USE_FULL_SCREEN_INTENT)** | Falls back to posting a high-priority notification only (no auto-screen-wake). |
| **Multiple rapid plug/unplug** | Debounce state changes with 2-second grace period. |
| **Threshold already exceeded at service start** | Immediate check — fires alert if over threshold. |
| **OS kills foreground service** | `START_STICKY` restarts service automatically. |
| **Low battery + Doze mode** | Foreground service exempt from most Doze restrictions. |

### Service Lifecycle
```
startForegroundService()
    │
    ▼
onCreate() → createNotificationChannel()
    │
    ▼
onStartCommand() → register power receivers → startPolling()
    │                          │
    │                    ┌──────┴──────┐
    │                    │             │
    ▼                    ▼             ▼
Polling...         Power Connected  Power Disconnected
    │               (reset timer)   (stop service)
    ▼
Threshold Reached?
    ├── YES → fireFullScreenIntent() → set alertFired flag
    └── NO → continue polling

stopService() / onDestroy()
    │
    ▼
unregister receivers → cancel timer → remove notification → stop self
```

## Scalability & Performance

- **Polling interval**: 15 seconds (matches current Dart implementation). No need for shorter interval — battery level changes slowly.
- **Memory footprint**: < 5MB for foreground service. Minimal overhead.
- **Battery impact**: Negligible. Polling uses Android `BatteryManager` (no wake locks needed). The native battery stats broadcast is already being sent by the system.
- **Notification**: One persistent notification + one alert notification. No accumulation.

## Security Architecture

| Concern | Approach |
|---------|----------|
| **Notification permission** | `POST_NOTIFICATIONS` runtime request (API 33+). Deny gracefully. |
| **Full-screen intent permission** | `USE_FULL_SCREEN_INTENT` manifest declaration + runtime request (API 34+). |
| **Lock-screen data** | Alert screen shows battery data only — no PII. |
| **Service export** | `android:exported="false"` — not accessible to other apps. |
| **Intent filter** | Full-screen intent is explicit (targets our component only). |

## Observability

- **Logging**: Structured logcat logging with `BatteryBuddy` tag for service lifecycle events
- **States to log**: service start/stop, polling, threshold check, alert fired, errors
- **Metrics**: Number of alerts fired, average time from threshold to alert, service uptime

## Deployment Architecture

### Dependencies
- **New Flutter dependency**: `android_id` (for checking notification permission status) — optional, can use native channel directly
- **No new pub packages** — All changes are native Android code

### Build Configuration
- **`build.gradle.kts`**: Add `androidx.core:core-ktx` dependency for NotificationCompat
- **`minSdk`**: Ensure it's 26+ (currently using Flutter default, may need explicit `minSdk = 26`)

## Cloud-Native & 12-Factor Compliance

While this is a mobile app (not cloud-native), principles applied:
- **Config externalization**: Threshold value read from `SharedPreferences` shared between Flutter and native
- **Stateless design**: Service state is recoverable — alertFired flag persisted to SharedPreferences
- **Graceful degradation**: Falls back to standard notification if full-screen intent permission denied

## Multi-Layer Defense-in-Depth

### Alert Delivery Guarantees
1. **Layer 1**: Flutter in-app polling + navigation (works when app is open)
2. **Layer 2**: Native foreground service polling + full-screen intent (works when app is backgrounded)
3. **Layer 3**: Native foreground service polling + high-priority notification (works if full-screen permission denied)
4. **Layer 4**: START_STICKY ensures service restarts if killed

### Once-Per-Charging-Session Enforcement
1. **Layer 1**: `alertFiredThisSession` flag in native service memory
2. **Layer 2**: `alertFiredThisSession` persisted to SharedPreferences (survives service restart)
3. **Layer 3**: Reset on `ACTION_POWER_DISCONNECTED` broadcast
4. **Layer 4**: Flutter side also tracks `_alertTriggered` for when app is in foreground

## Implementation Guidance

### Phase 1: Android Native Service (Foundation)
1. Create `BatteryForegroundService.kt` with notification channel + persistent notification
2. Create `AlertNotificationHelper.kt` for notification management
3. Update `AndroidManifest.xml` with service declaration, permissions, activity config
4. Test: Service starts, shows notification, survives app swipe

### Phase 2: Battery Monitoring in Service
5. Add `BatteryMonitor` logic to the foreground service (polling + threshold check)
6. Add power-connected/disconnected broadcast receivers
7. Implement once-per-charging-session logic
8. Test: Service monitors battery, detects threshold, fires intent

### Phase 3: Full-Screen Intent + Lock-Screen Alert
9. Create full-screen notification in `AlertNotificationHelper`
10. Update `MainActivity.kt` with `showWhenLocked` + `turnScreenOn`
11. Handle intent extras to navigate Flutter to alert screen
12. Test: Screen wakes + alert shows on lock screen when threshold reached

### Phase 4: Flutter Integration
13. Create `ForegroundServiceBridge` Dart service
14. Integrate with `HomeDashboardScreen` — start service on monitoring toggle
15. Verify alert screen gets correct extras from intent
16. Test: End-to-end flow

### Phase 5: Permissions + Edge Cases
17. Add `POST_NOTIFICATIONS` permission request flow (API 33+)
18. Add `USE_FULL_SCREEN_INTENT` permission request flow (API 34+)
19. Handle permission denial gracefully
20. Edge case testing (rapid plug/unplug, reboot, killed service)

## Files to Create / Modify

### New Files
| File | Purpose |
|------|---------|
| `android/app/src/main/kotlin/com/example/batterybuddy/BatteryForegroundService.kt` | Foreground service with monitoring |
| `android/app/src/main/kotlin/com/example/batterybuddy/AlertNotificationHelper.kt` | Notification channel + full-screen intent |
| `lib/services/foreground_service_bridge.dart` | Dart-side API for foreground service |

### Modified Files
| File | Changes |
|------|---------|
| `android/app/src/main/AndroidManifest.xml` | Add service, permissions, activity config |
| `android/app/build.gradle.kts` | Add `core-ktx` dependency, set `minSdk = 26` |
| `android/app/src/main/kotlin/com/example/batterybuddy/MainActivity.kt` | Add `showWhenLocked`, intent handling, new channel |
| `lib/presentation/home_dashboard_screen/home_dashboard_screen.dart` | Start/stop foreground service on monitoring toggle |
| `lib/main.dart` | Handle notification tap → alert route |
| `lib/presentation/alert_screen/alert_screen.dart` | Verify Stop + auto-dismiss work from intent launch |
| `lib/core/app_export.dart` | Export ForegroundServiceBridge if needed |

## Next Steps

1. ✅ Review this architecture design with stakeholders
2. Create `/product/specs/spec-001-screen-wake-alert.md` for detailed implementation spec
3. Implement Phase 1-2: Native foreground service with battery monitoring
4. Implement Phase 3-4: Full-screen intent + Flutter integration
5. Implement Phase 5: Permissions + edge case hardening
6. Use `/implement #1` to begin TDD implementation
