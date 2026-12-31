<div align="center">

<img src="docs/logo.png" width="132" alt="Shizuku-Next Enhanced">

# Shizuku-Next Enhanced

A fork of [Shizuku-Next](https://github.com/rushiranpise/Shizuku-Next) with a per-app **recovery grace**, four app designs, and stronger hiding of debugging from chosen apps.

<img width="200" alt="Bento design" src="docs/screenshots/design-bento.png">
<img width="200" alt="Apple design" src="docs/screenshots/design-apple.png">
<img width="200" alt="One UI design" src="docs/screenshots/design-oneui.png">
<img width="200" alt="Material Expressive design" src="docs/screenshots/design-expressive.png">

Bento &middot; Apple &middot; One UI &middot; Material Expressive

Built on [rushiranpise/Shizuku-Next](https://github.com/rushiranpise/Shizuku-Next) &middot; original [RikkaApps/Shizuku](https://github.com/RikkaApps/Shizuku) &middot; Apache-2.0

</div>

## Based on Shizuku-Next

This fork uses the Shizuku-Next code up to **19 December 2026**: the server, the API, every start method, and the manager features such as the firewall, modules, shell and app tools. Since 14.1.21 it also carries these newer Shizuku-Next features, each tested on a phone one at a time: safer start and restart, accessibility restore after hiding, Private DNS profiles, the Shell tile, network mode, permission history, the APK installer and uninstaller, and the app tools layout in every design. Persistent ADB port, work profile support and start without Wi-Fi are not included yet. That work belongs to Shizuku-Next and the projects before it. The [Shizuku-Next README](https://github.com/rushiranpise/Shizuku-Next#readme) has the full feature list.

## What this fork adds

- **Recovery grace.** Debugging stays hidden for a set time after a listed app closes, so banking and UPI hand-offs keep working. New apps get 10 minutes, and you can change it per app. When several listed apps are open, the longest grace wins. A live countdown notification offers *Start Shizuku now* and *+1 min*.
- **Four designs.** Pick Bento, Apple, One UI or Material Expressive in Settings > Appearance. Each covers every screen, in light and dark.
- **Stronger hiding.** ADB stays hidden the whole time a listed app is open. Computer ADB connections can be dropped before it opens, and a custom keyboard can be swapped for a safe one while it runs.
- **Updates come from this fork's releases**, not upstream's.

[CONTRIBUTIONS.md](CONTRIBUTIONS.md) and [NOTICE](NOTICE) say exactly what is original here and what is upstream.

## Download

Get the APK from [Releases](https://github.com/devprateekagrawal/shizuku-next-enhanced/releases). [CHANGELOG.md](CHANGELOG.md) says what changed.

> This fork has its own signing key. Uninstall official Shizuku or another fork first. A server started by the old app keeps running until you stop it or reboot.

## Requirements

- Android 7.0 or newer. Wireless debugging needs Android 11 or newer.
- USB start needs a computer with ADB. Root start needs a rooted phone.

## Build

```bash
git clone --recurse-submodules https://github.com/devprateekagrawal/shizuku-next-enhanced.git
cd shizuku-next-enhanced
./gradlew :manager:assembleDebug
```

Use `./gradlew :manager:assembleRelease` for a release build.

The starter and the code behind wireless pairing are written in Rust, so the build also needs Rust 1.100.1 with the
Android targets:

```bash
rustup toolchain install 1.100.1 --target aarch64-linux-android,armv7-linux-androideabi,i686-linux-android,x86_64-linux-android
rustup override set 1.100.1
```

## Credits

- [RikkaW / RikkaApps](https://github.com/RikkaApps/Shizuku): original Shizuku, server and API.
- [thedjchi](https://github.com/thedjchi/Shizuku): the fork Shizuku-Next continues.
- [rushiranpise / Shizuku-Next](https://github.com/rushiranpise/Shizuku-Next): the direct upstream of this fork.
- [kerneldroid / Nightzuku](https://github.com/kerneldroid/Nightzuku): the ADB module format, actions, services and WebUI bridge.
- [Shevery](https://github.com/HmnDev-Tech/shevery): the module API, guide and catalogue.
- [ShizuWall](https://github.com/AhmetCanArslan/ShizuWall): the firewall's system API fallback.
- [Xhizuku](https://github.com/xeonleonreal/Xhizuku), [KernelSU-Next](https://github.com/KernelSU-Next/KernelSU-Next) and [MMRL](https://github.com/MMRLApp/MMRL): module docs and UI references.
- All upstream contributors and Crowdin translators.
- [![Powered by 100milionseek](https://100milionseek.top/badge.svg)](https://100milionseek.top)

## License

Licensed under the [Apache License 2.0](LICENSE).
