# Date Night Questions

An Android app that shows a random conversation question for couples, with its category and source.

The app is being rebuilt in Kotlin and Jetpack Compose. Phase 5 is in place:

- Questions live in a Room database seeded from the 94 built-in starter questions on first launch.
- Draw a question, then mark it Answered or Skip it. Answered questions stay away until every
  question has been used (or for 30 days, 90 days or a year, set in Settings), and often-skipped
  questions come up less often.
- Add, edit and delete your own questions under Manage questions.
- Settings for repeats, skip weighting, light or dark theme and wallpaper colors; an About screen.
- Choose which categories to draw from on the home screen, or draw from favorites only.
- Heart a question to favorite it, share it as text, and swipe the card right (answered) or
  left (skip).
- History lists answered questions with their dates and can be cleared.

- Import and export question packs (JSON, same format as below) from Manage questions.
- An optional weekly date-night reminder, set in Settings.
- Questions, history and settings are included in Android backup and device-to-device transfer.

The last phase covers release: store listing, screenshots and Play submission.

## Requirements

- Android Studio (latest stable)
- JDK 17 or newer
- Android SDK platform 37.2 (the build compiles against it; it targets Android 16, API 36)

## Build and run

Open the project folder in Android Studio and press Run, or use the command line:

```sh
./gradlew assembleDebug        # builds app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # runs unit tests
./gradlew lintDebug            # runs Android lint
```

GitHub Actions runs all three on every pull request and uploads the debug APK as a build artifact.

## Project layout

| Path | What it holds |
| --- | --- |
| `app/src/main/assets/initialdata.json` | Starter question pack: sources, categories and questions |
| `app/src/main/java/.../data` | Question pack parsing, the question picker, question and settings repositories |
| `app/src/main/java/.../data/db` | Room database, tables and queries |
| `app/src/main/java/.../ui` | Compose screens (home, question, history, manage, settings, about), view models, navigation and theme |
| `app/schemas` | Exported Room database schemas, one file per database version |
| `app/src/main/java/.../reminder` | Weekly reminder: scheduling with WorkManager and the notification |
| `gradle/libs.versions.toml` | All dependency and plugin versions |

## Question pack format

```json
{
  "allowedSources": [{ "sourceID": "id", "sourceName": "Name", "sourceURL": "https://..." }],
  "allowedCategories": ["General", "Faith", "Childhood", "Intimate"],
  "data": [
    { "sourceID": "id", "categories": [
      { "category": "General", "questions": ["What do I do that makes you smile?"] }
    ] }
  ]
}
```

Starter questions are used with permission from [The Romantic Vineyard](https://theromanticvineyard.com/).
