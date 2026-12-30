# Changelog

All notable changes to Confetti Lab. Versions follow [SemVer](https://semver.org).

## [1.8.0] - 2026-12-29

### Added

- **Localization** (Settings, just above Updates): choose how dates are written. **Same in all my apps** gives my other apps on
  this phone the same choice, as they get this page too.

### Changed

- Dates are written like 2026-12-29 until you choose another way.

### Fixed

- A tap right after swiping back could still press something on the page you were leaving.

## [1.7.1] - 2026-12-29

### Changed

- **Stronger vibrations**: taps, choices, switches, sliders and progress are all firmer.

### Fixed

- Sheets are felt when they slide up.
- An update's download is felt all the way: while it connects, at every step, and when it's done or has failed.

## [1.7.0] - 2026-12-29

### Added

- **Picture frames** (Settings): try the picture picker my other apps use. Fit a drawing or a picture of your own in a square, a
  circle or a rectangle by pinching and dragging, with lines that turn green when it's centred, and see what comes out.

## [1.6.1] - 2026-12-29

### Changed

- Buttons, pop-ups and page titles come from the code all my apps share. Nothing looks different.

### Fixed

- A tap right after going back no longer presses something on the page you just left.

## [1.6.0] - 2026-12-28

### Added

- **Sliders and dials can be felt**: a soft tick for each notch as you drag, and a knock at either end.
- **Confetti can be felt too**: a pop when it bursts, then a patter that dies away.

### Changed

- **Clearer vibrations**: good news rises, what matters is stronger than what comes often, and quick ticks no longer run
  together. Phones without fine vibration get their own short clicks instead of a buzz.
- **Snow moves more like snow** when you tilt the phone far: part of it slides along the card and part of it crumbles and
  falls. Tilt the other way halfway through and all of it turns round. Hold the phone upright and what's left stays.

### Fixed

- Choosing how often to update, a message's button and swiping a message away weren't felt.
- Picking a preset was felt twice.

## [1.5.0] - 2026-12-28

### Changed

- **An update's notes are easier to read**: they're in a box of their own with a scrollbar, with proper bullets and bold.
  Dragging them scrolls only the notes, not the page or the card around them.
- **Snow slides off the cards in one piece** when you tilt the phone, and breaks up as it drops off the end.

### Fixed

- Thin white lines were left in a card's top corners after its snow had slid off.

## [1.4.1] - 2026-12-28

### Changed

- **Text boxes have a background** now, the same in all my apps.

## [1.4.0] - 2026-12-28

### Added

- **Winter follows your phone**: tilt it and the snow falls the other way. Tilt it more than 60° to a side and the snow slides
  off the cards.
- **Snow piles up slowly** on the cards from the flakes that land there, so every pile is different.

### Changed

- Smaller snowflakes, and lower, smoother piles without jagged edges.

### Fixed

- The snow on the first card in Settings was cut off flat.

## [1.3.1] - 2026-12-27

### Fixed

- **App icons in About are up to date**: when one of my apps gets a new icon, the list shows it the next time you open About. It
  could take a week.

### Removed

- Cookbook Recipes from the list of my apps, while it's still work in progress.

## [1.3.0] - 2026-12-23

### Removed

- The Vibration switch in Look and feel. Buttons and switches always give their buzz now, unless touch feedback is off in your
  phone's own settings.

## [1.2.0] - 2026-12-23

### Changed

- **Settings is one short page** of sections instead of a long list, in the same order in all my apps: Look and feel first, and
  Updates and About last. Nothing was removed.
- Look and feel has the theme, the colours, winter and the vibration together.

## [1.1.0] - 2026-12-22

### Added

- A winter theme: snow falls slowly in front of the pages and settles in a drift of its own on top of every card,
  chip and button. It's on by itself from December to February; Settings → Appearance → Winter turns it off or on.

### Changed

- A floating dock at the bottom, the same in all my apps: Editor · Settings, with Editor always on the left and Settings
  always on the right. Settings moved there from the top bar.
- What's new after an update is short: each change in a few words, newest first; All the notes shows them in full.

## [1.0.0] - 2026-12-16

### Added

- A playground for confetti: a live preview on top and every setting of the Konfetti library underneath.
- Several confettis in one design, all playing together. Each Fire adds a new round on top of the confetti still
  falling, so you can stack bursts.
- Tap anywhere on the preview and the design bursts from that spot, like confettijs.org. Full screen does the same
  across the whole screen, with Fire all and Clear.
- Dials for the direction and spread, sliders for speed, slowing down, size, weight, timing and spin, and
  dropdowns for the starting spot, presets and colour palettes.
- Start from a point or along a line; burst or stream; squares, circles and strips; your own colours.
- Eight presets: Explosion, Corner bursts, Parade, Rain, Fountain, Fireworks, Snow and Sprinkles (the confettijs.org look).
- Export as Kotlin code (a `List<Party>` ready for `KonfettiView`) or as JSON: copy it or share it as a file.
- Save designs on the phone, and import them again from a file or the clipboard.
- Settings: Light, Dark or System theme, colours from the wallpaper, Material expressive, vibration strength.
- The apps list and updates from GitHub, like the owner's other apps.
