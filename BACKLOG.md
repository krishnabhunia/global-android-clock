# Global Clock — BACKLOG

Package `com.krishna.globalclock` · Kotlin/Compose · minSdk 26 · targetSdk 34.
Build only on Krishna's explicit trigger ("build", "release"). Everything else is queued here.

## Decisions ledger

Accepted on 2-Dec-2026 (plan and design 0.0.D1; "build" given with no corrections).

| SrNo. | Decision |
| --- | --- |
| 1 | App name "Global Clock", package `com.krishna.globalclock`, first version 1.0.0, artifact `GlobalClock_<version>.zip` |
| 2 | Accent colour violet `#5B21B6` |
| 3 | "Moved" includes removing the clock from Kalam, as a separate later Kalam PR, only after Krishna confirms his clocks are restored in Global Clock |
| 4 | Signing: reuse Kalam's permanent key |
| 5 | Keep this repository's SHA-256 object format; CI on GC1 is the proof. Fallback: recreate the repository in the default format |
| 6 | Android version codes come from the CI allocator copied from Kalam (the project formula has no room for beta builds) |
| 7 | Sun & Moon convention is its own setting, default Geometric |
| 8 | The "Saved" places list in Add clock is dropped; saved places stay in Kalam |
| 9 | Kalam's git history is not carried over; the README records the source commit |

## Prerequisite P1 — signing (only Krishna can do this) — OPEN

Blocks: the first installable APK (the merge of GC2). Does not block PR checks.

1. On the Windows PC that holds the Kalam key, open PowerShell in the Kalam repository folder.
2. Run `tools\configure_android_signing.ps1 -Repository krishnabhunia/global-android-clock -GitHubLogin krishnabhunia`.
3. In GitHub → Settings → Environments → `android-signing`, add yourself as required reviewer.

Details and the by-hand alternative: `docs/android-signing.md`. Keep this block until Krishna confirms it done.

## Queue

| SrNo. | Id | Item | Status |
| --- | --- | --- | --- |
| 1 | GC1 | Repository scaffold, CI, release tools, docs | In PR |
| 2 | GC2 | Global Clock 1.0.0 — the clock moved from Kalam (design 0.0.D1) | Approved, next |
| 3 | GC3 | Kalam: remove the Clocks tab and Clock backup section (in `kalam-android-apk`) | Waiting on Krishna's confirmation after GC2 |

### GC2 — Global Clock 1.0.0

Scope (design `docs/designs/globalclock-0.0.D1-design.html`):

| SrNo. | Part | Source |
| --- | --- | --- |
| 1 | Clocks list: cards, compact rows, sort, grouping, group stages, weather, AQI, Sun/Moon table, 100-clock limit | Kalam `ui/Clocks.kt`, `ui/Geo.kt` — unchanged behaviour |
| 2 | Add / Rename / Remove as bottom sheets with 25% bottom clearance ⚑ | New (Kalam uses centred dialogs) |
| 3 | Place search (Nominatim, device geocoder fallback) and one-time timezone lookup | Extracted from Kalam `ui/Tabs.kt`, `ui/Clocks.kt` |
| 4 | Clock backup and restore; restore also reads a Kalam clock backup file | Kalam `data/ClockBackup.kt`, `ui/ClockBackupUi.kt` |
| 5 | First-run prompt to restore from a backup file | New |
| 6 | Settings: Display, Sun & Moon ⚑, Clock backup, App updates, Logs — accordion, one open at a time | New page; contents from Kalam |
| 7 | About Me, ultra-compact-B, last and always expanded | Project standard |
| 8 | GitHub update check at start and daily, beta optional | Kalam `update/*`, pointed at this repository |
| 9 | "Saved" places list in Add clock removed ⚑ | Decision 8 |

Three companions:

| SrNo. | Companion | Plan |
| --- | --- | --- |
| 1 | Exception handling | Every network call, store write, picker result and time-zone parse guarded; a failed weather or AQI call never blocks the clock; a bad backup file changes nothing |
| 2 | Logging | One `Logger.e` line per guard and per swallowed failure, shown in Settings → Logs |
| 3 | Tests | JUnit for ordering, grouping, group-stage codec, place and weather parsing, backup codec and validation (including a real Kalam-format file), sun and moon vectors, settings codec, update policy. Device checklist for install, restore, update prompt, sheets and keyboard |

### GC3 — remove the clock from Kalam

Not started. Needs Krishna's confirmation that Global Clock is installed and his clocks restored.
Kalam users keep their clocks by using Kalam's Back up clocks before updating.
