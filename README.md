<p align="center">
  <img width="160" height="160" alt="BTL-link logo" src="./assets/btl-link-logo.svg" />
</p>

<h1 align="center">BTL-link App</h1>

<p align="center">
  Universal FOSS Android app for temporary, auto-expiring short links powered by <a href="https://btl.dpdns.org">btl.dpdns.org</a>.
  <br />
  <a href="https://razorpay.me/@balajitechlabs">Support development on Razorpay</a>
</p>

<p align="center">
  <a href="https://github.com/balajitechlabs/btl-link-app/releases"><img alt="GitHub Release" src="https://img.shields.io/badge/Releases-Universal%20APK-ffffff?style=for-the-badge&logo=android&logoColor=ffffff&labelColor=0b0b0b" /></a>
  <a href="https://github.com/balajitechlabs/btl-link"><img alt="Backend: btl-link" src="https://img.shields.io/badge/Backend-btl.dpdns.org-ffffff?style=for-the-badge&logo=cloudflareworkers&logoColor=ffffff&labelColor=0b0b0b" /></a>
  <a href="https://github.com/sameerasw/essentials"><img alt="Essentials Intent" src="https://img.shields.io/badge/Essentials-Intent%20Ready-ffffff?style=for-the-badge&logo=github&logoColor=ffffff&labelColor=0b0b0b" /></a>
  <a href="./LICENSE"><img alt="MIT License" src="https://img.shields.io/badge/License-MIT-ffffff?style=for-the-badge&labelColor=0b0b0b" /></a>
</p>

<br />

## How it works

Paste any URL, pick a lifetime (`Once`, `24h`, `48h`, or `7d`), optionally set a custom alias or passcode, and copy, share, or generate a local QR code.

It also works as a quick sheet from the Android Share menu, selected text (`PROCESS_TEXT`), Quick Settings tile, or [Essentials](https://github.com/sameerasw/essentials) via the `com.sameerasw.essentials.action.SHORTEN_LINK` intent (no SDK required).

## Features

- Temporary short links with live expiration countdowns and remote delete
- Custom aliases with live availability check and optional passcode protection
- Tracking parameter stripping and local QR code generator (copy / share / save)
- Quick Settings tile, Share Sheet, and `com.sameerasw.essentials.action.SHORTEN_LINK` support
- Built-in GitHub Releases self-updater and permission manager
- Zero trackers, MIT licensed, universal Android APK (minSdk 26)

## Essentials intent

```xml
<activity-alias
    android:name=".ShortenActivity"
    android:exported="true"
    android:targetActivity=".ShareShortenActivity">
    <intent-filter>
        <action android:name="com.sameerasw.essentials.action.SHORTEN_LINK" />
        <category android:name="android.intent.category.DEFAULT" />
    </intent-filter>
</activity-alias>
```

Incoming `Intent.EXTRA_TEXT` values are strictly validated (`http`/`https` only, max 2048 characters, no control characters) and always pre-filled for confirmation before shortening.

## Build from source

```bash
./gradlew testDebugUnitTest assembleDebug
```

For signed release builds, create a gitignored `keystore.properties` at the repo root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`). Without it, Gradle falls back cleanly to unsigned builds.

## Credits

Built independently by [balajitechlabs](https://github.com/balajitechlabs) as the Android client for [btl-link](https://github.com/balajitechlabs/btl-link) and companion shortener for [Essentials](https://github.com/sameerasw/essentials) by [Sameera Sandakelum](https://sameerasw.com) (MIT License).

<br />

---

<p align="center">
  <a href="https://github.com/balajitechlabs"><img alt="Built by balajitechlabs" src="https://img.shields.io/badge/Author-balajitechlabs-ffffff?style=for-the-badge&logo=github&logoColor=ffffff&labelColor=0b0b0b" /></a>
  <a href="https://razorpay.me/@balajitechlabs"><img alt="Support on Razorpay" src="https://img.shields.io/badge/Support%20Me-Razorpay-ffffff?style=for-the-badge&logo=razorpay&logoColor=ffffff&labelColor=0b0b0b" /></a>
</p>
