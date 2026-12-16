# Contributing

Thanks for helping. A few house rules keep Confetti Lab consistent with the owner's other apps.

- **Design first.** For a new or changed screen, open an issue with a sketch or mockup before writing code.
- **Material 3 Expressive, Material icons.** No emoji in the interface. Icons are vector drawables made from the
  Round set (filled, rounded corners) of `@material-design-icons/svg`, kept in
  [app-common](https://github.com/stephenjoy98/app-common) with its `tools/make_icons.py`. Shared look (theme,
  settings tiles, About parts, haptics, springs) is changed there too, not copied here. Motion uses app-common's
  springs (`spatialSpring`, `fastSpatialSpring`, `effectsSpring`), never `tween`; single choices use
  `ConnectedButtonGroup`. Every dialog is wide.
- **Private by default.** Designs stay on the phone unless the user exports them.
- **Versions.** The version lives only in `gradle.properties` (`appVersion`, SemVer). Every user-visible change
  bumps it and adds a `## [x.y.z]` entry to CHANGELOG.md, written for users; the build fails without one. Major =
  breaks saved designs or settings, minor = features, patch = fixes. Keep README.md, the About page's `FEATURES`
  list and THIRD_PARTY_NOTICES.md in step.
- **Saved designs.** The JSON format is `confetti-lab/1`. New fields need defaults so older files still open.
- **Comments.** Explain why, and anything Android or Konfetti makes surprising. Public classes and functions get a
  KDoc line.
- **Checks.** `./gradlew assembleDebug testDebugUnitTest` before a pull request. CI also runs an emulator smoke
  test; update `tools/emulator-smoke.sh` when you rename something it taps.

How the code is laid out: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

By contributing you agree that your work is licensed under GPL-3.0-or-later.
