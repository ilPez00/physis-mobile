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
Keep Android SpeechRecognizer for tonight. Re-evaluate tinyASR post-release if license/model size are acceptable.
