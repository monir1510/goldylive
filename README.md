# GoldyLive

Live BAJUS gold prices in Bangladeshi Taka per Vori, for Android.

GoldyLive shows the official BAJUS rates for 22K, 21K, 18K and Traditional gold. It notifies you when the price moves and when it reaches a target you set. It also has historical charts, a Vori calculator and a home screen widget.

- No accounts, ads or analytics. All data stays on the device.
- Prices come from [bajus.org](https://www.bajus.org/gold-price), with goldratebd.com as a fallback.
- Not affiliated with BAJUS.

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="240"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="240"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="240">

## Build

Requires JDK 17 or newer and the Android SDK.

```sh
./gradlew :app:assembleDebug        # debug APK
./gradlew :app:testDebugUnitTest    # unit tests
```

## License

GPL-3.0-only. See [LICENSE](LICENSE).
