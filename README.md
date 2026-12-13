# SAKRA

A native Android cyberpunk rhythm-action roguelite (`com.lunar.sakra`) built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Navigation Compose**, **Jetpack DataStore**, **Google Play Games Services v2**, and a **44.1kHz stereo procedural PCM synthesizer**.

- **GitHub Pages:** https://lunar-entertainment.github.io/sakra/
- **Privacy Policy:** https://lunar-entertainment.github.io/sakra/privacy.html
- **Website:** https://www.strombackfamily.com

## Highlights
- **6 Procedural Stereo Synthwave Tracks** (`NIGHTDRIVE`, `NEON GRID`, `RONIN BLADE`, `GLITCH FUNK`, `APEX OVERDRIVE`, `HYPERDRIVE`) with kick-triggered sidechain ducking, dotted-8th ping-pong delay, and combo-reactive layering—zero external audio assets.
- **Beat-Locked Combat & Telegraphs:** Cyan Left Strike (Dodge Right), Magenta Right Strike (Dodge Left), Gold Heavy Strike (Parry with 40ms hit-stop), and Purple Feint (Hold steady).
- **Roguelite Progression:** 5 enemy archetypes + Endless Overdrive, between-wave modifier drafts (*Shockwave Parry*, *Phantom Step*, *Tempo Overclock*, *Vampiric Rhythm*, *Wide Guard*, *Glass Cannon*, *Resonant Core*, *Combo Surge*), and persistent Modifier Codex.
- **Settings & Calibration:** `-150ms` to `+150ms` audio/visual offset with an interactive 8-tap beat calibration pad, Master/Music/SFX mixer, haptics toggle, and Buttons + Swipe or Buttons Only controls.
- **Google Play Games Services v2:** Leaderboards (High Score & Best Wave) and 6 achievements with graceful local fallback.

## Build & Test
```bash
./gradlew testDebugUnitTest assembleDebug
```
