"""The promotional video for the website and the stores: promotion-1600x1200.mp4, 1600 x 1200 at 30 frames a second.

  ./gradlew :app:testDebugUnitTest --tests '*StoreVideo*' -PstoreVideo --rerun   # the app's clips, into raw/
  python3 store/video/make.py                                                   # the video, next to raw/

Each scene is a clip of the real app from raw/ in a phone, next to its caption, on a turning sunburst. There is no music:
the sound is the game's own effects (app/src/main/res/raw) on the frames the clips name in their cues.txt, with a
whoosh for each new scene and a pop for each caption, made here.

Needs Pillow (pip install pillow) and ffmpeg on the PATH.
"""
import array
import math
import random
import subprocess
import sys
import tempfile
import wave
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
RAW = HERE / "raw"
SOUNDS = ROOT / "app/src/main/res/raw"
FONT = ROOT / "app/src/main/res/font/fredoka.ttf"
OUT = HERE / "promotion-1600x1200.mp4"

W, H, FPS = 1600, 1200, 30
RATE = 48000
INK = (59, 35, 20)

# Top and bottom of each scene's background
COLORS = dict(
    orange=("#ffcb75", "#fe8959"), red=("#fea5a5", "#e64e58"), green=("#7cd7a9", "#2d9971"),
    blue=("#88ccff", "#3b81df"), teal=("#86e6dc", "#1f93a8"), purple=("#7b72e2", "#2a2d78"),
    pink=("#ffa8cf", "#d2407f"), navy=("#39487c", "#091028"),
)

# The scenes in order: the clip (or clips) from raw/, the caption, its background, and whether it's new in this version
SCENES = [
    dict(clips=["game"], text="Three beads.\nOne line.", color="orange"),
    dict(clips=["bot"], text="Outsmart\nthe bot", color="red"),
    dict(clips=["arcade"], text="Jump, freeze\nor swap", color="green", new="Arcade"),
    dict(clips=["puzzles"], text="A new puzzle\nevery day", color="blue", new="New"),
    dict(clips=["learn"], text="Learn\nby playing", color="teal"),
    dict(clips=["looks-1", "looks-2", "looks-3"], text="Make it yours", color="purple"),
    dict(clips=["achievements"], text="Unlock\nachievements", color="pink", new="New"),
]
INTRO, OUTRO = 2.0, 4.0
BLEND = 0.4  # seconds for one background to turn into the next
EXIT = 0.35  # seconds for a phone to leave at the end of its scene


def font(size):
    f = ImageFont.truetype(str(FONT), size)
    f.set_variation_by_axes([700, 100])
    return f


def rgb(hex_):
    return tuple(int(hex_[i:i + 2], 16) for i in (1, 3, 5))


def ease_out_back(t, s=1.7):
    t -= 1
    return t * t * ((s + 1) * t + s) + 1


def ease_in(t):
    return t * t * t


def clamp(t):
    return max(0.0, min(1.0, t))


# Backgrounds

def gradient(top, bottom):
    column = Image.new("RGB", (1, H))
    a, b = rgb(top), rgb(bottom)
    for y in range(H):
        t = y / (H - 1)
        column.putpixel((0, y), tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)))
    return column.resize((W, H))


GRADIENTS = {name: gradient(*pair) for name, pair in COLORS.items()}
LIGHT = {name: Image.blend(g, Image.new("RGB", (W, H), "white"), 0.13) for name, g in GRADIENTS.items()}
VIGNETTE = Image.radial_gradient("L").resize((W * 2, H * 2)).crop((W // 2, H // 2, W * 3 // 2, H * 3 // 2)).point(lambda v: int(v * 0.45))
BLACK = Image.new("RGB", (W, H), "black")
RAYS, CENTER = 14, (800, 600)


def rays(t):
    """The light rays, turning slowly: drawn twice as large, then smoothed down"""
    big = Image.new("L", (W * 2, H * 2), 0)
    draw = ImageDraw.Draw(big)
    cx, cy, r = CENTER[0] * 2, CENTER[1] * 2, 4000
    turn = math.radians(t * 5)
    step = math.pi / RAYS
    for i in range(RAYS):
        a = turn + i * 2 * step
        draw.polygon([(cx, cy), (cx + r * math.cos(a), cy + r * math.sin(a)), (cx + r * math.cos(a + step), cy + r * math.sin(a + step))], fill=255)
    return big.resize((W, H), Image.BILINEAR)


def background(t, color, before=None, blend=1.0):
    mask = rays(t)
    frame = Image.composite(LIGHT[color], GRADIENTS[color], mask)
    if before and blend < 1:
        frame = Image.blend(Image.composite(LIGHT[before], GRADIENTS[before], mask), frame, blend)
    return Image.composite(BLACK, frame, VIGNETTE)


# Captions and badges

def caption(text, size=128):
    f = font(size)
    probe = ImageDraw.Draw(Image.new("L", (1, 1)))
    box = probe.multiline_textbbox((0, 0), text, font=f, align="center", spacing=6, stroke_width=16)
    w, h = round(box[2] - box[0]) + 40, round(box[3] - box[1]) + 60
    img = Image.new("RGBA", (w, h))
    shadow = Image.new("RGBA", (w, h))
    at = (20 - box[0], 20 - box[1])
    ImageDraw.Draw(shadow).multiline_text((at[0], at[1] + 10), text, font=f, fill=(*INK, 150), align="center", spacing=6, stroke_width=16, stroke_fill=(*INK, 150))
    img.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(6)))
    ImageDraw.Draw(img).multiline_text(at, text, font=f, fill="white", align="center", spacing=6, stroke_width=16, stroke_fill=INK)
    return img


def badge(text):
    f = font(54)
    probe = ImageDraw.Draw(Image.new("L", (1, 1)))
    box = probe.textbbox((0, 0), text.upper(), font=f)
    w, h = round(box[2] - box[0]) + 76, round(box[3] - box[1]) + 44
    img = Image.new("RGBA", (w + 20, h + 26))
    draw = ImageDraw.Draw(img)
    draw.rounded_rectangle((10, 18, w + 10, h + 18), h // 2, fill=INK)
    draw.rounded_rectangle((10, 10, w + 10, h + 10), h // 2, fill="#ffd23f", outline=INK, width=7)
    draw.text((10 + 38 - box[0], 10 + 22 - box[1]), text.upper(), font=f, fill=INK)
    return img.rotate(6, Image.BICUBIC, expand=True)


def place(frame, img, center, scale=1.0, alpha=1.0):
    if scale <= 0.01 or alpha <= 0:
        return
    if abs(scale - 1) > 0.001:
        img = img.resize((max(1, round(img.width * scale)), max(1, round(img.height * scale))), Image.BICUBIC)
    if alpha < 1:
        img = img.copy()
        img.putalpha(img.getchannel("A").point(lambda v: int(v * alpha)))
    frame.paste(img, (round(center[0] - img.width / 2), round(center[1] - img.height / 2)), img)


def pop(t, start, length=0.4):
    """The scale of something popping in at [start]"""
    p = clamp((t - start) / length)
    return 0 if p <= 0 else ease_out_back(p, 2.2)


# Phones

class Phone:
    """The app's screen in a thin dark frame with rounded corners and a shadow"""

    def __init__(self, height, border=12, radius=46):
        self.h = height
        self.w = round(height * 720 / 1520)
        self.border = border
        mask = Image.new("L", (self.w * 2, self.h * 2), 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, self.w * 2 - 1, self.h * 2 - 1), (radius - border) * 2, fill=255)
        self.mask = mask.resize((self.w, self.h), Image.LANCZOS)
        fw, fh = self.w + border * 2, self.h + border * 2
        shell = Image.new("RGBA", (fw + 60, fh + 80))
        draw = ImageDraw.Draw(shell)
        draw.rounded_rectangle((30, 50, 30 + fw, 50 + fh), radius, fill=(*INK, 110))
        shell = shell.filter(ImageFilter.GaussianBlur(14))
        ImageDraw.Draw(shell).rounded_rectangle((30, 30, 30 + fw, 30 + fh), radius, fill=INK)
        self.shell = shell

    def draw(self, frame, screen, center):
        x = round(center[0] - self.shell.width / 2)
        y = round(center[1] - (self.h + self.border * 2) / 2 - 30)
        frame.paste(self.shell, (x, y), self.shell)
        frame.paste(screen.resize((self.w, self.h), Image.LANCZOS), (x + 30 + self.border, y + 30 + self.border), self.mask)


def frames_of(clip):
    return sorted((RAW / clip).glob("*.png"))


def cues_of(clip):
    for line in (RAW / clip / "cues.txt").read_text().split("\n"):
        if line.strip():
            frame, name = line.split()
            yield int(frame), name


# Sound

def read_wav(path):
    with wave.open(str(path)) as w:
        assert w.getsampwidth() == 2 and w.getnchannels() == 1, path
        rate, data = w.getframerate(), array.array("h", w.readframes(w.getnframes()))
    out = []
    n = int(len(data) * RATE / rate)
    for i in range(n):
        x = i * rate / RATE
        j = int(x)
        a, b = data[min(j, len(data) - 1)], data[min(j + 1, len(data) - 1)]
        out.append((a + (b - a) * (x - j)) / 32768)
    return out


def whoosh():
    """Noise swelling and falling, brighter in the middle"""
    rnd = random.Random(7)
    n = int(RATE * 0.45)
    out, low = [], 0.0
    for i in range(n):
        t = i / n
        env = math.sin(math.pi * t) ** 2
        k = 0.04 + 0.5 * env
        low += k * (rnd.uniform(-1, 1) - low)
        out.append(low * env * 0.9)
    return out


def pop_sound(pitch=520):
    """A round, short blip that falls in pitch"""
    n = int(RATE * 0.12)
    out, phase = [], 0.0
    for i in range(n):
        t = i / n
        phase += 2 * math.pi * pitch * (1.6 - 0.8 * t) / RATE
        out.append(math.sin(phase) * (1 - t) ** 3)
    return out


def chime():
    """Four rising bell notes for the end"""
    out = [0.0] * int(RATE * 1.8)
    for k, freq in enumerate((523.25, 659.25, 783.99, 1046.5)):
        start = int(RATE * 0.09 * k)
        for i in range(int(RATE * 1.3)):
            t = i / RATE
            v = (math.sin(2 * math.pi * freq * t) + 0.3 * math.sin(4 * math.pi * freq * t)) * math.exp(-t * 4.5) * 0.35
            out[start + i] += v
    return out


def mix(track, sound, at, gain):
    start = int(at * RATE)
    for i, v in enumerate(sound):
        if 0 <= start + i < len(track):
            track[start + i] += v * gain


def write_wav(track, path):
    peak = max(1e-9, max(abs(v) for v in track))
    scale = min(1.0, 0.89 / peak)
    data = array.array("h", (int(max(-1, min(1, v * scale)) * 32767) for v in track for _ in (0, 1)))
    with wave.open(str(path), "wb") as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(data.tobytes())


# The video

def main():
    missing = [c for s in SCENES for c in s["clips"] if not frames_of(c)]
    if missing:
        sys.exit(f"No frames for {', '.join(missing)} in {RAW}: render them first, see the top of this file")

    effects = {p.stem: read_wav(p) for p in SOUNDS.glob("*.wav")}
    names = {"Click": "click", "Drop": "drop", "Jump": "jump", "Freeze": "freeze", "Swap": "swap", "GameOver": "game_over", "Fail": "fail"}
    swoosh, blip = whoosh(), pop_sound()

    # Where each scene starts and how long it lasts: as long as its longest clip
    timeline, t = [], INTRO
    for scene in SCENES:
        length = max(len(frames_of(c)) for c in scene["clips"]) / FPS
        timeline.append((t, length, scene))
        t += length
    total = t + OUTRO
    count = round(total * FPS)
    track = [0.0] * (int(total * RATE) + RATE)

    # The sound, laid out in advance
    mix(track, blip, 0.15, 0.55)
    mix(track, pop_sound(780), 0.32, 0.3)
    for start, length, scene in timeline:
        mix(track, swoosh, start - 0.12, 0.45)
        mix(track, blip, start + 0.12, 0.5)
        if scene.get("new"):
            mix(track, pop_sound(820), start + 0.32, 0.35)
        last = scene["clips"][-1]
        for clip in scene["clips"]:
            for frame, cue in cues_of(clip):
                if cue == "GameOver" and clip != last:
                    continue  # one fanfare for the three looks
                mix(track, effects[names[cue]], start + frame / FPS, 0.8)
    end = timeline[-1][0] + timeline[-1][1]
    mix(track, swoosh, end - 0.12, 0.45)
    mix(track, blip, end + 0.25, 0.55)
    mix(track, pop_sound(640), end + 0.7, 0.45)
    mix(track, chime(), end + 1.1, 0.7)

    captions = [caption(s["text"], 104 if s["text"] == "Make it yours" else 128) for s in SCENES]
    badges = [badge(s["new"]) if s.get("new") else None for s in SCENES]
    big, small = Phone(1060), Phone(880)
    logo = Image.open(ROOT / "store/logo/beadsleads-logo.png").convert("RGBA")
    intro_logo = logo.resize((820, round(820 * logo.height / logo.width)), Image.LANCZOS)
    outro_logo = logo.resize((660, round(660 * logo.height / logo.width)), Image.LANCZOS)
    tagline = caption("Play it your way", 80)
    mark = Image.open(ROOT / "store/kvr-labs/kvr-labs-mark.png").convert("RGBA").resize((190, 190), Image.LANCZOS)
    wordmark = Image.open(ROOT / "store/kvr-labs/kvr-labs-wordmark.png").convert("RGBA")
    wordmark = wordmark.resize((300, round(300 * wordmark.height / wordmark.width)), Image.LANCZOS)
    clip_frames = {c: frames_of(c) for s in SCENES for c in s["clips"]}

    with tempfile.TemporaryDirectory() as tmp:
        audio = Path(tmp) / "sound.wav"
        write_wav(track, audio)
        ffmpeg = subprocess.Popen([
            "ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-",
            "-i", str(audio), "-map", "0:v", "-map", "1:a", "-shortest",
            "-c:v", "libx264", "-preset", "slow", "-crf", "21", "-pix_fmt", "yuv420p", "-profile:v", "high",
            "-c:a", "aac", "-b:a", "160k", "-movflags", "+faststart", str(OUT),
        ], stdin=subprocess.PIPE)

        for n in range(count):
            t = n / FPS
            if t < INTRO:
                frame = background(t, "orange")
                leave = clamp((t - (INTRO - 0.3)) / 0.3)
                breathe = 1 + 0.02 * math.sin(t * 4)
                place(frame, intro_logo, (800, 600 - 900 * ease_in(leave)), pop(t, 0.1, 0.5) * breathe)
            elif t < end:
                i = max(k for k, (s, _, _) in enumerate(timeline) if s <= t)
                start, length, scene = timeline[i]
                local = t - start
                before = SCENES[i - 1]["color"] if i else "orange"
                frame = background(t, scene["color"], before, clamp(local / BLEND))
                leave = ease_in(clamp((local - (length - EXIT)) / EXIT))
                shown = 1 - leave
                f = n - round(start * FPS)
                if len(scene["clips"]) == 1:
                    place(frame, captions[i], (480, 600 + (40 if badges[i] else 0)), pop(t, start + 0.1) * (1 - 0.3 * leave), shown)
                    if badges[i]:
                        place(frame, badges[i], (480, 600 - captions[i].height / 2 - 10), pop(t, start + 0.3), shown)
                    screen = Image.open(clip_frames[scene["clips"][0]][min(f, len(clip_frames[scene["clips"][0]]) - 1)]).convert("RGB")
                    rise = ease_out_back(clamp(local / 0.5), 1.2)
                    big.draw(frame, screen, (1200, 600 + (1 - rise) * 1300 + leave * 1300))
                else:
                    place(frame, captions[i], (800, 105), pop(t, start + 0.1) * (1 - 0.3 * leave), shown)
                    for k, clip in enumerate(scene["clips"]):
                        frames = clip_frames[clip]
                        screen = Image.open(frames[min(f, len(frames) - 1)]).convert("RGB")
                        rise = ease_out_back(clamp((local - 0.1 * k) / 0.5), 1.2)
                        small.draw(frame, screen, (800 + (k - 1) * 500, 690 + (1 - rise) * 1300 + leave * 1300))
            else:
                local = t - end
                frame = background(t, "navy", SCENES[-1]["color"], clamp(local / BLEND))
                place(frame, outro_logo, (800, 360), pop(t, end + 0.25, 0.5))
                place(frame, tagline, (800, 760), pop(t, end + 0.7))
                fade = clamp((local - 1.1) / 0.4)
                slide = (1 - ease_out_back(fade, 1.2)) * 60
                place(frame, mark, (640, 1000 + slide), 1, fade)
                place(frame, wordmark, (930, 1000 + slide), 1, fade)
            ffmpeg.stdin.write(frame.tobytes())
            if n % 60 == 0:
                print(f"{n}/{count}", end="\r", flush=True)
        ffmpeg.stdin.close()
        if ffmpeg.wait():
            sys.exit("ffmpeg failed")
    print(f"{OUT.relative_to(ROOT)}: {total:.1f} s")


if __name__ == "__main__":
    main()
