# Syncing upstream (Shizuku-Next) into this fork

This fork keeps **two streams of change** and lets them live together:

1. **Our own changes** — the One UI redesign, hiding/adb features, pairing/keyboard
   fixes, etc. These are the commits on `feat/design-themes`.
2. **Upstream changes** — improvements made in
   [`rushiranpise/Shizuku-Next`](https://github.com/rushiranpise/Shizuku-Next),
   which this fork is based on.

The app's **in-app updater** (`manager/.../utils/UpdateHelper.kt`) points at **our own**
repo (`devprateekagrawal/shizuku-next-enhanced`), so the Update card only ever offers
*our* builds. Pulling in upstream code is a **git / development** activity, done here —
it never changes what the shipped app offers users.

## Remotes

```
origin    https://github.com/devprateekagrawal/shizuku-next-enhanced.git   (our fork)
upstream  https://github.com/rushiranpise/Shizuku-Next.git                 (fetch only; push disabled)
```

If `upstream` is missing:

```
git remote add upstream https://github.com/rushiranpise/Shizuku-Next.git
git remote set-url --push upstream DISABLED_no_push
```

## 1. See what upstream has that we don't

```
git fetch upstream
git log --oneline --no-merges HEAD..upstream/master      # commits we're missing
git rev-list --left-right --count HEAD...upstream/master  # "ours-ahead  upstream-ahead"
```

## 2. Pull upstream changes in — two options

**A. Cherry-pick (recommended for selective, low-risk syncing).**
Take only the upstream commits you want (a bug fix, a new feature), onto a sync branch:

```
git switch feat/design-themes
git switch -c sync/upstream-YYYY-MM-DD
git cherry-pick <sha>              # or a range: <sha1>^..<shaN>
# resolve conflicts, then:  git cherry-pick --continue
```

Build + test on the 13R, then merge the sync branch back into `feat/design-themes`.

**B. Merge (brings everything at once; bigger conflict surface).**

```
git switch feat/design-themes
git switch -c sync/upstream-YYYY-MM-DD
git merge upstream/master          # resolve conflicts
```

Prefer **A** when upstream is far ahead (it is — 100+ commits), so each change is
reviewed and built in isolation rather than in one giant merge.

## 3. Conflict hot-spots (our changes concentrate here)

Expect conflicts in files we've heavily customised. Resolve by **keeping our behaviour**
and folding in the upstream fix:

- `manager/src/main/java/moe/shizuku/manager/ui/**` — our One UI screens
- `manager/.../manage/Hiding*.kt`, `service/HidingWatchService.kt`,
  `start/*.kt`, `receiver/ShizukuReceiverStarter.kt` — our hiding/adb work
- `manager/src/main/res/values/strings*.xml`, `strings_proto_*.xml` — our copy
- `manager/build.gradle` — keep our `applicationId = "moe.shizuku.privileged.api"`
  and versioning
- `manager/.../utils/UpdateHelper.kt` — **keep our repo URL**
  (`devprateekagrawal/shizuku-next-enhanced`); never let an upstream merge point it back
  at `rushiranpise/Shizuku-Next`.

## 4. Never push to upstream

Push is disabled on the `upstream` remote. Our commits only ever go to `origin`.

## 5. After any sync

- Build: `cd repo && JAVA_HOME=<jdk-21> ./gradlew :manager:assembleDebug -q`
- Install on the 13R and sanity-check the features we rely on (hiding, pairing, One UI).
- Commit on `feat/design-themes`; push to `origin` only.
