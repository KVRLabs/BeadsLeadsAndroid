<img src="docs/logo.svg" alt="Beads Leads 2" width="320">

# BeadsLeads

[![Download on HUAWEI AppGallery](https://img.shields.io/badge/HUAWEI_AppGallery-Download-C7000B?style=for-the-badge&logo=huawei&logoColor=white)](https://appgallery.huawei.com/app/C120296817)
![Google Play: coming soon](https://img.shields.io/badge/Google_Play-Coming_soon-5F6368?style=for-the-badge&logo=googleplay&logoColor=white)

[![Android build](https://img.shields.io/github/actions/workflow/status/KVRLabs/BeadsLeadsAndroid/android.yml?branch=develop&label=build)](https://github.com/KVRLabs/BeadsLeadsAndroid/actions/workflows/android.yml)
[![Latest release](https://img.shields.io/github/v/release/KVRLabs/BeadsLeadsAndroid?label=release)](https://github.com/KVRLabs/BeadsLeadsAndroid/releases/latest)
[![License: Apache 2.0](https://img.shields.io/badge/license-Apache_2.0-blue)](LICENSE)
![Android 8.0 and up](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)

A quick strategy board game for Android: three beads each, get them in a line before the other player does.
This is the native rewrite, in Kotlin and Jetpack Compose, of the [Unity game](https://github.com/KvRae/Beads-Leads).

**Get it on [HUAWEI AppGallery](https://appgallery.huawei.com/app/C120296817)**, or download the APK from the
[latest release](https://github.com/KVRLabs/BeadsLeadsAndroid/releases/latest). Google Play is coming soon.

<p align="center">
<img src="store/screenshots/en/1-game.png" alt="Line up three to win" width="260">
<img src="store/screenshots/en/2-arcade.png" alt="Arcade: three powers" width="260">
<img src="store/screenshots/en/3-puzzles.png" alt="A new puzzle every day" width="260">
<img src="store/screenshots/en/4-learn.png" alt="Learn by playing" width="260">
<img src="store/screenshots/en/5-looks.png" alt="Play a friend, your way" width="260">
<img src="store/screenshots/en/6-achievements.png" alt="Unlock achievements" width="260">
</p>

## The game

- Place your three beads on the board, then slide them along the lines. Beads can't jump.
- Three in a row, column or diagonal wins. The same position three times is a draw.
- Play the bot on three levels, or a friend on the same phone.
- Single games, or a match to 3 or 5 wins. Two players can enter their names.
- A daily puzzle: win in 2 to 5 moves against the best defense, and keep your days in a row going. The puzzles are found on the phone, in the solved game.
- All 71 puzzles in a list by difficulty, with a star for each one solved without a mistake.
- Nine achievements, each unlocking a bead palette, a board or a background.
- A shop: six animated looks (beads, boards and backgrounds), unlocked by a few ads in the store builds and by
  challenges in the GitHub build. A few ads also unlock an achievement's look sooner.
- Optional: a fair start, with the center closed to the first bead, which makes perfect play a draw. Marks on the beads, to tell them apart without colors.
- Share a win or a puzzle as a picture, with the phone's share menu.
- A countdown for each turn (10, 20 or 30 seconds, or off) that ticks at the end, undo and hints every few turns, stats and win streaks, ten bead palettes, eight boards and eight backgrounds.
- Leave a game and continue it later, even after closing the app.
- Review a finished game move by move, with the mistakes marked and the better move shown.
- Learn by playing: a seven-step tutorial on the real board, with a lesson for each power.
- In English, French and Arabic (right to left), switched in Settings.
- Works offline, with no account. The GitHub build has no ads and collects nothing; the store builds show ads, which
  the player mostly chooses: see [A build for each store](#a-build-for-each-store).

## The code

Clean Architecture in three modules. Dependencies point at `:domain`, which knows nothing of the others.

| Module | What's in it |
|---|---|
| `:domain` | Rules, solver and CPU, the settings and stats models, repository interfaces, use cases. Plain Kotlin with no Android code. |
| `:data` | The repositories, kept in DataStore. |
| `:app` | Compose UI and ViewModels in `presentation`, and `di/AppContainer`, which puts the layers together. |

The presentation is MVI. Each feature (`app`, `menu`, `game`, `tutorial`, `puzzle`) has a contract with its `State` and `Intent`, and its
`Effect` if it has any. Screens draw the state and send intents; only the ViewModel changes the state.
`App` passes on what one feature asks of another, such as the menu starting a game.

The game has only about 6,800 positions, so `Solver` works them all out once and the CPU reads the answer.
With perfect play the first player wins by taking the centre. Hard plays the solved game; Normal and Easy make mistakes.

```bash
./gradlew :app:installGithubDebug                                              # build and install
./gradlew :domain:test :data:testDebugUnitTest :app:testGithubDebugUnitTest   # tests
./gradlew :app:assembleGithubRelease                                           # minified, signed when keystore.properties is there
```

Needs JDK 21. Android 8.0 (API 26) and up.

## A build for each store

Each store gets its own build, a product flavor in `app/build.gradle.kts`, with its own ads and purchases and no
other store's:

| Flavor | Where it goes | Ads and "Remove ads" |
| --- | --- | --- |
| `play` | Google Play | AdMob, with Google's consent form, and Play Billing |
| `appgallery` | AppGallery | Huawei Ads Kit, ads that aren't personalized, and Huawei's IAP |
| `github` | GitHub releases and the website | none |

What a store brings is in `src/<flavor>/.../di/ThisStore.kt`, and its libraries under `<flavor>Implementation`. The
game only knows `Ads` and `Purchases` in `:domain`: rewarded ads end the wait for an undo or a hint, and an ad
between games comes rarely (`AdPacing`). In the shop, a few ads unlock a look: the animated ones only that way, the
others sooner than their achievement would (`Shop.kt`). The GitHub build's debug build plays pretend ads, and a debug
build without the store's product (below) pretends to sell "Remove ads", to try each place.

Debug builds of `play` and `appgallery` show the networks' test ads. Release builds need the real ad units, as Gradle
properties (in `~/.gradle/gradle.properties`) or environment variables; without them a release build shows no ads:

| Name | What it is |
| --- | --- |
| `ADMOB_APP_ID` | AdMob's app, `ca-app-pub-…~…` |
| `ADMOB_REWARDED`, `ADMOB_INTERSTITIAL` | AdMob's two ad units, `ca-app-pub-…/…` |
| `HUAWEI_REWARDED`, `HUAWEI_INTERSTITIAL` | Huawei's two ad slots |
| `PLAY_REMOVE_ADS` | The ID of "Remove ads" in Play Console, a one-time product |
| `HUAWEI_REMOVE_ADS` | The ID of "Remove ads" in AppGallery Connect, a non-consumable product |
| `RATING_PROMPT` | `true` turns on the store's card to rate the game, in any build type |

With `RATING_PROMPT=true`, a win against the bot can bring up Google Play's in-app review or AppGallery's in-app
comments: not before 5 wins, at most 3 times, 60 days apart (`RatingPacing`). The store decides whether its card
really shows, and only for an install that came from it. The GitHub build never asks.

The release workflow builds `githubRelease` for the GitHub release and `appgalleryRelease` for AppGallery, with
Huawei's ad slots and "Remove ads" from the repository's variables `HUAWEI_REWARDED`, `HUAWEI_INTERSTITIAL` and
`HUAWEI_REMOVE_ADS`. A build without the last one shows ads but doesn't sell "Remove ads".

## The website

The game's website is on its own branch, `store-website`, with the instructions to build it.

## Artwork

No bitmaps: the backgrounds, the board and the beads are drawn in code (`components/Scenery.kt`), and the logo and
icon are vectors. The sounds are short synthesized tones.

The store screenshots in `store/screenshots` are the app's real screens on cards with their captions, in the three
languages. They're made again by two commands: see [store/screenshots/README.md](store/screenshots/README.md).

## Credits

Fonts, under the SIL Open Font License: [Fredoka](licenses/Fredoka-OFL.txt), and
[Baloo Bhaijaan 2](licenses/BalooBhaijaan2-OFL.txt) for Arabic, cut down to the characters the game uses.

## License

Copyright 2022-2026 Karam Mannai (KvRae), KVR Lab.

The code and artwork are under the [Apache License 2.0](LICENSE), except for what is listed below. You can use and change them, also
in your own apps, as long as you give credit: keep the copyright notices, include the license and the [NOTICE](NOTICE) file with
what you share, and say which files you changed. A line such as "Based on BeadsLeads by KVR Lab" in your app is welcome too.

Not under this license:

- The names BeadsLeads and KVR Lab, their logos, the app icon, and the store pictures and videos (on the `store-website` branch). Please use your own for your version.
- The fonts, which have their own license (see above).
