# Magnus Kotlin

<p align="center">
  <strong>An offline-first Android chess app—with a real Stockfish opponent.</strong>
  <br />
  Full chess rules, flexible clocks, and a polished Compose interface. No ads,
  tracking, or online dependencies.
  <br /><br />
  <strong>Developed by Adam Maulana Hakim</strong>
</p>

<p align="center">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white" />
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white" />
  <img alt="Material 3" src="https://img.shields.io/badge/Material%203-6750A4" />
  <img alt="Stockfish" src="https://img.shields.io/badge/Stockfish-2E7D32" />
  <img alt="MVVM" src="https://img.shields.io/badge/Architecture-MVVM-546E7A" />
  <img alt="chesslib 1.3.7" src="https://img.shields.io/badge/chesslib-1.3.7-455A64" />
</p>

> A native chess experience built for thoughtful play: complete rules, customizable time controls, and an offline Stockfish engine, all running on Android.

**Package:** `com.magnuskotlin.chess` · **Platform:** Android · **Category:** Mobile App / Game Development

## At a glance

| ♟️ Chess, properly handled | ⏱️ Clocks you can trust | 🤖 Play offline |
| --- | --- | --- |
| Legal moves, SAN notation, promotion, draws, checkmate, undo, restart, and board flipping behind a `GameEngine` interface. | Bullet, Blitz, Rapid, and validated custom controls, driven by Android's monotonic elapsed-realtime clock. | Bundled Stockfish for `arm64-v8a`, connected through a Kotlin UCI client and Android process adapter. |

## Engineering highlights

### Offline-first by design

Play pass-and-play or against the bundled computer without an account, network connection, ads, or tracking. Sound cues are synthesized on-device; board themes, audio, haptics, and animation preferences are stored locally.

### A real Android chess clock

Clock timing uses `SystemClock.elapsedRealtime()` rather than wall-clock time, with pause/resume handling, undo snapshots, promotion-safe turn changes, and timeout results that account for whether a mate is possible. Presets include Bullet (1+0), Blitz (3+2), and Rapid (10+0, 15+10); custom controls validate 1–180 minutes and 0–60 seconds increment.

### Stockfish on-device

The `arm64-v8a` Stockfish executable is packaged as `libstockfish.so` and launched from Android's `nativeLibraryDir` through a platform adapter. A platform-independent UCI client handles engine communication, color selection (White, Black, or Random), difficulty, paired undo, and process cleanup. The opening-move smoke test ran on physical Android 16 hardware.

### Responsive, considered UI

Jetpack Compose and Material 3 power portrait and landscape layouts, three persisted board themes, optional synthesized audio and haptics, and configurable move animations. UI state is immutable and restored through `SavedStateHandle`.

## Screenshots

Screenshots are not included yet. Replace a slot with a Markdown image reference when you have a capture.

<table>
  <tr>
    <td align="center" width="50%"><sub>PORTRAIT SCREENSHOT SLOT</sub><br /><strong>Home</strong><br /><code>docs/screenshots/home.png</code></td>
    <td align="center" width="50%"><sub>PORTRAIT SCREENSHOT SLOT</sub><br /><strong>Time Control / Setup</strong><br /><code>docs/screenshots/setup.png</code></td>
  </tr>
  <tr>
    <td align="center" width="50%"><sub>PORTRAIT OR LANDSCAPE SCREENSHOT SLOT</sub><br /><strong>Active Game vs Stockfish</strong><br /><code>docs/screenshots/game.png</code></td>
    <td align="center" width="50%"><sub>PORTRAIT SCREENSHOT SLOT</sub><br /><strong>Settings</strong><br /><code>docs/screenshots/settings.png</code></td>
  </tr>
</table>

## Built with

| Area | Technologies |
| --- | --- |
| Language & UI | Kotlin · Jetpack Compose · Material 3 |
| Architecture & navigation | MVVM · immutable UI state · `SavedStateHandle` · Navigation Compose |
| Chess rules | `chesslib` 1.3.7 behind a `GameEngine` interface |
| Computer opponent | Stockfish UCI · Kotlin protocol client · Android process adapter · `arm64-v8a` |
| Time & persistence | `SystemClock.elapsedRealtime()` · SharedPreferences |
| Feedback & motion | Synthesized Android audio · Compose haptics · Compose animations |
| Build & assets | Gradle Kotlin DSL · Cburnett SVG / Android VectorDrawable pieces |

## Tests & device verification

- **64 unit tests** cover chess models and rules, UCI communication, clock behavior with a fake monotonic time source, ViewModel integration, feedback, and settings persistence.
- **21 Compose / instrumentation tests** cover screens, themes, and chessboard UI.
- Instrumentation and the Stockfish opening-move smoke test were run on a **physical Nubia V80 Max (Android 16, `arm64-v8a`)**.

## Licensing & release notes

- The Cburnett chess-piece artwork is documented under **BSD 3-Clause** in [`docs/asset-provenance.md`](docs/asset-provenance.md).
- Stockfish is distributed under **GPLv3**. The repository's [`Stockfish integration and licensing notes`](docs/stockfish-license.md) document the bundled binary and its current status: upstream revision, source/build provenance, required notices, and corresponding-source details still need verification before public release. The successful device smoke test does not establish those details.

---

<p align="center"><sub>Developed by Adam Maulana Hakim · Built for focused, offline chess.</sub></p>
