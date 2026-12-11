# HotStudio Mailer

Native Android application built with Kotlin and Jetpack Compose (application id `tr.hotstudio.mailer`, compile/target SDK 34, min SDK 26).

## Cloud build

GitHub Actions builds `app-debug.apk` with JDK 17, Gradle 8.7, Android platform 34 and build-tools 34.0.0. Open **Actions → Build HotStudioMailer debug APK** and run the workflow (or push a change). Download `HotStudioMailer-debug-apk` from the run's Artifacts section. The workflow writes runner-specific `local.properties`; it is intentionally not committed.

## Current app features

- On-device Turkish keyword-based intent suggestions and 19 editable email templates.
- Scenario browser with 200 entries.
- Gmail SMTP over SSL; configure a Gmail app password (never your account password) in Settings.
- Encrypted preferences for the mail account/app password and PIN, PIN lock, and biometric unlock where available.
- WorkManager queue for background sending. Android may defer periodic work according to system battery/network policies.

Use a private GitHub repository. No credentials belong in source control or the source archive.

## Important limitations

This is the initial native implementation. Intent recognition is a small offline keyword matcher, not a trained language model. Review generated messages before sending. Gmail may require two-step verification and an app password. Background work is subject to Android scheduling and is not an exact-time delivery guarantee.
