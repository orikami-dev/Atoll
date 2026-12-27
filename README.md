<p align="center">
  <img src="docs/images/atoll-icon.png" width="128" alt="Atoll">
</p>

<h1 align="center">Atoll</h1>
<p align="center">A light, ad-free home screen for Android TV.<br>by ORIKAMI</p>

<p align="center">
  <a href="https://github.com/orikami-dev/atoll/releases/latest">⬇️ <b>Download Atoll.apk</b></a>
  ·
  <a href="https://github.com/orikami-dev/atoll/releases">📦 All versions</a>
  ·
  <a href="CHANGELOG.md">📝 Changelog</a>
</p>

<p align="center">
  <img src="docs/screenshots/home.webp" width="860" alt="Atoll's home screen: favorites, sources and apps">
</p>

<p align="center">
  <img src="docs/screenshots/player.webp" width="425" alt="Mini player">
  <img src="docs/screenshots/weather.webp" width="425" alt="Weather details">
</p>

---

## 🏝️ What it is

Atoll replaces the home screen of your TV with a single calm page: your favorite apps, your sources, all your apps. No ads, no recommendations, no account. The app weighs less than 200 KB and uses no external library.

## ✨ Features

| | |
|---|---|
| ⭐ **Favorites** | Your apps first, in your order. Hold OK on an app to make it a favorite, move it or hide it. |
| 🔌 **Sources** | Television and HDMI inputs, with the names you gave them in your TV's settings. Unplugged ones are dimmed. |
| ☀️ **Weather** | Temperature and sky right in the clock, or in the middle of the top bar; press OK for wind, humidity and the next three days. Find your city by name or postal code. |
| 🎵 **Mini player** | When [Breeze](https://github.com/orikami-dev/breeze) is playing: cover, progress, previous, pause and next. |
| ▶️ **Resume** | The last video left in [Cirrus](https://github.com/orikami-dev/cirrus), ORIKAMI's video app for Android TV, reopened where you stopped. |
| 🎨 **Themes** | Eight themes, each with its own night colors. The cards of Breeze and Cirrus take the theme you chose in each app. |
| 🎮 **Made for the remote** | Everything works with the arrows and OK. In English and French. |

<p align="center">
  <img src="docs/screenshots/theme-sunset.webp" width="425" alt="Sunset theme">
  <img src="docs/screenshots/theme-dusk.webp" width="425" alt="Dusk theme">
  <img src="docs/screenshots/theme-meadow.webp" width="425" alt="Meadow theme">
  <img src="docs/screenshots/theme-blossom.webp" width="425" alt="Blossom theme">
</p>

### 🔒 Privacy

- One permission only: Internet, for the weather.
- Atoll can only connect to [Open-Meteo](https://open-meteo.com): encrypted connections to any other site are refused by [its network settings](app/src/main/res/xml/network.xml). Until you choose a city, it does not connect at all.
- Open-Meteo receives what you type to find your city, then only its coordinates, rounded to about 1 km. No key, no account, no identifier.
- No ads, no analytics, no tracking. Your favorites, hidden apps and last video stay on the TV.

## 📲 Install

1. Download the APK from the [latest release](https://github.com/orikami-dev/atoll/releases/latest) and open it on the TV with a file manager, or install it from a computer with `adb install`.
2. Open Atoll from your apps and check that it works well on your TV.
3. Press Home. If your TV asks which home screen to use, choose Atoll.

Android 6.0 or newer. Tested on one Android TV 11 television so far: reports from other models are welcome in [Issues](https://github.com/orikami-dev/atoll/issues).

### If Home still opens the old home screen

Many TVs keep their own home screen as long as it is enabled. You can turn it off from a computer with [adb](https://developer.android.com/tools/adb), and turn it back on at any time:

```sh
# Android TV: turn off Google's home screen
adb shell pm disable-user --user 0 com.google.android.tvlauncher

# Undo
adb shell pm enable com.google.android.tvlauncher
```

On Google TV the package is `com.google.android.apps.tv.launcherx`; Atoll has not been tested there, and turning it off can also remove other Google TV features.

> [!IMPORTANT]
> Turn the old home screen back on **before** uninstalling Atoll, or the TV will have no home screen left.

### Updates

Install the new APK over the old one: your favorites and settings are kept.

## 🛠️ Build from source

Requires JDK 17 or newer and the Android SDK (API 35).

```sh
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

The result is in `app/build/outputs/apk/release/`. Release builds are signed with your own key: put `storeFile`, `storePassword`, `keyAlias` and `keyPassword` in a `signing.properties` file at the root (ignored by git). Without it, use `:app:assembleDebug`.

The screenshots above are rendered from the real screens, without a device:

```sh
./gradlew :app:recordPaparazziDebug
```

Atoll is written in Kotlin with plain Android views. Code comments are in French.

## 🤝 Contributing

Bug reports and ideas are welcome in [Issues](https://github.com/orikami-dev/atoll/issues). For a bug, give your Atoll version (Customize > About), your TV model, its Android version and the steps to reproduce it.

## ⚖️ Credits and license

Atoll is distributed under the GNU GPL v3.0 (see [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md)).

- Weather data by [Open-Meteo.com](https://open-meteo.com), CC BY 4.0. City search: GeoNames via Open-Meteo.
- [Inter](https://github.com/rsms/inter) typeface, SIL Open Font License 1.1.
- Icons based on [Material Icons](https://github.com/google/material-design-icons), Apache License 2.0.

Atoll is not affiliated with or endorsed by Google or any TV maker.
