# Date Night Questions

An Android app that shows a random conversation question for couples, with its category and source.

The app is being rebuilt in Kotlin and Jetpack Compose. This is phase 1: a fresh project on current
build tools that shows the 94 built-in starter questions. Later phases add the database, skip and
"answered" tracking, category filters, favorites, history and question management.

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
| `app/src/main/java/.../data` | Question pack parsing, the question picker, loading |
| `app/src/main/java/.../ui` | Compose screens, view model and theme |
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
