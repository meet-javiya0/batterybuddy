# Battery Buddy

[![CI](https://github.com/meet-javiya0/batterybuddy/actions/workflows/ci.yml/badge.svg)](https://github.com/meet-javiya0/batterybuddy/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

An Android app that tells you when your battery reaches the level you choose, so you can unplug the charger.
It works offline, with no ads, no tracking and no internet permission.

## Features

- Live battery level and charging status
- Monitoring starts when you plug in and stops when you unplug, with a notification while it runs
- Choose the alert level, from 50% to 100% (80% by default)
- Rings and vibrates like an alarm until you press **Stop alarm** or unplug (45 seconds at most)
- Wakes the screen with a full-screen alert
- One alarm per charging session
- Resumes after a reboot or app update
- Light and dark themes

Planned features are in the [roadmap](docs/ROADMAP.md).

## Install

There are no published releases yet. When there are, APKs will be on the
[releases page](https://github.com/meet-javiya0/batterybuddy/releases). Until then, build from source.

Requires Android 8.0 (API 26) or newer.

## Build from source

You need JDK 17 and the Android SDK (platform 36). Android Studio includes both: open the
`android/` folder. From the command line, set `ANDROID_HOME` and run:

```bash
cd android
./gradlew installDebug        # build and install on a connected device
./gradlew testDebugUnitTest   # run the tests
./gradlew lintDebug           # run lint
./gradlew assembleRelease     # small, optimised APK (unsigned unless a keystore is set up)
```

Debug builds are over ten times larger than release builds, so judge the app's size by the release build.

## Permissions

| Permission | Why |
|---|---|
| Notifications | Show the monitoring status and the alert |
| Full-screen intent | Wake the screen for the alert |
| Foreground service (special use) | Keep watching the battery in the background |
| Exact alarms | Start monitoring when you plug in, and restart it if the system stops it. Without this, monitoring runs all the time |
| Run at startup | Resume monitoring after a reboot |
| Vibrate | Vibrate with the alarm |
| Keep awake | Keep ringing while the screen is off |

See the [privacy policy](PRIVACY.md).

## Project layout

The app is written in Kotlin with Jetpack Compose, under `android/app/src/main/java/com/batterybuddy/`:

| Package | Contents |
|---|---|
| `data` | Battery broadcasts, saved preferences and the repository |
| `notification` | Channels, notifications and the rules for when to alert |
| `service` | The foreground service, and what starts it: the charger, a reboot or the user |
| `alarm` | The alarm that restarts a killed service |
| `ui` | Home and alert screens |
| `di` | Dependency container |

`lib/`, `ios/`, `test/`, `assets/` and `pubspec.yaml` are the original Flutter version. They are kept
only for reference and are not built. The [design document](docs/architecture/epic-001-design.md)
describes the original plan for the native app; where they differ, the code is right.

## FAQ

**Monitoring stops after a while.** Some manufacturers stop background apps aggressively. See
[dontkillmyapp.com](https://dontkillmyapp.com) for your phone's settings.

**The alert doesn't wake my screen.** On Android 14 and newer, full-screen notifications may need to
be allowed. The home screen shows a card when they are off.

## Contributing

Contributions are welcome. Start with [CONTRIBUTING.md](CONTRIBUTING.md) and the
[code of conduct](CODE_OF_CONDUCT.md). Report security problems as described in [SECURITY.md](SECURITY.md).

## License

[MIT](LICENSE)
