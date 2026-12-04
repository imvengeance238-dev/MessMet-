# MessMate AI

Native Android application for `com.messmate.ai`, built with Kotlin, Jetpack Compose, Hilt, Room, WorkManager, and Supabase.

## Build requirements

- JDK 17
- Android SDK 35
- Gradle 8.9 (use the included wrapper; no separate Gradle installation is needed)

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

Both variants build immediately with the permanent `signing/debug.jks`. Without optional release Actions Secrets, both APKs always have the same stable SHA-1/SHA-256; no runner-generated debug keystore is used. See [signing/README.md](signing/README.md) for the fingerprints and optional private production-release setup.

## Supabase configuration

The Supabase URL and publishable anonymous key are configured in `app/build.gradle.kts`, and the Google web client ID used for authentication is configured in `app/src/main/res/values/strings.xml`. No `google-services.json` or Firebase SDK is required. If Google sign-in is enabled, register the permanent fallback fingerprints from [signing/README.md](signing/README.md) with the OAuth Android client for `com.messmate.ai`.

## Continuous integration

`.github/workflows/android-build.yml` uses JDK 17, runs debug unit tests, assembles both APK variants, verifies both with `apksigner verify --print-certs`, and uploads them as build artifacts. If `KEYSTORE_BASE64` is absent, the workflow asserts that both APKs match the permanent development certificate.
