# 🔋 Battery Buddy

> A minimal, offline-first Android app that monitors your battery in real time and alerts you when charging is complete — no ads, no tracking, no internet required.

[![Flutter](https://img.shields.io/badge/Flutter-3.10%2B-02569B?logo=flutter)](https://flutter.dev)
[![Dart](https://img.shields.io/badge/Dart-3.0%2B-0175C2?logo=dart)](https://dart.dev)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84?logo=android)](https://developer.android.com)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

## ✨ Features

| Feature | Details |
|---|---|
| **Live Battery Level** | Real-time percentage with arc visualizer |
| **Charging Stats** | Voltage (mV), current (mA), estimated wattage (W) |
| **Temperature Monitor** | Live °C reading with optional overheat alerts |
| **Battery Health** | Good / Overheat / Dead / Over Voltage / Cold |
| **Cycle Count** | Android 14+ only (API 34+) |
| **Threshold Alert** | Audible alarm when battery hits your set % |
| **Session Timer** | Tracks how long the device has been charging |
| **Fully Offline** | Zero network calls, zero permissions beyond battery |

---

## 📱 Screenshots

> _Add your own screenshots here after building the app._

---

## 🏗️ Architecture

```
lib/
├── main.dart                          # App entry point, theme & router setup
├── core/
│   └── app_export.dart                # Barrel exports for shared imports
├── theme/
│   └── app_theme.dart                 # Dark AMOLED theme configuration
├── routes/
│   └── app_routes.dart                # go_router route definitions
├── services/
│   └── battery_service.dart           # Real device battery data via platform channel
├── widgets/                           # Shared/reusable widgets
│   ├── app_scaffold.dart
│   ├── app_navigation.dart
│   ├── custom_icon_widget.dart
│   ├── custom_image_widget.dart
│   ├── empty_state_widget.dart
│   ├── loading_skeleton_widget.dart
│   ├── status_badge_widget.dart
│   └── custom_error_widget.dart
└── presentation/
    ├── home_dashboard_screen/         # Main monitoring screen
    │   ├── home_dashboard_screen.dart
    │   └── widgets/
    │       ├── battery_arc_widget.dart
    │       ├── charging_stats_row_widget.dart
    │       ├── monitoring_toggle_widget.dart
    │       ├── quick_stat_cards_widget.dart
    │       └── session_info_widget.dart
    ├── alert_screen/                  # Full-screen alert when threshold is reached
    │   ├── alert_screen.dart
    │   └── widgets/
    │       ├── alert_hero_widget.dart
    │       ├── alert_session_summary_widget.dart
    │       └── stop_alert_button_widget.dart
    └── settings_screen/               # User preferences
        ├── settings_screen.dart
        └── widgets/
            ├── about_section_widget.dart
            ├── alert_behavior_widget.dart
            ├── settings_section_card_widget.dart
            ├── temperature_alert_widget.dart
            └── threshold_slider_widget.dart

android/
└── app/src/main/kotlin/com/example/batterybuddy/
    └── MainActivity.kt                # Platform channels: battery info + alarm sound
```

### Platform Channels

Battery Buddy uses two native Android platform channels:

| Channel | Purpose |
|---|---|
| `com.batterybuddy/battery_info` | Reads temperature, voltage, health, current (mA), cycle count from `BatteryManager` |
| `com.batterybuddy/alert_sound` | Plays / stops the device's default alarm ringtone via `MediaPlayer` |

### Data Flow

```
BatteryManager (Android) ──► MainActivity.kt (Kotlin)
                                    │
                          Platform Channel (MethodChannel)
                                    │
                          BatteryService (Dart)
                                    │
                          StreamController<BatteryData>
                                    │
                    ┌───────────────┴───────────────┐
             HomeDashboardScreen            AlertScreen
```

---

## 🚀 Getting Started

### Prerequisites

| Tool | Version |
|---|---|
| Flutter SDK | ≥ 3.10.0 |
| Dart SDK | ≥ 3.0.0 |
| Android Studio / VS Code | Latest stable |
| Android device or emulator | API 24+ (Android 7.0+) |

> **Note:** This app targets Android only. The iOS and web directories exist as Flutter scaffolding but the native battery platform channel is Android-only.

### 1. Clone the repository

```bash
git clone https://github.com/YOUR_USERNAME/battery-buddy.git
cd battery-buddy
```

### 2. Install dependencies

```bash
flutter pub get
```

### 3. Run on a connected Android device

```bash
flutter run
```

> For best results, run on a **physical device** — emulators report fake battery data.

### 4. Build a release APK

```bash
flutter build apk --release --split-per-abi
```

This produces three smaller ABI-specific APKs in `build/app/outputs/flutter-apk/`:
- `app-arm64-v8a-release.apk` — modern 64-bit devices (recommended)
- `app-armeabi-v7a-release.apk` — older 32-bit devices
- `app-x86_64-release.apk` — x86 emulators

---

## 📦 Dependencies

| Package | Version | Purpose |
|---|---|---|
| `flutter` | SDK | Core framework |
| `go_router` | ^14.6.1 | Declarative routing |
| `battery_plus` | ^7.0.0 | Battery level & charging state stream |
| `shared_preferences` | ^2.2.2 | Persist user settings locally |
| `sizer` | ^2.0.15 | Responsive layout sizing |
| `flutter_svg` | ^2.0.9 | SVG asset rendering |
| `google_fonts` | ^6.1.0 | IBM Plex Sans typography |
| `cached_network_image` | any | Network image caching |

---

## ⚙️ Configuration

All user preferences are stored locally via `SharedPreferences`. No backend, no account, no sync.

| Key | Type | Default | Description |
|---|---|---|---|
| `alert_threshold` | `int` | `80` | Battery % that triggers the alarm |
| `monitoring_enabled` | `bool` | `false` | Whether monitoring is active |
| `temperature_alert_enabled` | `bool` | `false` | Enable overheat alerts |
| `temperature_threshold` | `double` | `45.0` | °C threshold for temperature alert |

---

## 🤝 Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) before submitting a pull request.

---

## 📄 License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

---

## 🙋 FAQ

**Q: Why is the charging speed (W) lower than my charger's rated wattage?**  
A: The wattage shown is calculated from real-time voltage × current reported by `BatteryManager`. Android throttles charging speed based on battery temperature, charge level, and thermal limits — so a 33W charger may only deliver 5–10W when the battery is nearly full or hot. This is accurate and expected behavior.

**Q: Why is cycle count not showing?**  
A: Cycle count requires Android 14 (API 34+). On older versions the card is hidden and a note is shown in Settings.

**Q: Does this work on iOS?**  
A: The UI compiles for iOS but the native battery detail platform channel is Android-only. Battery level via `battery_plus` works on iOS; temperature, voltage, current, and health do not. Appreciate if anyone can contribute to this and add support for the iOS.

**Q: Does this require internet?**  
A: No. Zero network calls are made. The `INTERNET` permission is not declared in `AndroidManifest.xml`.
