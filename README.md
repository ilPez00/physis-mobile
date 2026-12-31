# Physis Mobile

**Portable world-model computer for Android.**

> Your phone remembers, understands and acts. Your applications become tools within a single cognitive environment.

[Download APK](https://github.com/ilPez00/physis-mobile/releases/latest) · [Physis](https://praxisweb.xyz/physis/)

## What it is

Physis Mobile is an Android application that connects your phone to a Physis world-model engine. It is not a chatbot — it is an interface for observing, querying, relating and acting upon a persistent semantic model of your world.

## Install

```
adb install physis-mobile-v0.1.0-debug.apk
```

Or download the APK from [Releases](https://github.com/ilPez00/physis-mobile/releases) and sideload it.

Minimum Android: 8.0 (API 26). Target: Android 15 (API 35).

## Configure

Open Settings → enter your physis-service endpoint and token.

If you are on Tailscale:
- pansa: `http://100.66.51.47:19876`
- omo-ts: `http://100.116.39.57:19876`

You can also configure an OpenAI-compatible inference endpoint as a fallback.

## What works (v0.1.0)

| Feature | Status |
|---|---|
| Home screen with magic textbox | ✓ |
| Intent routing: launch · observe · query · delegate | ✓ |
| Memory: persistent observations, search, timeline | ✓ |
| World: machine browser, coherence nodes, entity index | ✓ |
| Agents: persistent conversations | ✓ |
| Share target: text, URLs, images, PDFs | ✓ |
| Home widget | ✓ |
| Demo mode (no credentials) | ✓ |
| Offline operation (local DB) | ✓ |
| Remote physis-service integration | ✓ |
| Camera / OCR | January |
| Voice input | January |
| Local Rust engine | January |
| Maps / Atlas | January |
| Launcher role | January |

## Architecture

```
Android (Kotlin + Jetpack Compose)
  ├── Room DB        — local observations, conversations, messages
  ├── DataStore      — endpoint, token, LLM config
  ├── PhysisClient   — HTTP adapter for physis-service REST API
  └── OkHttp         — authenticated transport
```

Connects to physis-service 1.11.6 (physis-next). No third-party analytics or tracking.

## Build

```bash
export JAVA_HOME=/usr/lib/jvm/temurin-17-jdk-amd64
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## License

Apache 2.0. See [LICENSE](LICENSE).

## Roadmap

v0.2 — camera ingestion, OCR, local Rust engine via UniFFI, voice input  
v0.3 — launcher role, atlas, semantic notifications, Cyclops BLE  
v1.0 — full offline world model, encrypted sync, automation engine
