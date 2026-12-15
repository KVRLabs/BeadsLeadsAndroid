# BeadsLeads

A quick strategy board game for Android: three beads each, get them in a line before the other player does.
This is the native rewrite, in Kotlin and Jetpack Compose, of the [Unity game](https://github.com/KvRae/Beads-Leads).

## The game

- Place your three beads on the board, then slide them along the lines. Beads can't jump.
- Three in a row, column or diagonal wins. The same position three times is a draw.
- Play the CPU on three levels, or a friend on the same phone.
- Optional move timer, hints against the CPU, stats and win streaks, two bead palettes and two backgrounds.
- Works offline. No account, no permissions, nothing collected.

## The code

| Module | What's in it |
|---|---|
| `:game` | Rules, solver and CPU. Plain Kotlin with no Android code. |
| `:app` | Compose UI, `GameViewModel` (turns, timer, CPU pacing), DataStore, sounds. |

The game has only about 6,800 positions, so `Solver` works them all out once and the CPU reads the answer.
With perfect play the first player wins by taking the centre. Hard plays the solved game; Normal and Easy make mistakes.

```bash
./gradlew :app:installDebug                      # build and install
./gradlew :game:test :app:testDebugUnitTest      # tests
./gradlew :app:assembleRelease                   # minified, unsigned
```

Needs JDK 21. Android 8.0 (API 26) and up.

## Credits

Fonts: Chewy by Sideshow, under the [Apache License 2.0](licenses/Chewy-LICENSE.txt); Fredoka, under the [SIL Open Font License](licenses/Fredoka-OFL.txt).
