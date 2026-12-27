# Changelog

This project follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and
[Semantic Versioning](https://semver.org/).

## [Unreleased]

First public release, as 2.2.0: Battery Buddy rewritten as a native Android app.

### Added

- The alert rings and vibrates like an alarm until you stop it or unplug, for up to 45 seconds. It uses
  the alarm volume, so it is heard in silent mode.
- Choose the battery percentage for the alert, from 50% to 100%.
- Monitoring runs only while the charger is connected, so its notification is gone the rest of the time.
- Monitoring resumes after a reboot or app update.
- A card on the home screen when notifications or full-screen alerts are turned off.
- Support for all processor types, not only arm64.
- Screen reader support for the battery gauge and the monitoring switch.

### Changed

- Targets Android 16 (API 36).
- The release download is under 1 MB.
- The alert says "Battery charged!" instead of "Battery Full!", since it can appear before 100%.

### Fixed

- The alert screen stayed open after the charger was unplugged.
- The home screen did not update while monitoring was off.
- The level briefly showed 0% when a charger was connected or disconnected.
- No alert on phones that stop charging at 80% to protect the battery.
- Repeated alerts while the level moved just around the alert level.
- Stopping the alert was forgotten when the app restarted.
- The alarm that restarts monitoring ran only once, and could not start the service.
- The switch showed monitoring as on when the system had stopped it.
- The Allow button in the permission dialog did nothing.
- Dark theme text was unreadable, and the launcher icon was invisible.
- Content was cut off in landscape.

### Removed

- The unused permission to ignore battery optimisation.
