# Vocabuilder

[![CI](https://github.com/abhi-k9/Vocabuilder/actions/workflows/ci.yml/badge.svg)](https://github.com/abhi-k9/Vocabuilder/actions/workflows/ci.yml)

Vocabuilder helps you learn the vocabulary of the GRE with flashcards: 1,250 words in 25 decks,
each coming back just as you're about to forget it. It's free, with no ads and no account, and it
works offline: the app has no Internet access.

Download the APK from the [latest release](https://github.com/abhi-k9/Vocabuilder/releases/latest).
It runs on Android 8.0 and newer.

## Usage

- **Today** has your daily review: the words due today, plus a few new ones (10 a day by default).
  It also shows your streak (the days in a row you've studied) and offers the deck to continue
  with, your starred words, your trouble words and your overall progress.
- **Decks** lists the 25 decks, from common to advanced words, with how much of each you've
  learned. Open one to study it, see its words or reset it.
- **Cards** come in random order. Tap a card to turn it over, then answer *Knew it* or *Didn't
  know*, or swipe it right or left: a long drag or a quick flick. A card not yet turned over can't be
  swiped. A missed card comes back a few cards later. **Undo last answer** brings a card back,
  including the final card while the session summary is open.
- **Quiz**: the daily review and each deck can be studied as a quiz instead, picking the word's
  meaning among four. A right pick counts as *Knew it*, a wrong one as *Didn't know*.
- **Trouble words** are the words you've missed at least twice and not yet mastered. Today offers
  them to study together, the most missed first (up to 30).
- **History** (from *Your progress*): your current and longest streaks, the answers of each of the
  last four weeks' days, known and missed, and the words you miss most.
  **Recent words** shows the last 20 words you answered, newest first, with the time you last
  studied each one. Tap a word to open its meaning.
- **Synonyms and antonyms** on a card's back can be tapped to see their meanings and hear them:
  their own when they're words of the app, or else the dictionary's.
- **I know this** skips a word in daily and deck reviews. Its page can bring it back into rotation.
  A **star** includes the word in starred practice, even if you have marked it as known.
- **Words**: search by word or by its main meaning (ignoring case and accents), filter by
  progress or star, and open a word's page: its meanings with examples, synonyms and antonyms (to
  open, or to look up in the dictionary), a note on a look-alike word or a second meaning for some,
  and its review date. Overdue words show their original due date. On an empty search, **Show all words** clears both the search and the filter.
- **Pronunciation**: the speaker button says a word aloud with your device's text-to-speech (when
  it has an English voice), or turn on *Pronounce automatically* to hear each word when its card
  is turned over.
- **Daily reminder** (off by default): a notification at the time you pick, on days there are words
  to review. It's set as an inexact alarm, so it can come a few minutes late while the phone
  sleeps. On Android 13 and newer, turning it on asks for permission to send notifications.
- **Settings**: the number of new words a day (0 to 50), whether cards show the word or its meaning
  first, pronouncing automatically, shuffling, the daily reminder, the theme,
  dynamic color (Android 12 and newer) and resetting all progress.

Progress is included in Android's backup and device-to-device transfer.

## How words come back

Each time you know a word, it moves up a stage and comes back later: after 1, 3, 7, 16, 35, then
90 days.

- A word you know the first time you see it starts at 7 days.
- A word you miss starts over: it comes back a few cards later until you know it, then the next
  day.
- From 16 days on, a word counts as **mastered**, as do words marked as known. Before that, it's
  **learning** (just missed) or **reviewing**.
- A deck you're caught up with can be practiced anyway. Practicing doesn't move words ahead of
  their schedule, but a word you miss still starts over.

## Words

The definitions, example sentences and notes are written for Vocabuilder. The word lists are JSON
files in [`core/content/src/main/assets/content`](core/content/src/main/assets/content); the
[content guide](docs/CONTENT.md) describes their format and the style rules a test checks them
against.

The meanings of the synonyms and antonyms that aren't words of the app come from [Open English
WordNet](https://en-word.net/) 2025, by the Open English WordNet team, under [CC BY
4.0](https://creativecommons.org/licenses/by/4.0/), and derived from Princeton WordNet (see the
[license](core/content/src/main/assets/content/dictionary/LICENSE.txt)); a few that WordNet doesn't
have are written for Vocabuilder.

## Diagnostics

To investigate an issue, turn on **Record diagnostics** in Settings, reproduce the issue, then
**Export log** to a file and attach it to the report. Debug builds record by default.

The log records what the app does: process starts and crashes, the screens opened, study sessions
and answers (by word), settings changes, the daily reminder, copying the word lists into the
database and the text-to-speech engine. The export starts with the app's version, the device, recent process exits
and how many words are at each stage. It's capped at about 512 KB, isn't included in backups, and
never leaves the device unless you export it.

Release builds are obfuscated by R8, so a crash in the log names classes like `x21`. To read it, run
the [Retrace workflow](.github/workflows/retrace.yml) from the Actions tab with the version shown
at the top of the log, and paste the stack trace. The [Device test
workflow](.github/workflows/device-test.yml) goes through the app on an emulator, and retraces a
crash the same way.

## Development

### First run

1. Clone this repository and open its root folder in Android Studio. Select JDK 21 as the Gradle
   JDK to match CI. In SDK Manager install Android SDK Platform 37, then sync the project.
   The Gradle wrapper supplies the project's Gradle version.
2. Select the `app` run configuration and an emulator or device running Android 8.0 (API 26)
   or newer. Click **Run**. From a terminal at the repository root, `./gradlew :app:assembleDebug`
   builds the APK and `./gradlew :app:installDebug` installs it on a connected device.
   On Windows use `gradlew.bat`. The debug app has its own application ID and progress database.
3. Launch the app and open **Words**. Search for **abate**, open it, and star it. Return to
   **Words**, clear the query, and select **Starred**. Seeing the word there exercises the
   bundled import, a saved progress change, and the list observing that change.

### Where to make a change

| If you're working on | Start here | A test to read |
| --- | --- | --- |
| Card intervals or today's review queue | [Study rules](core/domain/src/main/kotlin/io/github/abhik9/vocabuilder/core/domain/study/BuildStudyPlanUseCase.kt) and [scheduler](core/domain/src/main/kotlin/io/github/abhik9/vocabuilder/core/domain/study/Scheduler.kt) in `core:domain` | [SchedulerTest](core/domain/src/test/kotlin/io/github/abhik9/vocabuilder/core/domain/study/SchedulerTest.kt) |
| Search ranking or filtering | [WordSearchIndex](feature/words/src/main/kotlin/io/github/abhik9/vocabuilder/feature/words/WordSearch.kt) in `feature:words` | [WordSearchTest](feature/words/src/test/kotlin/io/github/abhik9/vocabuilder/feature/words/WordSearchTest.kt) |
| Vocabulary or related-word definitions | [Content guide](docs/CONTENT.md) and [asset loader](core/content/src/main/kotlin/io/github/abhik9/vocabuilder/core/content/ContentLoader.kt) | [BundledContentTest](core/content/src/test/kotlin/io/github/abhik9/vocabuilder/core/content/BundledContentTest.kt) |
| Saving an answer or undoing it | [AnswerCardUseCase](core/domain/src/main/kotlin/io/github/abhik9/vocabuilder/core/domain/study/AnswerCardUseCase.kt) and [ProgressDao](core/database/src/main/kotlin/io/github/abhik9/vocabuilder/core/database/dao/ProgressDao.kt) | [ProgressDaoTest](core/database/src/test/kotlin/io/github/abhik9/vocabuilder/core/database/ProgressDaoTest.kt) |
| How the UI handles a card flip, answer or undo | [StudyScreen](feature/study/src/main/kotlin/io/github/abhik9/vocabuilder/feature/study/StudyScreen.kt) and [StudyViewModel](feature/study/src/main/kotlin/io/github/abhik9/vocabuilder/feature/study/StudyViewModel.kt) | [StudyViewModelTest](feature/study/src/test/kotlin/io/github/abhik9/vocabuilder/feature/study/StudyViewModelTest.kt) |

Feature screens live in `feature/*`. Each feature's `navigation` package connects its route
to the app's back stack. For example, follow a tap from the word list through
[WordsEntries](feature/words/src/main/kotlin/io/github/abhik9/vocabuilder/feature/words/navigation/WordsEntries.kt) to the detail route in [WordScreen](feature/words/src/main/kotlin/io/github/abhik9/vocabuilder/feature/words/WordScreen.kt).
Look in [core/ui](core/ui) for components shared by screens and in
[core/designsystem](core/designsystem) for their theme, colors and typography.

Module build files apply convention plugins. For shared SDK levels, Kotlin settings or test
configuration, start in [build-logic](build-logic/convention/src/main/kotlin).
Dependency and plugin versions live in the [version catalog](gradle/libs.versions.toml).

### Run checks

From the repository root, run the task for the layer you changed. These tests run on the JVM.

```bash
./gradlew :core:domain:test                 # study rules, including scheduling and undo
./gradlew :core:content:testDebugUnitTest   # packaged decks and related-word lookups
./gradlew :feature:words:testDebugUnitTest  # word search and screen state
```

For tests that need a particular date or saved progress, use the fixed clock in
[TestData](core/testing/src/main/kotlin/io/github/abhik9/vocabuilder/core/testing/TestData.kt) and the [in-memory repositories](core/testing/src/main/kotlin/io/github/abhik9/vocabuilder/core/testing/repository).
Room DAO tests use an in-memory database under Robolectric.

```bash
./gradlew spotlessCheck  # use spotlessApply to apply formatting
./gradlew :core:common:test :core:model:test :core:domain:test testDebugUnitTest
./gradlew :app:lintDebug assembleRelease
```

[CI](.github/workflows/ci.yml) runs these checks on pull requests and on `main` for changes that
affect the build. It also checks the exported Room schema against the committed version.

### Follow a word through the app

1. **Import.** [AppStartup](app/src/main/kotlin/io/github/abhik9/vocabuilder/AppStartup.kt) starts
   [BundledContentRepository](core/data/src/main/kotlin/io/github/abhik9/vocabuilder/core/data/repository/BundledContentRepository.kt) on process launch.
   `ContentLoader` reads the pack manifest and its decks. A SHA-256 fingerprint identifies their
   contents. Room replaces a changed pack in one transaction, including its new fingerprint.
   The separate progress and review tables use stable word IDs, so an import preserves a
   learner's history. The splash screen waits for the import check and the first settings value.
2. **Browse.** `RoomWordRepository` exposes a flow of word summaries. Each row joins the headword,
   its first sense and the learner's progress. In `feature:words`, `WordsViewModel` builds a
   sorted search index when that flow emits. A keystroke scans the index for prefixes, headword
   substrings and definition matches. Opening a word loads its full list of senses.
3. **Study.** `BuildStudyPlanUseCase` selects eligible word IDs using the current date, mode and
   preferences. `StudySession` holds their order in memory and moves a missed card back into the
   queue. `AnswerCardUseCase` asks `Scheduler` for the next due date and saves the progress and
   review together. Undo removes that review, restores the previous progress and returns the
   card to the front of the queue.
4. **Render.** Each feature's route collects its view model's state and passes events from the
   Compose screen back to the view model. Hilt binds the domain repository interfaces to Room,
   DataStore and the asset loader. JVM tests use the same interfaces with fakes in `core:testing`.

For a content change, start with the [content guide](docs/CONTENT.md). For a scheduling change,
start in [core:domain](core/domain) and its matching tests. The original [product plan](docs/PLAN.md)
records the design decisions.

### Release

Push a tag such as `v1.5.0` on the tested commit, or run the Release workflow with a version.
The workflow sets the app version from the tag or input, signs the APK with the repository's
release keystore, and publishes the APK, SHA-256 checksum and R8 mapping. Local release builds
use the debug key by default. The signing action writes the optional root `keystore.properties`
file used by Gradle. See the [release workflow](.github/workflows/release.yml) and
[signing action](.github/actions/release-signing/action.yml).
