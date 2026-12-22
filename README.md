# Date Night Questions

An Android app that shows a random conversation question for couples, with its category and source.

Version 3.0 is a full rebuild in Kotlin and Jetpack Compose:

- Questions live in a Room database seeded from the 144 built-in questions.
- Draw a question, then mark it Answered or Skip it. Answered questions stay away until every
  question has been used (or for 30 days, 90 days or a year, set in Settings), and often-skipped
  questions come up less often.
- Add, edit and delete your own questions under Manage questions.
- Settings for repeats, skip weighting, light or dark theme and wallpaper colors; an About screen.
- Choose which categories to draw from on the home screen, or draw from favorites only.
- Heart a question to favorite it, share it as text, and swipe the card right (answered) or
  left (skip). While dragging, the card tints and shows a check or arrow badge, and the phone
  vibrates when letting go will count. Until the first swipe, the card wiggles once and a hint
  line explains the gesture.
- History lists answered questions with their dates and can be cleared.
- App updates can bring new built-in questions; see "Adding built-in questions" below.
- An optional weekly date-night reminder, set in Settings.
- Questions, history and settings are included in Android backup and device-to-device transfer.

Releasing to Google Play is covered in [docs/RELEASE.md](docs/RELEASE.md), with the store
listing text, graphics and data safety answers in [docs/store](docs/store/LISTING.md) and the
privacy policy in [docs/PRIVACY.md](docs/PRIVACY.md).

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

GitHub Actions runs all three, plus an unsigned release bundle build, on every pull request and
uploads the debug APK as a build artifact. Pushing a `v*` tag builds a signed bundle for Play.

## Project layout

| Path | What it holds |
| --- | --- |
| `app/src/main/assets/initialdata.json` | Starter question pack: sources, categories and questions |
| `app/src/main/java/.../data` | Question pack parsing, the question picker, question and settings repositories |
| `app/src/main/java/.../data/db` | Room database, tables and queries |
| `app/src/main/java/.../ui` | Compose screens (home, question, history, manage, settings, about), view models, navigation and theme |
| `app/schemas` | Exported Room database schemas, one file per database version |
| `app/src/main/java/.../reminder` | Weekly reminder: scheduling with WorkManager and the notification |
| `app/src/main/res/drawable/ic_launcher_*.xml` | Adaptive launcher icon (background, foreground and themed monochrome layer) |
| `docs/store` | Play Store icon, feature graphic and listing text |
| `gradle/libs.versions.toml` | All dependency and plugin versions |

## Adding built-in questions

Add them to `app/src/main/assets/initialdata.json` in the format below and release an update.
The next time each person opens the app, questions they don't have yet are added. Their own
questions, favorites and history stay as they are.

Only add questions to the file. Rewording a question that has already been released adds the new
wording next to the old one, and removing one doesn't remove it from phones that already have it.

### Question pack format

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

94 of the built-in questions are used with permission from
[The Romantic Vineyard](https://theromanticvineyard.com/). The rest were written for this app.
