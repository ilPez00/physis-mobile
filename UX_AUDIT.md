# Physis Mobile — UX Audit

## Method
Manual review + Compose semantics. Two iterations:
1. Removed unnecessary complexity (demo data separation, profile gating).
2. Refined hierarchy, accessibility, interaction (Simple/Everyday/Expert homes, TalkBack semantics on Field nodes, reduced-motion support).

## Findings & fixes
- Home was a single layout for all profiles → split into Simple (large buttons) / Everyday (app grid+search) / Expert (original).
- Field nodes lacked content descriptions → added `semantics(mergeDescendants=true)` with label/kind/epistemic.
- Animations ignored reduced-motion → gated on `ANIMATOR_DURATION_SCALE == 0`.
- Deprecated icons caused lint noise → migrated to AutoMirrored.
- Demo data mixed with user observations → workspace column + delete action.

## Remaining
- Font scaling at 2.0x not yet verified on device.
- TalkBack full traversal not yet tested on device.
- Predictive back not implemented.
