# Clock & Temp

The app shown on the phone as **Clock & Temp** (formerly Global Clock). Package `com.krishna.globalclock`
and download files `GlobalClock_<version>.zip` keep their original names so updates keep working.

World clocks for Android: the time in any place, with today's weather, air quality and
Sun & Moon rise/set for each one. Sort by name, time, country, temperature, air quality or
humidity; group by continent, country and state.

Clock & Temp is the Clocks tab of [Kalam](https://github.com/krishnabhunia/kalam-android-apk),
moved into its own app. The clock code was copied from Kalam at commit
`66e0f31c205963a8d381c5ebd7679f006d3b6024` (v1.24.2).

Kotlin · Jetpack Compose · minSdk 26 · targetSdk 34 · package `com.krishna.globalclock`.

## Status

| SrNo. | Item | State |
| --- | --- | --- |
| 1 | Repository layout, CI, release tools, docs | Done (GC1) |
| 2 | The app, version 1.0.0 | In PR (GC2) — see [BACKLOG](BACKLOG.md) |
| 3 | Permanent signing key for installable builds | **Waiting on Krishna** — see [signing setup](docs/android-signing.md) |

## Repository layout

| SrNo. | Folder | Contents |
| --- | --- | --- |
| 1 | `android/app` | Android source, mapped to the Gradle `:app` module |
| 2 | `windows`, `macOS` | Reserved; no source, skipped by the workflow |
| 3 | `common` | Shared-code notes; shared scripts are in `tools` |
| 4 | `tools` | Version allocation, APK checks, signing and release publishing, with their tests |
| 5 | `docs` | Designs (`docs/designs`), the adopted rule files (`docs/instructions`), signing setup |

## Builds and releases

One workflow, **Software** (`.github/workflows/software.yml`), does everything.

| SrNo. | Trigger | Result |
| --- | --- | --- |
| 1 | Pull request to `main` | Tests, then an unsigned beta validation APK (cannot be installed) |
| 2 | Merge to `main` | Signed stable APK, tag `vX.Y.Z` and a GitHub Release |
| 3 | Manual run on a branch | Signed beta; published as a prerelease only if `publish_beta` is ticked |

The run's Artifacts box holds exactly one file, `GlobalClock_<version>.zip`; unzipping gives
`Android/GlobalClock_<version>.apk`.

Versions are `x.y.z` and are allocated by the workflow, never by hand. Everything before the
first release is `1.0.0`. After that the unreleased commits decide: a `feat` commit (or a PR
titled `Claude : Feature: …`) bumps `y`, a breaking change bumps `x`, anything else bumps `z`.

## Build and test locally

```
echo "sdk.dir=/path/to/android-sdk" > local.properties   # platforms;android-34, build-tools;34.0.0
python version_gate.py                                    # AppVersion.NAME must equal Gradle versionName
python -m unittest discover -s tools -p 'test_*.py'       # CI and release tools
./gradlew :app:testDebugUnitTest                          # app unit tests
./gradlew :app:assembleRelease                            # unsigned release APK
```

## Moving clocks from Kalam

In Kalam open **Settings → Clock backup → Back up clocks** and save the file in Downloads.
In Clock & Temp tap **Restore clocks from a backup file** on the first screen (or
**Settings → Clock backup → Restore clocks**) and choose that file. Names, aliases, order,
sort and grouping come across; weather refreshes on its own.

## Privacy

No analytics and no accounts. Weather comes from Open-Meteo and place search from
OpenStreetMap Nominatim; only the searched text or the clock's coordinates are sent.
