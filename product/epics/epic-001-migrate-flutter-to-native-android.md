---
id: epic-001
title: Migrate BatteryBuddy from Flutter to Native Android (Kotlin)
status: in-progress
priority: high
business_value: critical
target_quarter: 2026-Q2
owner: ProductOwnerAgent
created: 2026-06-03
updated: 2026-06-03
design_complete: true
design_docs:
  - docs/architecture/epic-001-design.md
  - product/specs/spec-001-native-android-migration.md
design_summary: "Complete MVVM architecture with Jetpack Compose UI, foreground service for background monitoring, Kotlin Coroutines + Flow for reactive battery data streaming, SharedPreferences for once-per-session alert tracking, and AlarmManager fallback. 27 files organized across 9 packages with manual DI."
related_stories: []
---

## Problem Statement

BatteryBuddy was originally built in Flutter to enable cross-platform development. However, the app is inherently Android-only (it relies on Android-specific APIs: foreground services, `ACTION_POWER_CONNECTED`/`DISCONNECTED` intents, `BatteryManager` sensors, and `POST_NOTIFICATIONS`/`USE_FULL_SCREEN_INTENT` permissions). Flutter adds unnecessary overhead:

- **APK bloat**: Debug builds are ~152MB; Flutter's engine adds ~80MB of binary size that is never leveraged since there is no iOS or web target.
- **Maintenance tax**: Flutter's abstraction layer sits between the app and the Android platform, creating friction when working with platform-specific APIs (foreground services, notifications, broadcast receivers). Every battery or notification feature requires a method channel, increasing complexity.
- **Dependency surface**: Flutter plugins for Android-specific features introduce transitive dependencies, version conflicts, and delayed support for new Android API levels.
- **Build complexity**: Flutter's build system adds Gradle complexity on top of Android's own, doubling build time and configuration surface area.

The solution is a clean-slate rewrite in Kotlin with Jetpack Compose — targeting Android only, measuring in at a fraction of the size, and far more maintainable long-term.

## User Impact

- **End users**: Receive a smaller, faster, more responsive app. APK size drops from ~40MB (release Flutter) to under 10MB (native). App launches faster, uses less disk space, and feels more native.
- **Developers (you)**: Eliminate Flutter dependency overhead. Direct access to Android SDK APIs without method channels. Standard Android build tooling, faster CI, simpler debugging. MVVM architecture with well-defined layers is easier to extend, test, and maintain.
- **Future contributors**: A Kotlin + Jetpack Compose codebase is easier to onboard into than a Flutter codebase with custom platform channels. Standard Android conventions apply.

## Success Metrics

| Metric | Current (Flutter) | Target (Native) |
|---|---|---|
| Release APK size | ~40MB (estimated) | **< 10MB** |
| Debug APK size | ~152MB | **< 15MB** |
| Battery monitoring feature | Working | **Fully preserved** |
| 80% threshold alert | Working | **Fully preserved** |
| Charging status detection | Working | **Fully preserved** |
| Foreground service | Working | **Fully preserved** |
| Screen-wake notification alert | Working | **Fully preserved** |
| Home dashboard UI | Working | **Fully preserved** |

## Scope

### In Scope

1. **New native Android project** in Kotlin with Jetpack Compose, clean directory structure (separate repo or top-level `android/` folder).
2. **Battery percentage monitoring** — `BatteryManager` via `registerReceiver` with sticky intent, displayed on home dashboard, updated in foreground service notification.
3. **Charging status detection** — Broadcast receivers for `ACTION_POWER_CONNECTED`, `ACTION_POWER_DISCONNECTED`, `ACTION_BATTERY_CHANGED`.
4. **Foreground service** — `BatteryMonitorService` with high-priority notification channel (low importance ongoing notification during normal monitoring).
5. **80% threshold alert** — When battery reaches ≥80% while charging, show high-priority full-screen intent notification that wakes the screen.
6. **Once-per-charging-session logic** — Track whether alert has been shown in current session (using `SharedPreferences`). Reset when charger disconnects or battery drops below threshold.
7. **Full-screen intent notification** — Dedicated alert activity with:
   - Large battery icon/percentage display
   - Stop button (dismisses + cancels further alerts for this session)
   - 30-second auto-dismiss (using `Handler.postDelayed` or coroutine delay)
   - Screen wake via `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_SINGLE_TOP`
8. **Home dashboard screen** — Jetpack Compose UI showing:
   - Current battery percentage (large circular indicator)
   - Charging status (charging/not charging/full)
   - Monitoring toggle (start/stop foreground service)
   - App info / version
9. **Permission handling** — Runtime requests for:
   - `POST_NOTIFICATIONS` (Android 13+)
   - `USE_FULL_SCREEN_INTENT` (Android 14+)
   - Proper denied/never-ask-again handling
10. **AlarmManager / exact alarm** — For scheduled battery reading fallback (if service is killed by system).

### Out of Scope

- iOS support (Android-only app by design)
- Wear OS / companion app
- Historical battery data / graphs / charts
- Multi-language / i18n support (English only for MVP)
- Dark mode / theming beyond defaults
- Unit/instrumentation tests (out of scope for initial migration, added later)
- CI/CD pipeline setup
- Widget support
- Export/log battery data to file

## Technical Requirements

| Requirement | Decision |
|---|---|
| Language | **Kotlin** (no Java) |
| UI Framework | **Jetpack Compose** (no XML layouts except for alert activity fallback) |
| Architecture | **MVVM** — `ViewModel` + `Repository` pattern |
| Background work | **Foreground Service** with high-priority notification channel |
| State persistence | **SharedPreferences** for once-per-session alert tracking |
| Min SDK | **26** (Android 8.0 Oreo) |
| Target SDK | **34** (Android 14) |
| Build system | Gradle with Kotlin DSL (`.kts`) |
| Compose BOM | Latest stable |
| Concurrency | Kotlin Coroutines + Flow |
| DI | Manual constructor injection (no Hilt/Dagger for MVP) |

## Architecture Overview (High-Level)

```
┌─────────────────────────────────────────────┐
│                   UI Layer                   │
│  (Jetpack Compose Screens / Activities)      │
│  HomeScreen, AlertActivity                   │
├─────────────────────────────────────────────┤
│              ViewModel Layer                 │
│  HomeViewModel, AlertViewModel               │
├─────────────────────────────────────────────┤
│              Repository Layer                │
│  BatteryRepository, SettingsRepository       │
├─────────────────────────────────────────────┤
│              Platform / Service             │
│  BatteryMonitorService (Foreground Service)  │
│  BroadcastReceivers (Charging, Battery)      │
│  NotificationManager / NotificationChannel   │
│  SharedPreferences                           │
└─────────────────────────────────────────────┘
```

## Dependencies

- None — this is a clean-slate rewrite. No dependency on existing Flutter codebase.
- Feature parity with existing Flutter app's behavior must be verified during acceptance.

## Risks and Mitigations

| Risk | Mitigation |
|---|---|
| Foreground service killed by DOZE mode | Use `AlarmManager.setExactAndAllowWhileIdle()` as heartbeat fallback |
| Full-screen intent blocked on Android 14+ | Request `USE_FULL_SCREEN_INTENT` permission; degrade to high-priority notification if denied |
| Permission denied permanently | Show rationale dialog directing to Settings |
| Feature drift from original behavior | Cross-reference existing Flutter app behavior during acceptance testing |



## Design

Architecture and technical specifications have been created for this epic:

- **Architecture Document**: `docs/architecture/epic-001-design.md`
  - Project package structure (27 files across 9 packages)
  - Component architecture diagram with full layer decomposition
  - Data flows: battery monitoring (BroadcastReceiver → Repository → ViewModel → UI) and alert triggering (threshold → notification → activity)
  - Service lifecycle with Android background execution limits and DOZE mode
  - Permission handling state machine with fallback strategies
  - Once-per-session alert state machine
  - Error handling for all failure scenarios
  - Build configuration (ABI splits, minification, proguard)
  - Risk assessment with 10 risks and mitigations
  - 5 Architecture Decision Records (ADR)
  - SLOs and performance targets

- **Technical Specification**: `product/specs/spec-001-native-android-migration.md`
  - Exact package names and class names for all 27 files
  - Gradle dependency list with exact versions (Compose BOM 2024.12.01, AGP 8.7.3, Kotlin 2.0.21)
  - Notification channel IDs and configurations (monitoring LOW, alert HIGH)
  - Intent actions and extras with PendingIntent configuration
  - Detailed screen specifications for Compose UI (Home + Alert)
  - Method signatures for all key classes
  - 10-phase implementation order with Definition of Done per phase
  - Flutter feature parity checklist
  - Manual acceptance test cases
## Notes

- This is a **complete rewrite** — do not attempt incremental migration. Start fresh in a new directory or separate repo.
- The existing Flutter codebase should be archived (tagged) but kept for behavioral reference during acceptance testing.
- No iOS/Web/macOS targets will ever be added — this app is Android-only by design.
- For file organization, consider `android/` at repo root so the project remains a monorepo alongside any future tooling.
