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

## Prerequisite P1 — signing (only Krishna can do this) — DONE 3-Dec-2026 (v1.0.0 published)

Blocks: the first installable APK (the merge of GC2). Does not block PR checks.

1. On the Windows PC that holds the Kalam key, open PowerShell in the Kalam repository folder.
2. Run `tools\configure_android_signing.ps1 -Repository krishnabhunia/global-android-clock-temperature -GitHubLogin krishnabhunia`.
3. In GitHub → Settings → Environments → `android-signing`, add yourself as required reviewer.

Details and the by-hand alternative: `docs/android-signing.md`. Keep this block until Krishna confirms it done.

## Queue

| SrNo. | Id | Item | Status |
| --- | --- | --- | --- |
| 1 | GC1 | Repository scaffold, CI, release tools, docs | Merged (#2) |
| 2 | GC2 | Global Clock 1.0.0 — the clock moved from Kalam (design 0.0.D1) | Released v1.0.0 (#4) |
| 3 | GC3 | Kalam: remove the Clocks tab; keep Back up clocks only (in `kalam-android-apk`, design kalam-1.24.2.D1) | Released Kalam v1.25.0 |
| 4 | GC4 | Collapsed cards show time and temperature only; switch to show sun times again (design 1.0.0.D1) | Released v1.1.0 (#7) |
| 5 | GC5 | Rename the app to "Clock & Temp" everywhere users see it (design 1.1.0.D1) | In PR |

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

Krishna confirmed the move worked (3-Dec-2026) and approved design `kalam-1.24.2.D1` with the
recommended answers: Kalam keeps clocks already stored and keeps "Back up clocks"; "Restore clocks" goes.

### GC4 — collapsed cards show time and temperature only (design 1.0.0.D1, approved 3-Dec-2026)

| SrNo. | Decision | Answer |
| --- | --- | --- |
| 1 | Sun times on collapsed cards | Hidden by default, not removed: Settings → Display → "Sunrise & sunset on collapsed cards", Off |
| 2 | Layout when hidden | Temperature and time together on the right edge |
| 3 | Repository renamed to `global-android-clock-temperature` | Update check and docs use the new name |
| 4 | Expanded card | Unchanged |

| SrNo. | Companion | Done |
| --- | --- | --- |
| 1 | Exception handling | New setting decodes on its own; a damaged value falls back to Off without touching other settings; save failures show a message and are logged |
| 2 | Logging | Existing `Settings` save guard logs failures of the new switch |
| 3 | Tests | Default Off; settings saved by 1.0.0 (without the field) decode as Off; round trip; damaged value; update check accepts only the new repo name. Negative control: default On makes the default test fail |

⚑ **1.0.0 cannot update itself to this release.** 1.0.0 only accepts downloads under the old
repository name, and GitHub now serves them under the new one. Install this release once by hand
over 1.0.0 (same signing key, so clocks and settings are kept); later releases update normally.

### GC2 — what was built and how it was checked (3-Dec-2026)

| SrNo. | Check | Result |
| --- | --- | --- |
| 1 | App unit tests (`./gradlew :app:testDebugUnitTest`) | 110 pass, 0 fail |
| 2 | New tests | Settings codec (round trip, damaged field, bad font ladder), Kalam backup file read and re-save, damaged Kalam file rejected, moon duration, 25% sheet clearance, accordion, About Me mail, duration format |
| 3 | Negative control | With Kalam-format reading removed, the Kalam-backup test fails as expected |
| 4 | CI tool tests | 27 pass |
| 5 | Release APK (`assembleRelease`, `lintVitalRelease`) | Builds; `aapt2` shows `com.krishna.globalclock` 1.0.0, minSdk 26, targetSdk 34, not debuggable |
| 6 | Real phone | Not run — see DEVICE-CHECKLIST D-1.0.0 |

Notes for Krishna:

- ⚑ Restore, backup, rename and remove messages are bottom sheets too (Kalam used centred dialogs).
- ⚑ Display settings save as soon as you tap +/−; there is no Save button (Kalam had Save/Discard).
- A restore file with more than 100 clocks is restored in full; Add clock stays disabled until some are removed.

### GC5 — rename to "Clock & Temp" (design 1.1.0.D1, approved 4-Dec-2026)

| SrNo. | Decision | Answer |
| --- | --- | --- |
| 1 | Name | "Clock & Temp" everywhere users see it: icon label, top bar, About Me, feedback mail, update and backup messages |
| 2 | Kept | Package `com.krishna.globalclock`, signing key, repository, files `GlobalClock_<version>.zip` / `.apk` (1.1.0 looks for that exact file name) |

| SrNo. | Companion | Done |
| --- | --- | --- |
| 1 | Exception handling | No new code paths; messages now read the name from `AppVersion.APP_NAME` |
| 2 | Logging | Unchanged |
| 3 | Tests | `AppNameTest`: name, manifest label equals the in-app name, label fits under an icon (≤ 12 characters), no screen overrides the label, update file name unchanged, mail subject. Negative control: old manifest label → test fails |
