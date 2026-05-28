# Contributing to Battery Buddy

Thank you for your interest in contributing! This document explains how to get involved.

---

## 📋 Table of Contents

- [Code of Conduct](#code-of-conduct)
- [How to Contribute](#how-to-contribute)
- [Development Setup](#development-setup)
- [Project Structure](#project-structure)
- [Coding Standards](#coding-standards)
- [Submitting a Pull Request](#submitting-a-pull-request)
- [Reporting Bugs](#reporting-bugs)
- [Requesting Features](#requesting-features)

---

## Code of Conduct

Be respectful, constructive, and inclusive. Harassment of any kind will not be tolerated.

---

## How to Contribute

1. **Fork** the repository
2. **Create a branch** from `main`: `git checkout -b feat/your-feature-name`
3. **Make your changes** following the coding standards below
4. **Test** on a physical Android device
5. **Commit** with a clear message (see commit style below)
6. **Push** to your fork and open a **Pull Request**

---

## Development Setup

### Requirements

- Flutter SDK ≥ 3.10.0
- Android Studio or VS Code with Flutter/Dart extensions
- A physical Android device (API 24+) for accurate battery data

### Steps

```bash
# 1. Fork and clone
git clone https://github.com/YOUR_USERNAME/battery-buddy.git
cd battery-buddy

# 2. Install dependencies
flutter pub get

# 3. Run on device
flutter run

# 4. Run tests
flutter test
```

---

## Project Structure

See [README.md](README.md#architecture) for the full architecture overview.

Key areas:

| Area | Location | Notes |
|---|---|---|
| Battery data | `lib/services/battery_service.dart` | Dart-side stream |
| Native channel | `android/app/src/main/kotlin/…/MainActivity.kt` | Kotlin platform channel |
| Screens | `lib/presentation/` | One folder per screen |
| Shared widgets | `lib/widgets/` | Reusable across screens |
| Theme | `lib/theme/app_theme.dart` | Dark AMOLED palette |

---

## Coding Standards

### Dart / Flutter

- Follow [Effective Dart](https://dart.dev/guides/language/effective-dart) style
- Use `const` constructors wherever possible
- Prefer `final` over `var`
- Keep widget files under **500 lines** — split into sub-widgets if needed
- Use relative imports for internal files (never `package:batterybuddy/…`)
- No hardcoded strings in UI — use named constants or a localization key

### Kotlin (Android)

- Follow [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html)
- Wrap all platform channel handlers in `try/catch` and call `result.error(…)` on failure
- Release `MediaPlayer` resources in `onDestroy`

### Commit Messages

Use [Conventional Commits](https://www.conventionalcommits.org/):

```
feat: add battery health color coding
fix: prevent alert re-trigger after returning from alert screen
chore: bump battery_plus to 7.1.0
docs: update FAQ with charging speed explanation
refactor: extract session timer into its own widget
```

---

## Submitting a Pull Request

- Target the `main` branch
- Keep PRs focused — one feature or fix per PR
- Include a clear description of **what** changed and **why**
- Add screenshots or a screen recording for UI changes
- Ensure `flutter analyze` passes with no errors

---

## Reporting Bugs

Open a [GitHub Issue](../../issues/new) and include:

1. **Device model** and **Android version**
2. **Steps to reproduce**
3. **Expected behavior** vs **actual behavior**
4. **Logcat output** if available (`adb logcat | grep batterybuddy`)

---

## Requesting Features

Open a [GitHub Issue](../../issues/new) with the label `enhancement` and describe:

1. The problem you're trying to solve
2. Your proposed solution
3. Any alternatives you've considered

---

## Questions?

Open a [Discussion](../../discussions) rather than an issue for general questions.
