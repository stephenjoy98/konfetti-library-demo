# Confetti Lab

An Android app to try out confetti made with the [Konfetti](https://github.com/DanielMartinus/Konfetti) library,
tune it exactly the way you want with dials, sliders and dropdowns, and export it as code.

## Features

- **Live preview.** Every change fires the confetti again (turn Live off to fire by hand).
- **Layered confetti.** A design holds several confettis that play together, and each Fire adds a round on top of
  the one still falling, so bursts stack instead of restarting.
- **Tap to fire, like [confettijs.org](https://confettijs.org).** Tap anywhere on the preview and the design bursts
  from there; go full screen to tap all over the screen. Every tap adds more.
- **Every setting.** Where it starts (a point or a line, with ready-made spots), direction and spread on dials,
  speed range, slowing down, burst or stream, how many, for how long, delay, how long each piece lasts, fade out,
  shapes (squares, circles, strips), size, weight, colours (palettes or your own) and spin (speed, variety, flat
  turn, flip).
- **Presets:** Explosion, Corner bursts, Parade, Rain, Fountain, Fireworks, Snow, Sprinkles.
- **Export:** Kotlin (`fun myConfetti(): List<Party>`, paste it next to `KonfettiView(parties = myConfetti())`) or
  JSON. Copy it or share it as a file.
- **Saved designs:** keep your designs, delete them, import a JSON file or paste one from the clipboard.
- Light, Dark or System theme, colours from your wallpaper, Material 3 Expressive, a different vibration for each kind of action.
- **Dock**: a floating dock at the bottom, the same in all my apps: Editor · Settings.
- **Settings**: one short page of sections, each with a page of its own, in the same order in all my apps: Look and feel,
  Picture frames, Localization, Updates, About.
- **Localization**: six ways to write dates, and one switch to have the same in all my apps on the phone.
- **Picture frames**: tries the picture picker my other apps use. Pinch and drag a drawing or a picture of your own in a
  square, a circle or a rectangle, with lines to centre it, and see what comes out.
- **Winter**: from December to February snow falls over the pages and piles up slowly on the cards. It follows the
  phone's tilt, and slides and tumbles off past 60° (Settings → Look and feel → Winter turns it off or on).

## Privacy

Confetti Lab has no account and no analytics. Your designs stay on your phone unless you export or share them.
A picture you pick for Picture frames is only shown: it isn't saved or sent anywhere.
Your choices under Localization can be read by other apps on the phone, so that mine can have the same. They hold nothing else.
It only goes online to check GitHub for app updates and to load the list of the owner's other apps.

## Install

Download `confetti-lab-X.Y.Z.apk` from [Releases](https://github.com/stephenjoy98/konfetti-library-demo/releases)
and open it (allow installs from your browser). Stable releases are marked Latest; every push to `main` also
publishes a beta. Android 8.0 or newer.

## Build

```
git clone --recurse-submodules https://github.com/stephenjoy98/konfetti-library-demo.git
cd konfetti-library-demo
./gradlew assembleDebug testDebugUnitTest
```

Needs JDK 17 and the Android SDK (compileSdk 36). The shared theme and parts come from the
[app-common](https://github.com/stephenjoy98/app-common) submodule. Layout of the code:
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). House rules: [CONTRIBUTING.md](CONTRIBUTING.md).

## Licence

GPL-3.0-or-later (see [LICENSE](LICENSE) and [NOTICE](NOTICE)). Konfetti is ISC; others are listed in
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
