# Releasing to Google Play

The release workflow builds a signed Android App Bundle (`.aab`) that you upload to Play
Console. Signing uses your **upload key**; Google re-signs the app with its own key for
users (Play App Signing).

## 1. Create an upload key (once)

Run this on your computer (it comes with Android Studio's JDK) and keep the file and passwords
somewhere safe, such as a password manager. If you lose them, Google can reset the upload key,
but it takes a few days.

```sh
keytool -genkeypair -v -keystore upload.jks -alias upload \
  -keyalg RSA -keysize 4096 -validity 10000
```

## 2. Add the GitHub secrets (once)

In the repository, open **Settings > Secrets and variables > Actions** and add:

| Secret | Value |
| --- | --- |
| `DNQ_KEYSTORE_BASE64` | The keystore file as base64: `base64 -w0 upload.jks` (macOS: `base64 -i upload.jks`) |
| `DNQ_KEYSTORE_PASSWORD` | The keystore password |
| `DNQ_KEY_ALIAS` | `upload` (or the alias you chose) |
| `DNQ_KEY_PASSWORD` | The key password (often the same as the keystore password) |

## 3. Build the bundle

Bump `versionCode` (by one) and `versionName` in `app/build.gradle.kts`, merge, then either:

- push a tag: `git tag v3.0.0 && git push origin v3.0.0`, or
- open **Actions > Release > Run workflow**.

When the run finishes, download **release-bundle** from the run page. It holds `app-release.aab`
and `mapping.txt`.

To build locally instead, set the same four values as environment variables (or in
`~/.gradle/gradle.properties`), with `DNQ_KEYSTORE_PATH` pointing at `upload.jks`, and run
`./gradlew bundleRelease`. Without them the bundle is built unsigned.

## 4. Upload to Play Console

1. Create the app (or open the old listing, see below) in [Play Console](https://play.google.com/console).
2. Fill in the store listing, data safety, content rating and target audience from
   [store/LISTING.md](store/LISTING.md).
3. Under **Test and release > Production** (or start with **Internal testing**), create a release,
   accept Play App Signing, and upload `app-release.aab`.
4. Upload `mapping.txt` under the release's App bundle explorer > Downloads, so crash reports
   are readable.
5. New personal developer accounts must run a closed test with at least 12 testers for 14 days
   before production access. Internal testing has no such wait.

### Reusing the old listing

The app ID is still `com.initforjesus.datenightquestions`. If the old listing still exists in
your Play Console, you can publish this version as an update, but only if Play can verify the
signing key:

- If the old app was enrolled in Play App Signing, upload with any upload key you have registered
  for it (or request an upload key reset).
- If it was not, you need the original keystore it was signed with. Without it, publish under a
  new app ID instead (change `applicationId` in `app/build.gradle.kts`).

The new `versionCode` (7) is higher than the last published one (6), which Play requires.
