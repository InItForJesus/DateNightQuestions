# Date Night Questions

An Android app that shows a random conversation question for couples, with its category and source.

The app is being rebuilt in Kotlin and Jetpack Compose. Phase 2 is in place: questions live in a
Room database seeded from the 94 built-in starter questions on first launch, and a question can be
marked answered. Later phases add skip, no-repeat rules, question management, category filters,
favorites and history.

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
| `app/src/main/java/.../data` | Question pack parsing, the question picker, the repository |
| `app/src/main/java/.../data/db` | Room database, tables and queries |
| `app/src/main/java/.../ui` | Compose screens (home, question), view models, navigation and theme |
| `app/schemas` | Exported Room database schemas, one file per database version |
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
