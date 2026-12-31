# Physis Mobile — Release Notes

## Current artifact
Debug APK (unsigned release): `app/build/outputs/apk/debug/app-debug.apk`.

## Signing
No release keystore is present in this repository or on the build hosts (omo-ts, pansa).
To produce a signed release:
1. Generate a keystore: `keytool -genkeypair -v -keystore physis-release.jks -alias physis -keyalg RSA -keysize 2048 -validity 10000`.
2. Add signing config to `app/build.gradle.kts` (signingConfigs.release) referencing the keystore via env vars (KEYSTORE_PATH, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD). Never commit the keystore or passwords.
3. Run `./gradlew assembleRelease`.

## Blocker
Keystore not available in CI or on build hosts. Release remains debug-labeled until a keystore is provisioned and wired into CI secrets.
