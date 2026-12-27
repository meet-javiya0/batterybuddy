# Contributing to Battery Buddy

Thanks for helping. By taking part you agree to the [code of conduct](CODE_OF_CONDUCT.md), and that
your contributions are licensed under the project's [MIT License](LICENSE).

## Reporting bugs and suggesting features

Use the [issue forms](https://github.com/meet-javiya0/batterybuddy/issues/new/choose), and search
existing issues first. For security problems, follow [SECURITY.md](SECURITY.md) instead.

For anything larger than a small fix, open an issue before writing code so we can agree on the approach.

## Making a change

1. Fork the repository and create a branch from `main`, such as `fix/alert-not-closing`.
2. Set up the project as described in the [README](README.md#build-from-source).
3. Make the change. Add a test for any behaviour you add or fix.
4. Run the same checks as CI:

   ```bash
   cd android
   ./gradlew lintDebug testDebugUnitTest assembleDebug
   ```

5. Add a line under **Unreleased** in [CHANGELOG.md](CHANGELOG.md) if users will notice the change.
6. Open a pull request against `main`. Keep it to one fix or feature, and add screenshots for UI changes.

### Testing by hand

You can fake the battery on a device or emulator:

```bash
adb shell dumpsys battery set ac 1
adb shell dumpsys battery set level 80
adb shell dumpsys battery reset
```

## Code style

- Follow the [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html).
- Put user-visible text in `strings.xml`.
- Do not add the internet permission, analytics or proprietary dependencies.

## Commit messages

Use [Conventional Commits](https://www.conventionalcommits.org/): `feat:`, `fix:`, `docs:`, `test:`,
`refactor:` or `chore:`, followed by a short description.
