# What this fork adds

**Shizuku-Next Enhanced** is a fork of
[rushiranpise/Shizuku-Next](https://github.com/rushiranpise/Shizuku-Next).
Everything in Shizuku-Next — and in the projects it descends from —
remains the work of its original authors and is used here under the
Apache License, Version 2.0. See [NOTICE](NOTICE) and [Credits](#credits).

This document states, honestly and in detail, **which parts of this fork are
original work added here** and which parts are upstream. It exists so the
added work is clearly attributable, and so upstream work is never claimed as
ours.

---

## Lineage

```
RikkaApps/Shizuku        original Shizuku, server and API
    └─ thedjchi/Shizuku           intermediate fork
         └─ rushiranpise/Shizuku-Next    direct upstream of this fork
              └─ this fork: Shizuku-Next Enhanced
```

All four are licensed under Apache-2.0. Their copyrights belong to their
respective authors.

---

## Added in this fork (original work, Apache-2.0)

The addition is a **per-app recovery grace** system. Upstream Shizuku-Next
already lets you list an app so that, **while that app is in the foreground**,
the debugging signals it objects to (developer options, USB/wireless
debugging, etc.) are hidden and then restored the moment it leaves. That base
per-app hiding feature is **upstream's**.

**What this fork adds is the recovery layer built on top of it:** a configurable
grace period that keeps those signals hidden for a short, chosen time *after*
the app leaves the foreground, so the app survives permission dialogs,
floating windows and hand-offs to another app (for example a UPI/banking
hand-off), while Shizuku restores itself automatically on app close or when
the grace runs out.

### Recovery grace — behaviour (original)
- **Per-app grace minutes** (0–30, default 0 = upstream's immediate-restore
  behaviour; the feature is opt-in).
- **Max-grace when several listed apps are open at once:** the *longest*
  active grace governs. A short-grace app opened over a long-grace one cannot
  cut the long one short, and when the short app closes the long one keeps
  holding. Implemented as a map of per-app monotonic deadlines
  (`SystemClock.elapsedRealtime`), with the latest deadline the primary.
- **Early restore on real close:** when the user is actually seen to close a
  held app (process-exit reasons), its grace is dropped early rather than
  waiting for the timer.
- **Automatic recovery:** when the last grace ends, the existing
  server-recovery path brings Shizuku back.

### Recovery grace — surfaces (original)
- **Live countdown notification** — a custom notification layout showing the
  remaining grace as a large, live countdown, with **Start Shizuku now** and
  **+1 min** actions. (`DecoratedCustomViewStyle` + a countdown `Chronometer`.)
- **Grace configuration screen** — a per-app minutes picker (presets + a
  remembered custom value).
- **Back navigation fix** — Back from a hiding signal's app-list and from the
  grace screen returns to the Hiding list, not the home grid.

### Files that are original work here
Wholly new in this fork:
- `manager/src/main/java/moe/shizuku/manager/ui/screen/GraceScreen.kt` — grace configuration screen.
- `manager/src/main/res/layout/notification_grace.xml` — grace notification layout.
- `manager/src/main/res/drawable/grace_badge_bg.xml` — grace countdown chip.

Substantially extended here (the recovery-grace additions are ours; the rest
of each file is upstream):
- `manager/src/main/java/moe/shizuku/manager/manage/Hiding.kt` — grace storage, the max-grace deadline map, and the grace public API.
- `manager/src/main/java/moe/shizuku/manager/service/HidingWatchService.kt` — the grace countdown notification and grace handling in the watch loop.
- `manager/src/main/java/moe/shizuku/manager/receiver/HidingRestoreReceiver.kt` — the grace actions (start-now, +1 min).
- `manager/src/main/java/moe/shizuku/manager/ui/ShizukuApp.kt` — grace-screen navigation and Back-to-Hiding routing.
- `manager/src/main/java/moe/shizuku/manager/ui/screen/HidingScreen.kt` — the Recovery-grace entry row.
- `manager/src/main/res/values/strings.xml` — grace strings only.

The authoritative record of exactly what changed is the git history of these
commits (see the repository log).

---

## Everything else is upstream

Shizuku itself — the privileged server, the API, the ADB/root start methods,
the app and its UI, and **the base per-app signal-hiding feature** — is the
work of the upstream projects listed below, not of this fork.

## Credits

- [RikkaW / RikkaApps](https://github.com/RikkaApps/Shizuku) — original Shizuku, server, and API.
- [thedjchi](https://github.com/thedjchi/Shizuku) — upstream fork and many inherited features.
- [rushiranpise / Shizuku-Next](https://github.com/rushiranpise/Shizuku-Next) — the direct upstream this fork is built on.
- All upstream contributors and Crowdin translators.

## License

This fork is distributed under the Apache License, Version 2.0, the same
licence as upstream. See [LICENSE](LICENSE). The original copyrights are
retained; the additions described above are © 2026 the Shizuku-Next Enhanced
contributors, also under Apache-2.0.
