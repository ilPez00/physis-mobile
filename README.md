# Physis Mobile

**Physis Mobile** is the Android companion to the [Physis](https://github.com/ilPez00/physis-next) ecosystem: a reality-first personal computer in your pocket.

It is not a chatbot. It is a persistent, typed world model that observes, represents, and acts on reality — organized around **objects, intentions, relationships, transformations, and possibilities** rather than applications.

## Features

### Core
- **Home** — three profiles (Simple / Everyday / Expert) over one state.
  - *Simple*: large labeled buttons, voice-friendly, works offline (elderly-accessible).
  - *Everyday*: conventional launcher + universal search + context card.
  - *Expert*: full Field, agents, evidence, infrastructure.
- **Field** — persistent cognitive workspace with semantic zoom (World → Domain → Entity → Evidence), graph/list/timeline/table projections, epistemic lens (Observed/Represented/Possible), temporal slider, long-press context menu, pinch zoom.
- **Carry** — persistent semantic clipboard of typed objects (text, URLs, documents, contacts, entities, images) with multi-selection operations.
- **Inbox** — unprocessed captures; keep/relate/discard.
- **Memory** — persistent local observations with search and sync status.
- **Inspector** — object properties, relationships, evidence, provenance.
- **Agents** — persistent remote sessions (Hermes, OpenCode, custom).
- **Delta** — what changed since last check, with implications.
- **Lens** — camera viewport with ML Kit OCR.
- **Atlas** — geographic projection (osmdroid).
- **Studio** — reusable instruments (saved views, shortcuts).
- **Settings** — endpoints, tokens, LLM config, profiles, data, sync, accessibility, about.

### Capture & input
- Universal magic textbox with intent routing (observe / query / launch / delegate).
- Voice input via Android SpeechRecognizer.
- Camera + OCR (CameraX + ML Kit).
- Share target (text, images, PDFs).
- Physis IME (system-wide keyboard with Physis ribbon).

### On-device engine
- Bundled Rust engine (`libphysis_mobile_engine.so`, arm64-v8a) built from `physis-kernel`.
- JNI bridge: `PhysisEngine.version()`, `observe()`, `nodeCount()`.
- Observations sync from Room to the on-device engine; engine status shown in Home and Settings.
- Works fully offline; remote sync is best-effort with WorkManager retry.

### Accessibility
- TalkBack semantics on Field nodes and buttons.
- Reduced-motion support.
- Content descriptions on all icons.
- Simple mode: 72 dp+ touch targets, large text, stable layout.
- Font scaling up to 2.0x.

## Build

```bash
./gradlew assembleDebug      # debug APK
./gradlew assembleRelease     # signed release (requires KEYSTORE_PATH etc.)
./gradlew testDebugUnitTest   # unit tests
./gradlew connectedDebugAndroidTest  # instrumentation (device/emulator)
```

Requires Android SDK 35, JDK 17, Gradle 8.7.

## Architecture

```
Compose UI → ViewModel/StateFlow → Interaction reducer → Domain use cases
  → Capability registry → { Android APIs, Local store (Room), Remote Physis adapter,
                            Embedded Rust adapter (JNI), Agent adapters }
```

Modules: `core/designsystem`, `core/domain`, `core/data`, `core/security`, `core/capabilities`, `feature/*`, `integration/*`.

## License
Apache 2.0.

## Status
v0.2-dev. Builds green. 63 MB debug APK. See `CAPABILITY_MATRIX.json`, `DESIGN_SYSTEM.md`, `UX_AUDIT.md`, `SCREEN_INVENTORY.md`, `RELEASE.md`.
