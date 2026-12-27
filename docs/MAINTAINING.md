# Maintaining Battery Buddy

What an open source project keeps, why, and what to do when.

## Project records

| File | Purpose | Update it when |
|---|---|---|
| `README.md` | What the app is and how to use it | Features or setup change |
| `LICENSE` | Lets others legally use the code | Rarely |
| `CHANGELOG.md` | What changed for users in each version | Every user-visible change |
| `CONTRIBUTING.md` | How to propose a change | The workflow changes |
| `CODE_OF_CONDUCT.md` | Expected behaviour and how to report problems | Rarely |
| `SECURITY.md` | How to report vulnerabilities privately | Rarely |
| `PRIVACY.md` | What data is used; app stores require it | Permissions or stored data change |
| `docs/ROADMAP.md` | Ideas and direction | Plans change |
| `.github/` | Issue forms, pull request template, CI | As needed |
| `fastlane/metadata/` | Store listing, read by F-Droid | Every release |

Git history, issues, pull requests and tagged releases are the rest of the record. Discuss decisions in
issues rather than private chat so others can find them.

## One-time setup

- [ ] Merge the open source files into `main`.
- [ ] **Settings → Advanced Security**: turn on private vulnerability reporting, Dependabot alerts,
      secret scanning and push protection. `SECURITY.md` depends on the first.
- [ ] **Settings → Rules**: for `main`, require a pull request and the `build` check.
- [ ] Add a repository description and topics, such as `android`, `battery`, `kotlin`, `jetpack-compose`.
- [ ] Add contact details to your GitHub profile for code of conduct reports.
- [ ] Add screenshots to the README and `fastlane/metadata/android/en-US/images/phoneScreenshots/`.
- [ ] Set up release signing (below).
- [ ] Label a few small issues `good first issue`.

### Release signing

Android only installs an update if it is signed with the same key as the installed version. **If you lose
the key, users must uninstall the app to update.** Keep a backup outside this repository and never commit it.

```bash
keytool -genkeypair -v -keystore release.jks -alias batterybuddy -keyalg RSA -keysize 4096 -validity 10000
```

Then add these under **Settings → Secrets and variables → Actions**:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | Output of `base64 -w0 release.jks` |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | `batterybuddy` |
| `KEY_PASSWORD` | Key password |

## Regular work

- Reply to new issues and pull requests, even if only to say when you can look at them.
- Merge only when CI passes. Update libraries before a release; `./gradlew lintDebug` lists newer versions.
- Raise `targetSdk` every year; Google Play requires a recent one.

## Releasing

Versions follow [Semantic Versioning](https://semver.org/): fixes raise the last number, features the
middle one, and breaking changes the first.

1. In `android/app/build.gradle.kts`, set `versionName` and increase `versionCode` by one.
2. In `CHANGELOG.md`, rename **Unreleased** to `[X.Y.Z] - YYYY-MM-DD` and add a new empty **Unreleased**.
3. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (500 characters at most).
4. Test on a real device: the alarm rings on a locked phone, stops with the button, stops on unplug,
   and monitoring resumes after a reboot.
5. Merge to `main`, then tag it:

   ```bash
   git tag -a vX.Y.Z -m "vX.Y.Z"
   git push origin vX.Y.Z
   ```

6. The release workflow creates a **draft** release with the signed APK. Install that APK, check it, add
   the changelog, and publish.

## Where to publish

- **GitHub Releases**: works with the steps above.
- **F-Droid**: free, and suits an app with no trackers. Follow its
  [submission guide](https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/).
- **Google Play**: needs a paid developer account. Expect to justify the special-use foreground service
  and full-screen intent permissions.
