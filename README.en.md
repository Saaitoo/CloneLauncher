# Clone Launcher

[![Build](https://github.com/Saaitoo/CloneLauncher/actions/workflows/build.yml/badge.svg)](https://github.com/Saaitoo/CloneLauncher/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
![Android 14+](https://img.shields.io/badge/Android-14%2B-green.svg)

**Use two accounts in any app on one phone (Zalo, Messenger, Telegram, games…), even when your phone won't clone that app.**

### [⬇ Download the latest APK](https://github.com/Saaitoo/CloneLauncher/releases/latest)
Free · Android 14 or later · See [How to use](#how-to-use) below

Android 14+ has built-in app cloning (the clone profile). But stock-Android phones such as **Motorola, Sony and Pixel** limit it: they only allow a few apps from the manufacturer's list, or hide the feature from Settings entirely. Even when an app gets into the clone profile, the stock launcher may refuse to show its icon.

**Clone Launcher** unlocks that built-in feature: put any app into the clone profile and pin the clone's icon to your home screen. No root, everything on the phone with Shizuku.

Real-world example: on a Vietnamese-firmware Motorola, the cloning menu offers Facebook, WhatsApp and Viber but not Zalo. Clone Launcher adds a "Zalo 2" icon for a second Zalo account.

[Tiếng Việt](README.md)

## Features

- **Clone any app**, including apps your phone's cloning list leaves out:
  - **Create the clone profile**, even on phones with no cloning option in Settings, such as Sony and Pixel.
  - **Add apps to the clone** with one tap. The installed app is reused, nothing is downloaded. Add several at once.
  - **Remove apps from the clone** when you no longer need them.
- **Pin the clone's icon** (e.g. "Zalo 2", "Messenger 2") to the home screen. The stock launcher can't hide or remove it.
- **Do everything on one phone** with Shizuku. No PC, no root.
- **Works without Shizuku too**: the app copies ready-made ADB commands for you to run on a PC.
- **5-step setup** inside the app, each step ticks itself off when done.
- **Debugging warning**: many banking apps refuse to run while Developer options are on, so the app reminds you and turns them all off in one tap.
- **Repairs broken icons**, for example after the clone profile is recreated.
- **English and Vietnamese** interface.
- **No Internet permission**, open source.

## Which phones

- **Suitable:** stock or near-stock Android 14+: Motorola, Sony, Pixel…
- **Not supported:** Samsung (its own limit on profiles).
- **Not needed:** Chinese-brand phones (Xiaomi, OPPO, vivo, realme, Honor…), which already let you clone most apps.

## Tested devices

| Device | Android | Notes |
|---|---|---|
| Motorola Signature (Vietnam firmware) | 17 | Stock launcher hides clones not on the maker's list (e.g. Zalo); Clone Launcher pins them |
| Sony SO-53D | 15 | No cloning menu in Settings; profile created with Shizuku |

Works on your phone? Please [report it](../../issues/new?template=device_report.md).

## Download

Get the latest APK from [**Releases**](../../releases/latest). Requires **Android 14 or later**.

Your phone may ask you to allow installs from unknown sources, or Play Protect may warn you because the app isn't from the Play Store. This is normal for apps installed from an APK file.

## How to use

On first launch the app asks for a language, then shows a **Setup** card with 5 steps.

1. **Start Shizuku.** Install [Shizuku](https://shizuku.rikka.app/), connect to Wi-Fi, enable Developer options (tap Build number 7 times) and Wireless debugging. The first time, pair Shizuku using "Pair device with pairing code". Then tap Start in Shizuku, return to Clone Launcher and tap **Grant permission**. Shizuku is only needed to add or remove apps. Cloned icons open without it.
2. **Create the clone profile.** Tap **Create clone profile** (works on any Android 14+ phone with Shizuku). Or clone any app your phone's Settings allows, such as Facebook. If you use Settings, keep that clone, because removing it may delete the whole profile.
3. **Add apps.** In the **Add apps** tab, search for the app and tap **Add**. The installed app is reused; nothing is downloaded.
4. **Pin the icon.** In the **In clone** tab, tap **Pin**. Tap the new icon to open the cloned app.
5. **Turn off debugging.** Tap **Turn all off now**. Shizuku stops too, which is fine.

### Without Shizuku

The **Add** buttons become **Copy command**. Run the copied command on a PC with the phone connected, for example for Zalo:

```
adb shell pm install-existing --user 10 com.zing.zalo
```

The clone profile ID (`10` here) differs between phones, so always use the command the app copies.

## Good to know

- The home-screen icon is a shortcut **owned by Clone Launcher**. Its "App info" or "Uninstall" refers to Clone Launcher, not the cloned app. To manage the cloned app, open Clone Launcher and tap **⋮** next to it.
- Uninstalling Clone Launcher keeps the clone profile, the cloned apps and all their data. Only the home-screen icons disappear. Reinstall and pin again; no need to sign in again.
- The clone profile comes with a few system apps (keyboard, Play Store, Play Services...) that it needs to work. Clone Launcher hides them and won't let you remove them by mistake.
- Updating the app in your main profile also updates the clone, since both use the same APK.

## Why this app exists

Motorola's stock launcher only shows cloned apps that are on the firmware's allowlist, and even deletes home-screen shortcuts belonging to other cloned apps. Clone Launcher's icons belong to the main user, so the launcher leaves them alone. Tapping one opens the app in the clone profile through Android's public `LauncherApps` API. The full analysis (in Vietnamese) is in [docs/TECHNICAL.md](docs/TECHNICAL.md).

## Building

Open the project in Android Studio and press Run, or:

```
./gradlew assembleDebug
```

## License and thanks

Released under the [MIT License](LICENSE). Thanks to [Shizuku](https://github.com/RikkaApps/Shizuku) by RikkaApps.
