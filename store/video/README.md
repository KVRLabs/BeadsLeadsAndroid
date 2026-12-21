# Store videos

`promotion-1600x1200.mp4` is the video on the website and the AppGallery promotional video, and
`introduction-720x1280.mp4` is AppGallery's introduction video: upright and longer, it shows how to play first. Each
scene is a real
screen of the app, played out frame by frame, in a phone next to its caption. There is no music: the sound is the
game's own effects, timed to the moves, with a whoosh for each scene and a pop for each caption.

To make them again, after the screens or the scenes change:

```
./gradlew :app:testDebugUnitTest --tests '*StoreVideo*' -PstoreVideo --rerun   # the clips, into raw/
python3 store/video/make.py                                                   # both videos, or name one
```

- The clips (the games, their moves and how long each is held) are in
  `app/src/testDebug/kotlin/com/kvrae/beadsleads/store/StoreVideo.kt`. They're drawn on the JVM with Robolectric, so no
  phone or emulator is needed.
- The captions, colours, order of the scenes and the sound are in `make.py`. It needs Pillow and ffmpeg.
