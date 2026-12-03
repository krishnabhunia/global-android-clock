# Android signing setup

Installable APKs are signed in the `signed-release` job with a permanent key held in the
protected `android-signing` GitHub environment. Pull-request builds never see the key and
produce unsigned validation APKs that Android will not install.

If the key is missing the job stops with "Permanent Android signing is not configured".
It never falls back to a throw-away debug key, because an APK signed with a different key
cannot update an installed app.

## One-time step — only Krishna can do this

Decision (2-Dec-2026): reuse Kalam's permanent key. The package names differ, so the two apps
do not clash, and there is one key to keep safe.

| SrNo. | Step |
| --- | --- |
| 1 | On the Windows PC that holds the Kalam key (`%LOCALAPPDATA%/KalamSigning`), open PowerShell in the **Kalam** repository folder |
| 2 | Run `tools\configure_android_signing.ps1 -Repository krishnabhunia/global-android-clock-temperature -GitHubLogin krishnabhunia` |
| 3 | It creates the `android-signing` environment in this repository, uploads the four secrets and sets the `ANDROID_SIGNING_CERT_SHA256` variable. It prints no passwords |
| 4 | In GitHub → Settings → Environments → `android-signing`, add yourself under **Required reviewers** |

This procedure is taken from Kalam's `docs/android-updates.md`. It has not been run against
this repository yet. If step 2 refuses because the script expects the Kalam repository, set the
values by hand:

| SrNo. | Name | Kind | Value |
| --- | --- | --- | --- |
| 1 | `ANDROID_KEYSTORE_BASE64` | Environment secret | Base64 of the keystore file |
| 2 | `ANDROID_KEYSTORE_PASSWORD` | Environment secret | Keystore password |
| 3 | `ANDROID_KEY_ALIAS` | Environment secret | Key alias |
| 4 | `ANDROID_KEY_PASSWORD` | Environment secret | Key password |
| 5 | `ANDROID_SIGNING_CERT_SHA256` | Repository variable | Certificate SHA-256 fingerprint, 64 hex characters |

Never paste the keystore or a password into a PR, an issue, a chat or a file in this repository.

## Who can use the key

The environment set up by that script admits `main` and `codex/*` branches. A manual run uses
the selected branch's own workflow file and tools, so approve a run only after reading that
branch's `.github/` and `tools/` changes. Branches outside those rules, including `cld-*`,
get unsigned validation builds only.
