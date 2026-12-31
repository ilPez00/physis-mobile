# Physis Mobile — Design System

Tokens (source: `app/src/main/kotlin/xyz/physis/mobile/ui/theme/Theme.kt`).

## Colors
- Graphite `#151519` (PhysisNearBlack) — app background
- Dark surface `#202026` (PhysisSurface) — cards
- Dark surface 2 `#2A2A32` (PhysisSurface2) — elevated
- Light surface `#F7F6F3`
- Violet `#8064A6` — semantic relationships, active intelligence, focus
- Gold `#C4A467` — focus/selected objects, primary action accent
- Text `#E8E6E3`, text dim `#9A9894`, outline `#3A3834`
- Success `#4CAF50`

## Spacing scale
4, 8, 12, 16, 24, 32 dp.

## Radii
Small 8, Medium 12, Large 20 dp.

## Touch targets
Standard 48 dp, Simple profile 72 dp.

## Typography
Material 3 default (Roboto) with sp-based sizes; Simple profile uses 18 sp+ for body.

## Profiles
SIMPLE — large stable labeled controls, no gestures, offline-first.
EVERYDAY — conventional launcher + search + one context card.
EXPERT — full Field, agents, evidence, infrastructure.

## Rules
- One primary action per surface.
- No nested cards, no glassmorphism everywhere, no decorative gradients.
- Gold = focus/selection; Violet = relationships/intelligence.
- Epistemic colors: Observed=green, Represented=violet, Possible=gold.
