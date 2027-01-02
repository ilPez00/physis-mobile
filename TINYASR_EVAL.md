# tinyASR Evaluation

## Candidate
Telegram's tinyASR (lightweight on-device speech recognition).

## Status
Pending evaluation. Need to verify:
- License compatibility with Apache 2.0 distribution.
- Model size and download mechanism.
- Android integration (JNI/ONNX runtime) feasibility.
- Accuracy vs Android built-in SpeechRecognizer.

## Current implementation
Android built-in `SpeechRecognizer` (no model download, device-dependent accuracy). Used in Field input bar.

## Decision
Keep Android SpeechRecognizer as the default on-device ASR (no model download, works offline, device-dependent accuracy). sherpa-onnx (Apache 2.0, supports Whisper/Paraformer) is a viable upgrade path for higher accuracy; integration deferred to P2 due to native lib + model file size (~50 MB+). Telegram tinyASR could not be located (no public repository found); re-evaluate if a verifiable source becomes available.
