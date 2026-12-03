# Changelog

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
