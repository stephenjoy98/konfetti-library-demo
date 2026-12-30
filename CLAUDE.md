# CLAUDE.md — Confetti Lab

Working notes for Claude. Read this first; it keeps decisions from earlier sessions. README.md describes features
for users; CHANGELOG.md lists every release.

## The project

**Confetti Lab**: an Android app to try out confetti variations from the Konfetti library (konfetti-compose 2.0.5)
with dropdowns, sliders and dials, and export them (user, 2026-12-16). Same owner and **same rules as
`stephenjoy98/heat-map`, `mycopi`, `recipes`, `toolkit` and `waypoint`**: mockup first, before/after pictures,
SemVer, beta/stable CI, wide dialogs, Material Round icons (no emoji), M3 Expressive motion (app-common springs, no
tween, `ConnectedButtonGroup`, `PredictiveBackPages`), app-common haptics, settings rows as tiles, the shared About
page and apps list. Read heat-map's CLAUDE.md for details.

- Owner: **@stephenjoy98** (GitHub), Canada. Licence GPL-3.0-or-later (LICENSE + NOTICE); Konfetti is ISC.
- Repo **`stephenjoy98/konfetti-library-demo`**, default branch `main` (the user asked to build in `main`,
  2026-12-16). Package `io.github.stephenjoy98.confettilab`, single `app` module, APK `confetti-lab-X.Y.Z.apk`.
- Toolchain: Kotlin 2.2.21, AGP 8.13.0, Gradle 8.14.3, compileSdk 36, targetSdk 35, minSdk 26, Compose BOM
  2025.09.01. Skeleton copied from toolkit 0.6.0.
- Commit messages end with the Co-Authored-By / Claude-Session trailers from the session's system reminder. No
  model names in commits or code.

## Decisions

- **Layering (user, 2026-12-16: "multiple confettis can be displayed together", like confettijs.org):** a design
  is a list of confettis that all fire together, and each Fire adds a new `Round` (its own `KonfettiView` in
  `key(id)`) on top of rounds still playing; nothing restarts. Max 24 rounds. Tapping the preview (or the full-screen Stage page) fires the design from the tap point, as the user's confettijs.org video showed (2026-12-16); preset Sprinkles copies that look. KonfettiView reads parties only at
  start, which is why it is one view per round.
- "Just this one" fires only the selected confetti; Live fires everything 450 ms after the last change.
- Export: Kotlin (`fun <name>Confetti(): List<Party>`) and JSON (`confetti-lab/1`, also the save/import format).
  New JSON fields must have defaults.
- No mockup was drawn for 1.0.0: the user asked for the app to be built directly.
- Launcher icon: vector `ic_launcher_foreground.xml` (Material celebration in #FCE18A plus coloured pieces) on
  #1E1F20, monochrome version for themed icons.

## Docs and versions

- README, docs/ARCHITECTURE.md, CONTRIBUTING.md, NOTICE, THIRD_PARTY_NOTICES.md, KDoc; keep them true.
- Version only in `gradle.properties` → `appVersion` (currently **1.8.0**); versionCode = MAJOR*10000 + MINOR*100 +
  PATCH; the build fails without a `## [x.y.z]` CHANGELOG entry. Keep README, THIRD_PARTY_NOTICES and About
  `FEATURES` in sync. Before/after pictures of visible changes in `docs/screenshots/<x.y.z>/`.
- CI (`.github/workflows/android.yml`): push to `main` → beta `vX.Y.Z-beta.N`; workflow_dispatch with
  `inputs[stable]=true` or `[stable]` in the commit message → stable. The emulator smoke test
  (`tools/emulator-smoke.sh`) runs on branches other than `main` and pushes screenshots to `ci-screenshots`.

## Signing

`app/signing/dev.keystore` (pkcs12, alias `dev`, password `confettilabdev`) for debug and release, so updates
install over each other. SHA-1 `1C:94:22:4B:62:39:EC:BF:35:8B:9D:82:2B:C7:3D:9C:BD:AD:CC:26`, SHA-256
`49:F9:F8:7C:A8:2E:1E:6B:31:E5:60:2E:04:4D:BE:56:D7:90:8D:F8:A7:55:20:85:36:AD:2F:BF:76:BF:FC:08`.

## Shared code: app-common

`app-common/` submodule (https://github.com/stephenjoy98/app-common), Gradle module `:common`. Shared things
(theme, tiles, About parts, apps list, haptics, icons, basics) are changed there, by the leader chat only (its docs/ROLLOUT.md); then
the submodule moves here. Missing icons are made with its `tools/make_icons.py`.
- **1.1.0 (owner, 2026-12-22, mockup approved in Waypoint `docs/design/dock-everywhere-mockup.png`)**: app-common's
  `AppDock` (Editor · Settings; home always left, Settings always right, the rest is this app's), shown on the first page and
  on Settings; the top bar's gear is gone. What's new is app-common's short `WhatsNewSheet` (`changelog/`, this app's
  own `data/Changelog.kt` removed). Winter theme: `ProvideSnow` in the theme, `Snowfall()` over the app,
  `winterTile()` in Settings → Appearance.
- **1.2.0, the settings tree (user, 2026-12-23: "Build the settings tree as you suggested, have the same sequence, settings
  names and icons")**: app-common's `SettingsTree`, mockups there in `docs/design/settings-tree-1.png` and `-2.png`. New
  settings go inside a section's page, never on the first one.
- **1.3.0 (user, 2026-12-23)**: no Vibration switch in Look and feel any more ("Remove the vibration buttons"); the buzzing stays and
  follows the phone's touch feedback.
- **1.4.0 (user, 2026-12-28: "Use the confetti app for testing as it is the lightest app")**: app-common's new winter snow
  (tilt, piles that grow, sliding off past 60°) is tried here first. The smoke test tilts the emulator with `adb emu sensor set
  acceleration`, with Android's animations on, and records it in snow.mp4.
- **1.5.0 (user, 2026-12-28)**: app-common's `UpdateNotes` is tried here first. The smoke test is offered a made-up update by
  `tools/fake_releases.py` (debug builds read the system property `debug.confettilab.releases`, `TestReleases.kt`).
- **1.6.0 (user, 2026-12-28)**: app-common's new haptics (its docs/HAPTICS.md) and its snow that slides, falls and turns with the phone are tried here first. The smoke test drags a slider
  and a dial and lists what was played under "haptics played" in steps.txt (`setprop log.tag.Haptics VERBOSE`).
- **1.6.1 (2026-12-29)**: `ui/Common.kt` is gone: everything in it is app-common's `ui/Basics.kt` now, tried here first.
- **1.7.0 (user, 2026-12-29: "Yes, build the page and release it as beta")**: Settings › Picture frames tries app-common's `crop/`
  (from MedicRx) in its three shapes; mockup `docs/design/picture-frames-mockup.png`. It's here to test app-common before the other apps get it.
- **1.7.1 (user, 2026-12-29)**: app-common's stronger haptics, `AppSheet` and `DownloadHaptics` are tried here first. The smoke test
  downloads the made-up update slowly (`tools/fake_releases.py`) and checks that SHEET, progress and the end are played.
- **1.8.0 (user, 2026-12-29)**: app-common's Localization (from MedicRx) and its fix for taps on the page a swipe back is leaving. The smoke
  test installs MedicRx's newest beta next to it and checks that the date format goes over, both ways.
