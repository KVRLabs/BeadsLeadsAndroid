# Store screenshots

Six cards, 1080 × 1920, in `en/`, `fr/` and `ar/`, for the stores and the website. Each one is a real screen of the
app, from `raw/`, on a card with its caption.

To make them again, after the screens or the captions change:

```
./gradlew :app:testGithubDebugUnitTest --tests '*StoreShots*' -PstoreShots --rerun   # the screens, into raw/
python3 store/screenshots/make.py                                             # the cards
```

- The screens and their states (positions on the board, puzzles solved, looks) are in
  `app/src/testDebug/kotlin/com/kvrae/beadsleads/store/StoreShots.kt`. They're drawn on the JVM with Robolectric, so no
  phone or emulator is needed.
- The captions, colours and which cards say "new" are in `make.py`. It needs Google Chrome or Chromium.
