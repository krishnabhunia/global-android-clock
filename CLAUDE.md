# Clock & Temp (formerly Global Clock) — working agreement (read this first)

App name shown to users: **Clock & Temp** (`AppVersion.APP_NAME` and the manifest label, kept equal
by `AppNameTest`). Never rename the package or the `GlobalClock_<version>.zip` files: installed
copies look for exactly those names.

World-clock Android app, moved out of Kalam's Clocks tab on 2-Dec-2026.
Source of the move: `krishnabhunia/kalam-android-apk` commit `66e0f31c205963a8d381c5ebd7679f006d3b6024` (v1.24.2).

## Project constants

- Package `com.krishna.globalclock` · Kotlin/Compose · minSdk 26 · targetSdk 34 · compose BOM 2024.06.00.
- Accent `#5B21B6`. Artifact `GlobalClock_<version>.zip` → `Android/GlobalClock_<version>.apk`.
- Versions `x.y.z` are allocated by `tools/ci_version.py` in the Software workflow, never by hand.
  `android/app/build.gradle` and `AppVersion.kt` are rewritten by CI; `version_gate.py` fails on drift.
- This repository uses SHA-256 object ids (64 hex characters). Do not assume 40.

## Process rules (Krishna's)

1. Build only on the explicit word "build" or "release". A bug report, question or feature
   request gets root cause + a BACKLOG entry + a reply, nothing more.
2. Design before build: an HTML phone-frame mock-up in `docs/designs/globalclock-<latest version>.D<n>-design.html`
   with numbered questions, each carrying a recommendation. Designs are HTML only.
3. Surface conflicts with earlier decisions before changing anything.
4. Three companions on every item, written into BACKLOG at queue time: exception handling,
   one `Logger.e` line per guard, unit tests plus a device checklist for what only a phone can prove.
5. Say what was not verified. Anything needing a real phone is device-checklist only.
6. Verify the delivered artifact (`aapt dump badging` on the APK handed over), not the build folder.
7. Replies: terse, tables over prose, numbered open items.

## Pull requests

- Branch `cld-<scope>-<short-description>`; PR opened as Draft, marked ready only when CI is green.
- Title `Claude : <Full type>: <what it does> (<design + option>, <queue id>) — <version>`.
- Merging is Krishna's decision. Never merge, tag or publish by hand; the workflow publishes.
- Never commit a keystore, password, API key or `local.properties`.

## Project standards that apply here

- Settings: named accordion groups, all collapsed on open, one open at a time. About Me is last,
  always expanded, ultra-compact-B layout, version and release date read from the build.
- Every sheet, dialog and picker keeps 25% of the screen height clear at the bottom
  (`max(25% of height, nav bar + 24 dp)`, 24 dp while the keyboard is open).
- Daily GitHub update check, beta channel optional.

## Layout

`android/app` (Gradle `:app`) · `tools/` (CI scripts and their tests) · `docs/designs`,
`docs/instructions` (the three adopted rule files), `docs/android-signing.md` · `windows`, `macOS`
(reserved, skipped) · `common` (notes). Queue and decisions: `BACKLOG.md`.
