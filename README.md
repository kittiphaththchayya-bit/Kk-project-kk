# KK Game x — Phase 1

Android Studio project for the first phase of KK Game x.

## Included
- Custom RGB dark gaming UI with side navigation
- Dashboard
- Game Center: lists launchable apps and opens selected apps
- RAM usage, battery percentage, battery temperature and Android thermal status
- Performance page with transparent FPS availability notice
- GitHub Actions workflow to build and upload a debug APK

## Build locally
1. Open this folder in Android Studio.
2. Use JDK 17.
3. Let Android Studio sync Gradle.
4. Run `:app:assembleDebug`.
5. APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Build with GitHub Actions
Push the project to a GitHub repository on `main` or `master`, then open Actions.
Run **Build KK Game x APK** manually, or let it run on push.
Download the `KK-Game-x-debug-apk` artifact from the workflow run.

## Important FPS limitation
This Phase 1 app does not claim to read FPS from other games. Standard Android APIs do not provide a universal public API for third-party apps to read another game's FPS or frame time. The dashboard intentionally labels the sample graph as UI-only. A supported measurement source can be investigated in a later phase.
