# Vocabuilder

[![CI](https://github.com/abhi-k9/Vocabuilder/actions/workflows/ci.yml/badge.svg)](https://github.com/abhi-k9/Vocabuilder/actions/workflows/ci.yml)

Learn 1,250 GRE words in 25 decks with offline flashcards and quizzes. Vocabuilder is free,
has no ads or accounts and runs on Android 8.0 (API 26) or newer.

[Download the latest APK](https://github.com/abhi-k9/Vocabuilder/releases/latest).
The release includes a SHA-256 checksum. To verify a download, save the APK and
`SHA256SUMS.txt` in the same folder and run `sha256sum -c SHA256SUMS.txt` there.

## Studying

- **Today** offers up to 100 due reviews, oldest due first, and up to 10 new words per day
  by default. First answers in any mode count toward that day's new-word allowance.
  Settings lets you change the allowance from 0 to 50 and turn shuffling off.
- **Decks** groups words by difficulty. Study a deck, practice when caught up or reset a single
  deck from its menu. Resetting erases its review history, stars and known marks.
- **Cards** flip when tapped. Once flipped, swipe right for *Knew it* or left for *Didn't know*,
  or use the buttons. A missed card comes back after up to four other cards. In a quiz, choose
  the matching word or meaning and press *Continue*. You can undo answers through the session
  summary, including the final answer.
- **Words** searches headwords and primary meanings, ignoring case and accents. Filter by
  progress or star. Tap a word for examples, related words and its review date. *I know this*
  excludes a word from daily and deck study. You can bring it back from its word page.
  Starred practice still includes it.
- **History** shows streaks, answers over the last four weeks, the 20 most recently answered
  words and frequently missed words. *Trouble words* on Today offers up to 30 unmastered
  words missed at least twice.
- **Settings** controls which side appears first, automatic pronunciation, theme, dynamic color
  on Android 12 or later, and an optional daily reminder. The reminder uses an inexact alarm
  and only posts when the daily review has cards. Android 13 or later requires notification
  permission. *Reset all progress* erases all study records.

### Review intervals

A correct first answer sets the next review for seven days later. A miss resets the word to
today. After a miss, successive correct answers when due schedule reviews after 1, 3, 7, 16,
35 and then 90 days. An early correct answer keeps the due date. A word counts as mastered
from the 16-day stage or when explicitly marked known.

## Privacy and diagnostics

The app requests no Internet permission. Android can back up and transfer the progress database
and settings. The device's text-to-speech service handles spoken words. Install an English
voice for offline pronunciation. Links in Settings open in an external browser.

Diagnostics are off by default in releases and on by default in debug builds. To investigate
an issue, enable **Record diagnostics**, reproduce the problem, then use **Export log**.
Recording includes screens, words studied, answers, settings changes and crash frames. New
crash entries omit exception messages. The two rotating files together hold up to 512 KiB
in no-backup storage. An export also includes app and Android versions, display information,
speech availability, process exit reasons and progress counts.

**Review and redact exports before sharing.** Disable recording and use **Clear log** when
finished. For obfuscated release crashes, use the matching release mapping with the Android SDK's
`retrace mapping.txt stacktrace.txt`. Only submit redacted frames to the optional
[Retrace workflow](.github/workflows/retrace.yml). Workflow inputs and logs can be public.

## Build and test

Use JDK 21 to match CI. In Android Studio's SDK Manager, install Android SDK Platform **37.2**
and Build Tools **36.0.0**. Open the repository root and sync, or set `ANDROID_HOME` to the
SDK directory and use the Gradle wrapper. On Windows, use `gradlew.bat`.

```bash
./gradlew :app:assembleDebug
./gradlew :app:installDebug  # with an emulator or device connected
```

The debug app has its own application ID and progress database. For a first-run check, open
**Words**, search for *abate*, open the word and star it. Return to the list and select
**Starred**. The [app test](app/src/test/kotlin/io/github/abhik9/vocabuilder/AppFlowTest.kt)
also exercises a daily review and undo with the real application graph.

[CI](.github/workflows/ci.yml) runs tests and lint in parallel with formatting, convention
plugin checks and the optimized release build. Each job uses a separate checkout and checks
the Room schema. To reproduce both jobs locally, run these commands in order from the repository root.

```bash
python3 -m py_compile scripts/build-dictionary.py .github/scripts/device-test.py
./gradlew --continue -PwarningsAsErrors=true \
  :core:common:test :core:model:test :core:domain:test testDebugUnitTest \
  :app:lintDebug :core:testing:lint
git status --porcelain core/database/schemas
./gradlew --continue -PwarningsAsErrors=true \
  spotlessCheck :build-logic:convention:validatePlugins assembleRelease
git status --porcelain core/database/schemas
```

Both `git status` commands should print nothing unless you intentionally changed the database schema.
Preserve released schemas, increment the Room version and supply a migration for schema changes.
Run `./gradlew spotlessApply` to format module Kotlin and Gradle files.

CI runs for build changes on pull requests and pushes to `main`. Use **Run workflow** for a
branch without a pull request. The separate [Device test](.github/workflows/device-test.yml)
is manual and exercises an APK on a fresh Android emulator. Use a disposable test device
because the script records screen contents and modifies study progress.

### Where to change the app

| Area | Implementation | Focused check |
| --- | --- | --- |
| Scheduling, sessions, history and daily limits | [Domain rules](core/domain/src/main/kotlin/io/github/abhik9/vocabuilder/core/domain) | `./gradlew :core:domain:test` |
| Pack format, validation and dictionary | [Content guide](docs/CONTENT.md) | `./gradlew :core:content:testDebugUnitTest` |
| Pack import and persistence | [Repositories](core/data) and [Room](core/database) | `./gradlew :core:data:testDebugUnitTest :core:database:testDebugUnitTest` |
| Search, word details and filters | [Words](feature/words) | `./gradlew :feature:words:testDebugUnitTest` |
| Flashcards, gestures and quizzes | [Study](feature/study) | `./gradlew :feature:study:testDebugUnitTest` |
| Startup, navigation and dependency injection | [App](app) and [navigation](core/navigation) | `./gradlew :app:testDebugUnitTest :core:navigation:testDebugUnitTest` |

Features depend on domain interfaces. Hilt binds the implementations for Room, DataStore,
speech, diagnostics and alarms. [Shared components](core/ui) use the [design system](core/designsystem).
[Testing helpers](core/testing) provide fixed clocks and in-memory repositories.
Shared build settings live in [convention plugins](build-logic/convention/src/main/kotlin)
and the [version catalog](gradle/libs.versions.toml).

## Words

The [bundled packs](core/content/src/main/assets/content) contain original definitions,
examples and notes. Related-word definitions come from [Open English WordNet](https://en-word.net/)
2025 by the Open English WordNet team under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
with additional entries written for Vocabuilder. The [license](core/content/src/main/assets/content/dictionary/LICENSE.txt)
includes the Princeton WordNet attribution.

## Release

The [Release workflow](.github/workflows/release.yml) publishes the signed APK, R8 mapping
and checksum. Push a new version tag such as `v1.6.0` on the tested commit or run the workflow
with the version. Each version component must be 0–99. Use an increasing version code
(`major × 10000 + minor × 100 + patch`).

Configure repository secrets `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD` and
`RELEASE_KEY_ALIAS`. Set `RELEASE_KEY_PASSWORD` only if it differs from the store password.
The workflow requires the release key and checks the signed APK before publication.

Local release builds and CI use the debug key by default. For local signing, use an ignored
root `keystore.properties` containing `storeFile`, `storePassword`, `keyAlias` and optionally
`keyPassword`. Keep the keystore and credentials out of Git. A debug-signed release APK
cannot update an installation signed with the published release key.
