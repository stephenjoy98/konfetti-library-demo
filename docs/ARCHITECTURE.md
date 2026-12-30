# How Confetti Lab fits together

A single Android module (`app`), package `io.github.stephenjoy98.confettilab`, written in Kotlin with Jetpack
Compose and Material 3. No dependency injection, no navigation library: a small page stack and a few singletons
(`object`s) that hold state as `StateFlow`s.

```
app/src/main/java/io/github/stephenjoy98/confettilab/
├── ConfettiLabApp.kt    Application: starts prefs and the design store, schedules the update check
├── data/                Design model, presets, palettes, export, storage, prefs, changelog parser
├── update/              Self-update from GitHub releases
└── ui/                  Editor (home), controls, preview, export sheet, saved designs, settings, About

app-common/              Git submodule (https://github.com/stephenjoy98/app-common), Gradle module :common:
                         theme, settings tiles, About parts, apps list, haptics, every ic_* icon
```

## Designs (`data/`)

- `Confetti`: one emitter, every knob the editor shows (origin point or line, angle, spread, speed range, damping,
  burst or stream, amount, duration, delay, lifetime, fade, shapes, strip ratio, size range, mass, colours, spin).
  `toParty()` turns it into a Konfetti `Party`; `toJson()`/`fromJson()` read and write it, with defaults for any
  missing field. Bursts avoid a Konfetti pitfall: `Emitter.max(n)` divides the duration by `n` in whole
  milliseconds, so a burst shorter than its piece count would make pieces forever. `burstRate`/`emitMs` turn a
  fast burst into the same pieces per second and round a slow one's time up (the Kotlin export does the same).
  `PlayTest` runs every preset and the slider extremes through Konfetti's particle system to keep it that way.
- `Design`: a name and a list of `Confetti`s that play together. JSON format `"format": "confetti-lab/1"`.
- `Presets`: the starting designs in the dropdown. `Palettes`: named colour sets.
- `Export`: `json(design)` and `kotlin(design)` (a `fun <name>Confetti(): List<Party>` ready to paste next to
  `KonfettiView`), plus file and function names.
- `Designs`: the design being edited (`current`) and the saved list (`saved`), stored as `current.json` and
  `saved.json` in `filesDir`, written to a temp file and renamed so a crash never leaves half a file.

## Preview and layering (`ui/Preview.kt`)

Konfetti's `KonfettiView` reads its parties once, when it starts. To let several rounds play at the same time (a
new Fire adds confetti on top of what is still falling, like confettijs.org), every Fire adds a `Round` to
`Rounds`; `ConfettiPreview` draws one `KonfettiView` per round inside `key(round.id)` and removes the round when its
longest confetti has finished. The origin marker (a dot, or a dashed line, with an
arrow for the direction) shows the confetti being edited. A tap on the preview calls `Rounds.fireAt`, which moves
every confetti's start to the tap (`Confetti.movedTo`: a point moves, a line keeps its shape centred there), as
confetti.js does with a click. `StageScreen` (Page.Stage) is the same full screen. At most 24 rounds are kept.

## Editor (`ui/EditorScreen.kt`, `ui/Controls.kt`)

The preview is pinned on top; the controls scroll under it in tiled groups (Design, Confettis in this design,
Where it starts, Direction and speed, How many and how long, Pieces, Colours, Spin). `Controls.kt` holds the
building blocks: `ControlGroup`/`tile`, `LabeledSlider`, `LabeledRange`, `SwitchLine`, `Dropdown`, and the two
dials: `AngleDial` (direction, with the spread drawn as a wedge, Konfetti's angle convention: 0° right, 90° down)
and `AmountDial` (a value on a clockwise arc). With Live on, the preview fires 450 ms after the last change.

## Pages

`ui/MainActivity.kt` keeps a stack of `Page` keys in `rememberSaveable` inside app-common's `PredictiveBackPages`.
Home is the editor; Stage (full screen), Saved designs, Settings, Localization, Picture frames, About, Changelog, Features and Updates are pages. To add a screen:
add a `Page`, give it a key in `Page.key`/`fromKey`, and draw it in the `when` in `MainActivity`.

## Shared code (app-common)

`theme.AppTheme` (fed by `ui/Theme.kt`), `settings.*` tiles, `about.*`, `apps.*`, `haptics.*` and every
`R.drawable.ic_*` (`android.nonTransitiveRClass=false` merges them into the app's `R`). Change them there, not
here. After cloning run `git submodule update --init`.

Haptics: buttons `tapped { … }`, chips and choices `tapped(Haptic.SELECT)`, sliders `slid(…)` / `slidRange(…)` (a tick per
notch), dials `rememberNotches(…)`, switches `switched { … }`; outcomes `Haptics.play(…)`: BURST for Fire all, CONFIRM for Save and Copy, WARNING before Delete,
REJECT for a file that isn't a design.

## Tests and checks

- `app/src/test/…/data/DesignTest.kt`: JSON round trips of every preset, defaults, colour parsing, the Kotlin
  export. `./gradlew testDebugUnitTest`.
- `tools/emulator-smoke.sh`: CI installs the app on an emulator, fires layered rounds, opens every dropdown, dial
  group, the export sheet, Saved designs, Settings and About, and pushes screenshots to the `ci-screenshots` branch.
  Keep its tap labels in step with the UI text.

## Dock, What's new and winter (1.1.0)

The first page and Settings share app-common's `AppDock` (home tab on the left, Settings on the right, as in every
app), drawn by `MainActivity` over the page stack; pages leave `LocalDockInset` free at the bottom. What's new after
an update is app-common's short `WhatsNewSheet`, reading the bundled CHANGELOG.md with app-common's `Changelog`.
The winter theme is app-common's `winter` package: `ProvideSnow` in the theme, `Snowfall()` over the app and
`winterTile()` in Settings → Look and feel.

## Settings as a tree

The first page is app-common's `SettingsTree`, which decides the order in every app. All of it is in `ui/SettingsScreen.kt`:
`SettingsScreen`: Look and feel (`LookScreen`), Picture frames (`FramesScreen`: app-common's `PictureCropSheet`; `data/Pictures` draws or reads the picture), Localization (`LocalizationScreen`: app-common's `LocalizationTiles`; show every full date with its `Dates`), Updates, About. A new setting goes on the page it belongs to, or a new `section(…)` with its own `Page` in `MainActivity`; never as a tile on the first page.
