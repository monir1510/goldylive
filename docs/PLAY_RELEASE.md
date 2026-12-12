# Google Play release checklist

Everything Play asks for when you publish GoldyLive, and the answers for this app. Store text and graphics live in `fastlane/metadata/android/en-US/`. F-Droid reads the same files.

## 1. Upload key (one time)

Create the upload keystore at the repo root. `*.jks` is in `.gitignore`. Back it up somewhere safe, since losing it means asking Play support for a key reset.

```sh
keytool -genkeypair -v -keystore my-upload-key.jks -alias upload \
  -keyalg RSA -keysize 4096 -validity 10000
```

Turn on **Play App Signing** when you create the app (it is the default). Play then holds the app signing key and your keystore is only the upload key.

## 2. Build the bundle

```sh
export ANDROID_HOME=~/Library/Android/sdk
read -s STORE_PASSWORD; export STORE_PASSWORD
read -s KEY_PASSWORD; export KEY_PASSWORD
./gradlew :app:testDebugUnitTest :app:bundleRelease
```

Output: `app/build/outputs/bundle/release/app-release.aab`. For each release, bump `versionCode`/`versionName` in `app/build.gradle.kts` and add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.

## 3. Store listing

| Field | Source |
|---|---|
| App name | `title.txt` (GoldyLive) |
| Short description | `short_description.txt` |
| Full description | `full_description.txt`. Play does not render HTML lists in every place, so check the preview |
| App icon, 512 x 512 | `images/icon.png` |
| Feature graphic, 1024 x 500 | `images/featureGraphic.png` |
| Phone screenshots | `images/phoneScreenshots/1-5.png` |
| Category | Finance |
| Privacy policy | https://github.com/monir1510/goldylive/blob/main/PRIVACY.md (push `PRIVACY.md` first) |
| Contact email | Required. Use an address you are happy to show publicly |

## 4. App content (Policy > App content)

- **Privacy policy**: the URL above.
- **Ads**: No, the app has no ads.
- **App access**: All functionality is available without special access.
- **Content rating**: Fill in the IARC questionnaire, category "Utility, Productivity, Communication or Other". Answer No to every content question. Expected rating: Everyone / 3+.
- **Target audience**: 18 and over (a price tracker for buying gold; this avoids the Families policy).
- **News app**: No.
- **Government app**: No. The listing and the app state it is not affiliated with BAJUS.
- **Financial features**: "My app doesn't provide any financial features" (it shows prices only, with no trading, loans, payments or crypto).
- **Health**: No health features.
- **Data safety**:
  - Does your app collect or share any of the required user data types? **No.**
  - Is all user data encrypted in transit? Yes. The price sites use HTTPS.
  - Account deletion: not applicable (no accounts).
- **Foreground service / Exact alarm / Full-screen intent**: not declared, so no forms.
- **Restricted permissions**: none. The `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` permission was removed for Play. The "Keep price checks running" banner now opens App info > Battery instead.

## 5. Testing track

New personal developer accounts must run a closed test before applying for production. At the time of writing that means at least 12 opted-in testers for 14 days in a row. Check the current rule in Play Console under Dashboard > "Publish your app on Google Play".

## 6. Data source

Prices are scraped from bajus.org. Play can remove apps after an IP or impersonation complaint, so keep the "not affiliated" text in the listing and in the app (About dialog and the Rates footer), do not use the BAJUS logo, and consider asking BAJUS for written permission.
