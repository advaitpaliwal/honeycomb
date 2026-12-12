<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/logo-dark.svg">
  <img src="docs/images/logo.svg" width="112" height="112" alt="Honeycomb logo">
</picture>

# Honeycomb

**An AI-native, watch-style OS for Android phones.**

[Download the Android launcher](#download) · [Meet the assistant](#meet-the-assistant) · [Roadmap](ROADMAP.md)

[![Latest release](https://img.shields.io/github/v/release/advaitpaliwal/honeycomb?label=release&color=FF9F0A)](https://github.com/advaitpaliwal/honeycomb/releases/latest)
[![License: Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)
[![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](#download)

<img src="docs/images/face-stacked.png" width="150" alt="Stacked face: the hour over the minutes in tall digits">&nbsp;
<img src="docs/images/face-split.png" width="150" alt="Split face: two colour fields with the hour over the minutes">&nbsp;
<img src="docs/images/face-hour.png" width="150" alt="Hour face: one huge hour digit with the hands over it">&nbsp;
<img src="docs/images/face-classic.png" width="150" alt="Classic face: an analog dial filling the screen">&nbsp;
<img src="docs/images/face-info.png" width="150" alt="Info face: date, time, a running timer and the song playing">
<br><br>
<img src="docs/images/dynamic-grid.png" width="150" alt="Tap the face: your most used apps in a cluster">&nbsp;
<img src="docs/images/all-apps.png" width="150" alt="All your apps in an Apple Watch-style honeycomb grid">&nbsp;
<img src="docs/images/list-view.png" width="150" alt="A-Z list view with search and right-edge scrubber">&nbsp;
<img src="docs/images/smart-stack.png" width="150" alt="Swipe up: the Smart Stack with a live countdown timer and Now Playing">&nbsp;
<img src="docs/images/control-centre.png" width="150" alt="Control Centre: Wi-Fi, Bluetooth, flashlight and more">

</div>

## What you can install today

Honeycomb starts with a watch face. Tap for seven apps picked for the moment. Swipe up to see how much time is left on your timer, change the song, or check a widget in the Smart Stack.

**The public release is an Android launcher.** It replaces your home screen, not Android. Keep your apps and switch back whenever you like. No root or account required.

## Meet the assistant

Imagine saying, “Make me a packing list for the weekend and pin it to my Smart Stack.” The next time you swipe up, you can check things off right there on the home screen.

That’s the idea behind **Honeycomb’s AI assistant**. The **unreleased prototype** explores turning voice or text requests into small, interactive tools. The assistant isn’t in the launcher download or this source tree. Bringing the assistant into the operating system itself is a [longer-term goal](ROADMAP.md).

## Why I made this

I kept unlocking my phone to do one thing and getting pulled into a feed. On my watch, I could glance at a timer, skip a song, and get on with my day. I wanted that same simplicity on a phone, with all my apps still a tap away.

## Using the launcher

| Do this | And you get |
| --- | --- |
| Tap or swipe left on the face | Your seven most used apps in a clean cluster |
| Swipe down on the face | Instant app search (skips straight to the keyboard) |
| Swipe left or tap **All Apps** | Every app in a honeycomb grid or A–Z list view with scrubber & search |
| Swipe up on the face | The Smart Stack: live timers, now playing, and your Android widgets |
| Touch and hold the face | Pick a different face, or edit one |
| Swipe down from the top-right (just below the status bar) | Control Centre: Brightness slider, **Block**, Settings, and quick toggles |
| Swipe down from the top-left | Notification Centre |
| Swipe up from the bottom line | Back to the face from anywhere. On the face itself, your apps |
| Swipe right or Back | Up one level |
| Search `"block"`, `"brightness"`, or `"settings"` | Jump straight to Block, Control Centre, or Honeycomb Settings |

There are six faces to pick from: Stacked, Info, Split, Hour, Classic and Plain. Colours, text size and dark mode follow your phone's own settings.

### How Honeycomb picks your apps

The launcher learns from the apps you open and when you open them. It also considers signals like headphones connecting, music playing, or an upcoming alarm. Ranking happens on your phone. Without usage access, Honeycomb counts the apps you open from the launcher.

### Built-in Block (Feeds & Websites, 100% on-device)

Honeycomb includes a built-in **Block** app right in your app grid (and in Control Centre & Quick Settings):
- **Short-form feeds & addictive tabs:** Block Instagram Reels/Explore, YouTube Shorts, Snapchat Spotlight, TikTok, and more — or add a pause/limit before opening distracting apps.
- **Zero-VPN website blocking:** Block distracting domains or toggle built-in categories (Social, News, Video, Shopping, Adult) with per-site controls and custom domains — all locally on-device with no VPN and no external server.
- **Strict mode:** Optional 24-hour cooldown before a block rule can be loosened or turned off.

<div align="center">
<img src="docs/images/block-main.png" width="170" alt="Honeycomb Block: in-app feeds, blocked apps, websites, pause before opening, and 24-hour strict mode">&nbsp;&nbsp;
<img src="docs/images/block-instagram.png" width="170" alt="Instagram feed toggles: block Reels, Explore, and Home Feed individually">&nbsp;&nbsp;
<img src="docs/images/block-websites.png" width="170" alt="Zero-VPN website blocking with built-in categories and custom domains">
</div>

## Download

**[Download the latest APK](https://github.com/advaitpaliwal/honeycomb/releases/latest)** (Android 7.0 or newer).

### Direct APK install & built-in updates
1. On your phone, open the link above and tap `honeycomb-x.y.z.apk` under **Assets**.
2. Open the downloaded file. If Android asks, allow your browser to install apps.
3. **Google Play Protect warning (expected for sideloaded APKs):** Tap **More details → Install anyway** (see visual guide below).
4. Open Honeycomb. Setup asks to make it your home app, then walks you through the rest one screen at a time. Every step can be skipped.
5. **Restricted settings (Android 13–16):** If Notification access or Accessibility (Block) is greyed out, tap **App info → ⋮ → Allow restricted settings** once (see visual guide below).
6. **Stay up to date in one tap:** Honeycomb checks GitHub Releases automatically (or anytime from **Control Centre › Settings › Updates**), verifies the release SHA-256 checksum, and hands the signed APK directly to Android's package installer.

### Google Play Protect & Restricted Settings (Why it appears & how to continue)

> **Why does Google Play Protect say *"Unsafe app blocked"* or *"This app can request access to sensitive data"*?**
> Per [Google's official Play Protect guidance](https://developers.google.com/android/play-protect/warning-dev-guidance), Android automatically flags **any** APK installed outside the Google Play Store (from a browser, file manager, or in-app updater) if it declares **`BIND_NOTIFICATION_LISTENER_SERVICE`** or **`BIND_ACCESSIBILITY_SERVICE`**.
>
> Honeycomb declares both transparently for its core features — **Notification Listener** powers Notification Centre, Now Playing, Live Updates, and notification importance ranking, and **Accessibility** powers optional local feed/website blocking (**Honeycomb Block**, off by default, `isAccessibilityTool="false"`).
>
> Honeycomb is **100% open source (Apache 2.0)**, built reproducibly and signed via GitHub Actions, with every release publishing a `.sha256` checksum that the built-in updater verifies before installing. (Installing via `adb install` skips the Play Protect dialog completely.)

<div align="center">
<img src="docs/images/play-protect-bypass.png" width="760" alt="Step-by-step guide: Tap More details, then Install anyway on the Google Play Protect dialog">
<br><br>
<img src="docs/images/restricted-settings.png" width="760" alt="Step-by-step guide: Open Honeycomb App info, tap the 3-dot menu, and tap Allow restricted settings">
</div>

### Updates with Obtainium
If you prefer managing sideloaded apps with [Obtainium](https://github.com/ImranR98/Obtainium), add `https://github.com/advaitpaliwal/honeycomb` to track releases there too.

**To go back,** open Settings › Apps › Default apps › Home app, pick your old home screen, then uninstall Honeycomb.

## Launcher privacy & permissions

The released launcher needs no account and has no ads. It uses GitHub Releases to check for and download updates. You can skip optional permissions during setup.

| Permission | Why |
| --- | --- |
| Home app role | To be your home screen |
| See all apps (`QUERY_ALL_PACKAGES`) | To list every app you can open |
| Network state (`ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`) | Anonymized on-device Wi-Fi vs cellular context & dwell place inference (zero GPS/Location) |
| Internet (`INTERNET`) | To check for and download updates from GitHub Releases |
| Install packages (optional) | To install an update when you tap it |
| Usage access (optional) | To rank your 7 contextual apps & Smart Stack widgets (otherwise Honeycomb counts launches locally) |
| Notification access (optional) | For Notification Centre, Now Playing, Live Updates, and notification importance ranking |
| Do Not Disturb access (optional) | For the Quiet toggle in Control Centre |
| Modify system settings (optional) | For the Brightness slider in Control Centre |
| Accessibility, "Honeycomb Block" (optional, off by default) | To block short-form feeds (Reels, Shorts) and websites locally on-device |

## FAQ

**Which Android versions are supported?**
Android 7.0 (Nougat, API 24) through Android 16+. Modern features like Material You wallpaper colours, GPU backdrop blur, themed monochrome icons, and Android 16 Live Updates activate automatically on versions that support them, with clean fallbacks on older compact phones.

**Does Block need a VPN or root?**
No. **Honeycomb Block** runs locally using Android's Accessibility service when you turn it on, so your VPN slot stays free.

**Why is "Allow restricted settings" needed for Notifications or Block?**
Android 13+ automatically restricts Notification and Accessibility toggles for apps installed outside Google Play. Tapping **App info › ⋮ › Allow restricted settings** once unlocks them.

**What happens to my existing apps, banking apps, and widgets?**
Your apps and their data stay on your phone. You can add Android widgets to the Smart Stack.

**Will this come to Google Play or F-Droid?**
Google Play is on the [roadmap](ROADMAP.md). For now, use GitHub Releases or [Obtainium](https://github.com/ImranR98/Obtainium).

**How do I switch back to my old home screen?**
Open **Settings › Apps › Default apps › Home app**, pick your previous launcher, and uninstall Honeycomb.

## Build from source

You need JDK 17 and the Android SDK, with `ANDROID_HOME` set.

```sh
git clone https://github.com/advaitpaliwal/honeycomb.git
cd honeycomb
./gradlew :launcher:assembleApp
adb install -r launcher/build/outputs/apk/app/launcher-app.apk
adb shell cmd package set-home-activity org.honeycomb.launcher/.LauncherActivity
```

Tests:

```sh
./gradlew :launcher:testDebugUnitTest
# device tests run only on the honeycomb-a16 emulator
ANDROID_SERIAL=emulator-5554 bash scripts/test-launcher-device.sh
```

To set up a phone over USB with a one-command undo, see [docs/setup-phone.md](docs/setup-phone.md).

## Contributing

Issues and pull requests are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) first, and see [docs/design-language.md](docs/design-language.md) for how the screens are built.

## License

Honeycomb is released under the [Apache License 2.0](LICENSE).

## Credits

- [Big Shoulders Display](https://fonts.google.com/specimen/Big+Shoulders+Display) for the watch digits, under the [SIL Open Font License 1.1](licenses/BigShouldersDisplay-OFL.txt).
- [Inter](https://rsms.me/inter/) for text, under the SIL Open Font License 1.1.
- [Feedcut](https://github.com/Yxonyx/feedcut) for the feed pause, under the Apache License 2.0.

Full notices are in [NOTICE](NOTICE). Honeycomb is not affiliated with Apple.
