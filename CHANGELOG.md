# Changelog

## Next — renamed to Clock & Temp (GC5, design 1.1.0.D1)

- The app is now called **Clock & Temp**: icon label, top bar, About Me, feedback mail and messages.
- Package, signing key and download file names are unchanged, so 1.1.0 updates to this release by itself.

## Next — collapsed cards (GC4, design 1.0.0.D1)

- Collapsed cards show the name, temperature and time only; temperature and time line up on the right.
- Sunrise–sunset and daylight hours are hidden on collapsed cards, not removed: expanded cards are
  unchanged, and Settings → Display → "Sunrise & sunset on collapsed cards" brings them back.
- The update check uses the renamed repository `global-android-clock-temperature`.
  ⚑ 1.0.0 cannot find this release by itself; install it once by hand.

## 1.0.0 — Global Clock (GC2, unreleased until merged)

- The Clocks tab from Kalam as its own app: cards, compact rows, sort (Added, Name, Time, Country,
  Temperature, Air quality, Humidity), six grouping modes, four-stage group headers, weather and AQI,
  Sun/Moon table, pull to refresh, 100-clock limit — behaviour unchanged.
- ⚑ Add, Rename and Remove are bottom sheets with the 25% bottom clearance; the Saved places list is gone.
- First run offers to restore clocks from a backup file; restore reads Global Clock and Kalam backups.
- Settings: Display, Sun & Moon (its own setting, default Geometric), Clock backup, App updates, Logs —
  one open at a time — and About Me (ultra-compact-B).
- GitHub update check at start and daily, beta optional, pointed at this repository.
- Every network call, store write and file pick is guarded and logged; failures never crash the screen.

## Unreleased — repository scaffold (GC1)

- Folder layout required by the project rules: `docs`, `windows`, `macOS`, `android`, `common`.
- The single Software workflow and its release tools, copied from Kalam and adapted:
  - names and package changed to Global Clock / `com.krishna.globalclock`;
  - commit ids of 64 characters accepted (this repository uses SHA-256 object ids);
  - everything before the first release is version 1.0.0;
  - a repository with no Android source is skipped instead of failing;
  - PR titles in the `Claude : Feature: …` form are recognised when choosing the version bump;
  - the tool tests run on every PR, before the Android toolchain is installed.
- `.gitignore` replaced: the Java template ignored `*.jar`, which would have dropped the Gradle wrapper.
- Design `docs/designs/globalclock-0.0.D1-design.html`, backlog, device checklist and signing setup notes.
