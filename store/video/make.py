"""The store videos, 30 frames a second:

  promotion-1600x1200.mp4     the website's video and AppGallery's promotional video
  introduction-720x1280.mp4   AppGallery's introduction video, upright and longer: how to play, then everything else

  ./gradlew :app:testDebugUnitTest --tests '*StoreVideo*' -PstoreVideo --rerun   # the app's clips, into raw/
  python3 store/video/make.py [promotion|introduction]                          # the videos, next to raw/

Each scene is a clip of the real app from raw/ in a phone, with its caption, on a turning sunburst. There is no music:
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

from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
RAW = HERE / "raw"
SOUNDS = ROOT / "app/src/main/res/raw"
FONTS = ROOT / "app/src/main/res/font"
FPS = 30
RATE = 48000
INK = (59, 35, 20)

# Top and bottom of each scene's background
COLORS = dict(
    orange=("#ffcb75", "#fe8959"), red=("#fea5a5", "#e64e58"), green=("#7cd7a9", "#2d9971"),
    blue=("#88ccff", "#3b81df"), teal=("#86e6dc", "#1f93a8"), purple=("#7b72e2", "#2a2d78"),
    pink=("#ffa8cf", "#d2407f"), navy=("#39487c", "#091028"),
)

# Each video: its size, and its scenes in order. A scene is a clip (or a row of clips) from raw/, its caption, its
# background, and a badge for what's new in this version.
VIDEOS = {
    "promotion": dict(size=(1600, 1200), scenes=[
        dict(clips=["game"], text="Three beads.\nOne line.", color="orange"),
        dict(clips=["bot"], text="Outsmart\nthe bot", color="red"),
        dict(clips=["arcade"], text="Jump, freeze\nor swap", color="green", new="Arcade"),
        dict(clips=["puzzles"], text="A new puzzle\nevery day", color="blue", new="New"),
        dict(clips=["learn"], text="Learn\nby playing", color="teal"),
        dict(clips=["looks-1", "looks-2", "looks-3"], text="Make it yours", color="purple"),
        dict(clips=["achievements"], text="Unlock\nachievements", color="pink", new="New"),
    ]),
    "introduction": dict(size=(720, 1280), scenes=[
        dict(clips=["place"], text="Place your three beads", color="orange"),
        dict(clips=["slide"], text="Slide to line up three", color="blue"),
        dict(clips=["learn"], text="Learn by playing", color="teal"),
        dict(clips=["bot"], text="Take on the bot", color="red"),
        dict(clips=["hint"], text="Stuck? Ask for a hint", color="purple"),
        dict(clips=["clock"], text="Beat the clock", color="orange"),
        dict(clips=["arcade"], text="Jump, freeze or swap", color="green", new="Arcade"),
        dict(clips=["puzzles"], text="A new puzzle every day", color="blue", new="New"),
        dict(clips=["achievements"], text="Unlock achievements", color="pink", new="New"),
        dict(clips=["looks"], text="Pick your own look", color="purple"),
        dict(clips=["menu-en", "menu-fr", "menu-ar"], text=[("English · Français · ", "fredoka"), ("العربية", "baloo_arabic")], color="teal"),
    ]),
}
INTRO, OUTRO = 2.0, 4.0
BLEND = 0.4  # seconds for one background to turn into the next
EXIT = 0.35  # seconds for a phone to leave at the end of its scene


def font(size, name="fredoka"):
    f = ImageFont.truetype(str(FONTS / f"{name}.ttf"), size)
    if name == "fredoka":
        f.set_variation_by_axes([700, 100])
    else:
        f.set_variation_by_axes([700])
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


def pop(t, start, length=0.4):
    """The scale of something popping in at [start]"""
    p = clamp((t - start) / length)
    return 0 if p <= 0 else ease_out_back(p, 2.2)


# Pictures

def caption(text, size):
    """White letters with a thick dark edge and a soft shadow. [text] is a string, or (text, font) parts in a row."""
    parts = [(text, "fredoka")] if isinstance(text, str) else text
    stroke = max(6, size // 8)
    pieces = []
    for part, name in parts:
        f = font(size, name)
        probe = ImageDraw.Draw(Image.new("L", (1, 1)))
        box = probe.multiline_textbbox((0, 0), part, font=f, align="center", spacing=6, stroke_width=stroke)
        w, h = round(box[2] - box[0]), round(box[3] - box[1])
        pieces.append((part, f, box, w, h))
    pad = stroke + 10
    width = sum(p[3] for p in pieces) + pad * 2
    height = max(p[4] for p in pieces) + pad * 2 + 10
    img = Image.new("RGBA", (width, height))
    shadow = Image.new("RGBA", (width, height))
    x = pad
    for part, f, box, w, h in pieces:
        at = (x - box[0], pad + (height - pad * 2 - 10 - h) / 2 - box[1])
        ImageDraw.Draw(shadow).multiline_text((at[0], at[1] + size / 12), part, font=f, fill=(*INK, 150), align="center", spacing=6, stroke_width=stroke, stroke_fill=(*INK, 150))
        x += w
    img.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(size / 20)))
    x = pad
    for part, f, box, w, h in pieces:
        at = (x - box[0], pad + (height - pad * 2 - 10 - h) / 2 - box[1])
        ImageDraw.Draw(img).multiline_text(at, part, font=f, fill="white", align="center", spacing=6, stroke_width=stroke, stroke_fill=INK)
        x += w
    return img


def badge(text, size):
    f = font(size)
    probe = ImageDraw.Draw(Image.new("L", (1, 1)))
    box = probe.textbbox((0, 0), text.upper(), font=f)
    px, py, edge = size * 0.7, size * 0.4, max(3, size // 8)
    w, h = round(box[2] - box[0] + px * 2), round(box[3] - box[1] + py * 2)
    img = Image.new("RGBA", (w + 20, h + 26))
    draw = ImageDraw.Draw(img)
    draw.rounded_rectangle((10, 18, w + 10, h + 18), h // 2, fill=INK)
    draw.rounded_rectangle((10, 10, w + 10, h + 10), h // 2, fill="#ffd23f", outline=INK, width=edge)
    draw.text((10 + px - box[0], 10 + py - box[1]), text.upper(), font=f, fill=INK)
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


def fit(img, width):
    return img.resize((width, round(width * img.height / img.width)), Image.LANCZOS)


class Backdrop:
    """Light rays turning slowly on each scene's colours, darker towards the edges"""

    RAYS = 14

    def __init__(self, size, center):
        self.w, self.h = size
        self.center = center
        self.base = {name: self.gradient(*pair) for name, pair in COLORS.items()}
        self.light = {name: Image.blend(g, Image.new("RGB", size, "white"), 0.13) for name, g in self.base.items()}
        w, h = size
        self.vignette = Image.radial_gradient("L").resize((w * 2, h * 2)).crop((w // 2, h // 2, w * 3 // 2, h * 3 // 2)).point(lambda v: int(v * 0.45))
        self.black = Image.new("RGB", size, "black")

    def gradient(self, top, bottom):
        column = Image.new("RGB", (1, self.h))
        a, b = rgb(top), rgb(bottom)
        for y in range(self.h):
            t = y / (self.h - 1)
            column.putpixel((0, y), tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)))
        return column.resize((self.w, self.h))

    def rays(self, t):
        """Drawn twice as large, then smoothed down"""
        big = Image.new("L", (self.w * 2, self.h * 2), 0)
        draw = ImageDraw.Draw(big)
        cx, cy, r = self.center[0] * 2, self.center[1] * 2, 4000
        turn = math.radians(t * 5)
        step = math.pi / self.RAYS
        for i in range(self.RAYS):
            a = turn + i * 2 * step
            draw.polygon([(cx, cy), (cx + r * math.cos(a), cy + r * math.sin(a)), (cx + r * math.cos(a + step), cy + r * math.sin(a + step))], fill=255)
        return big.resize((self.w, self.h), Image.BILINEAR)

    def at(self, t, color, before=None, blend=1.0):
        mask = self.rays(t)
        frame = Image.composite(self.light[color], self.base[color], mask)
        if before and blend < 1:
            frame = Image.blend(Image.composite(self.light[before], self.base[before], mask), frame, blend)
        return Image.composite(self.black, frame, self.vignette)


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
        ImageDraw.Draw(shell).rounded_rectangle((30, 50, 30 + fw, 50 + fh), radius, fill=(*INK, 110))
        shell = shell.filter(ImageFilter.GaussianBlur(14))
        ImageDraw.Draw(shell).rounded_rectangle((30, 30, 30 + fw, 30 + fh), radius, fill=INK)
        self.shell = shell

    def draw(self, frame, screen, center):
        x = round(center[0] - self.shell.width / 2)
        y = round(center[1] - (self.h + self.border * 2) / 2 - 30)
        frame.paste(self.shell, (x, y), self.shell)
        frame.paste(screen.resize((self.w, self.h), Image.LANCZOS), (x + 30 + self.border, y + 30 + self.border), self.mask)


# Each video's layout: where the caption, the badge and the phones go

class Wide:
    """The caption on the left, the phone on the right; a row of phones under the caption"""
    backdrop_center = (800, 600)

    def __init__(self):
        self.one, self.row = Phone(1060), Phone(880)
        self.intro_logo_width, self.outro = 820, dict(logo=(660, 360), tagline=(80, 760), mark=(190, 640, 1000), wordmark=(300, 930, 1000))

    def caption(self, scene):
        return caption(scene["text"], 104 if len(scene["clips"]) > 1 else 128)

    def badge(self, scene):
        return badge(scene["new"], 54)

    def caption_at(self, scene, cap, has_badge):
        return (800, 105) if len(scene["clips"]) > 1 else (480, 600 + (40 if has_badge else 0))

    def badge_at(self, scene, cap, at):
        return (at[0], at[1] - cap.height / 2 - 10)

    def phones(self, scene):
        n = len(scene["clips"])
        if n == 1:
            return self.one, [(1200, 600)]
        return self.row, [(800 + (k - (n - 1) / 2) * 500, 690) for k in range(n)]


class Tall:
    """The caption on top, the phone under it; a row of smaller phones in the middle"""
    backdrop_center = (360, 640)

    def __init__(self):
        self.one, self.row = Phone(1060, border=10, radius=40), Phone(480, border=7, radius=24)
        self.intro_logo_width, self.outro = 560, dict(logo=(520, 400), tagline=(56, 720), mark=(140, 250, 980), wordmark=(230, 450, 980))

    def caption(self, scene):
        return caption(scene["text"], 46 if len(scene["clips"]) > 1 else 54)

    def badge(self, scene):
        return badge(scene["new"], 26)

    def caption_at(self, scene, cap, has_badge):
        return (360, (106 if has_badge else 80) if len(scene["clips"]) == 1 else 430)

    def badge_at(self, scene, cap, at):
        return (at[0] - cap.width / 2 + 30, at[1] - 56)

    def phones(self, scene):
        n = len(scene["clips"])
        if n == 1:
            return self.one, [(360, 712)]
        return self.row, [(360 + (k - (n - 1) / 2) * 236, 760) for k in range(n)]


# Clips

def frames_of(clip):
    """The first frame is drawn before the screen is, so it's left out"""
    return sorted((RAW / clip).glob("*.png"))[1:]


def cues_of(clip):
    for line in (RAW / clip / "cues.txt").read_text().split("\n"):
        if line.strip():
            frame, name = line.split()
            yield max(0, int(frame) - 1), name


# Sound

def read_wav(path):
    with wave.open(str(path)) as w:
        assert w.getsampwidth() == 2 and w.getnchannels() == 1, path
        rate, data = w.getframerate(), array.array("h", w.readframes(w.getnframes()))
    out = []
    for i in range(int(len(data) * RATE / rate)):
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
        low += (0.04 + 0.5 * env) * (rnd.uniform(-1, 1) - low)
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
            out[start + i] += (math.sin(2 * math.pi * freq * t) + 0.3 * math.sin(4 * math.pi * freq * t)) * math.exp(-t * 4.5) * 0.35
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


EFFECTS = {"Click": "click", "Drop": "drop", "Jump": "jump", "Freeze": "freeze", "Swap": "swap", "GameOver": "game_over", "Fail": "fail",
           "Tick": "tick", "TickLast": "tick_last", "TimeUp": "time_up"}


# A video

def make(name):
    spec = VIDEOS[name]
    (w, h), scenes = spec["size"], spec["scenes"]
    out = HERE / f"{name}-{w}x{h}.mp4"
    missing = sorted({c for s in scenes for c in s["clips"] if not (RAW / c).is_dir()})
    if missing:
        sys.exit(f"No frames for {', '.join(missing)} in {RAW}: render them first, see the top of this file")
    layout = Tall() if h > w else Wide()
    backdrop = Backdrop((w, h), layout.backdrop_center)
    clip_frames = {c: frames_of(c) for s in scenes for c in s["clips"]}

    # Where each scene starts and how long it lasts: as long as its longest clip
    timeline, t = [], INTRO
    for scene in scenes:
        length = max(len(clip_frames[c]) for c in scene["clips"]) / FPS
        timeline.append((t, length, scene))
        t += length
    end = t
    total = end + OUTRO
    count = round(total * FPS)

    # The sound, laid out in advance
    effects = {p.stem: read_wav(p) for p in SOUNDS.glob("*.wav")}
    swoosh, blip = whoosh(), pop_sound()
    track = [0.0] * (int(total * RATE) + RATE)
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
                    continue  # one fanfare for a row of phones
                mix(track, effects[EFFECTS[cue]], start + frame / FPS, 0.8)
    mix(track, swoosh, end - 0.12, 0.45)
    mix(track, blip, end + 0.25, 0.55)
    mix(track, pop_sound(640), end + 0.7, 0.45)
    mix(track, chime(), end + 1.1, 0.7)

    captions = [layout.caption(s) for s in scenes]
    badges = [layout.badge(s) if s.get("new") else None for s in scenes]
    logo = Image.open(ROOT / "store/logo/beadsleads-logo.png").convert("RGBA")
    intro_logo = fit(logo, layout.intro_logo_width)
    o = layout.outro
    outro_logo = fit(logo, o["logo"][0])
    tagline = caption("Play it your way", o["tagline"][0])
    mark = fit(Image.open(ROOT / "store/kvr-labs/kvr-labs-mark.png").convert("RGBA"), o["mark"][0])
    wordmark = fit(Image.open(ROOT / "store/kvr-labs/kvr-labs-wordmark.png").convert("RGBA"), o["wordmark"][0])

    with tempfile.TemporaryDirectory() as tmp:
        audio = Path(tmp) / "sound.wav"
        write_wav(track, audio)
        ffmpeg = subprocess.Popen([
            "ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{w}x{h}", "-r", str(FPS), "-i", "-",
            "-i", str(audio), "-map", "0:v", "-map", "1:a", "-shortest",
            "-c:v", "libx264", "-preset", "slow", "-crf", "21", "-pix_fmt", "yuv420p", "-profile:v", "high",
            "-c:a", "aac", "-b:a", "160k", "-movflags", "+faststart", str(out),
        ], stdin=subprocess.PIPE)

        for n in range(count):
            t = n / FPS
            if t < INTRO:
                frame = backdrop.at(t, "orange")
                leave = clamp((t - (INTRO - 0.3)) / 0.3)
                breathe = 1 + 0.02 * math.sin(t * 4)
                place(frame, intro_logo, (w / 2, h / 2 - h * 0.75 * ease_in(leave)), pop(t, 0.1, 0.5) * breathe)
            elif t < end:
                i = max(k for k, (s, _, _) in enumerate(timeline) if s <= t)
                start, length, scene = timeline[i]
                local = t - start
                before = scenes[i - 1]["color"] if i else "orange"
                frame = backdrop.at(t, scene["color"], before, clamp(local / BLEND))
                leave = ease_in(clamp((local - (length - EXIT)) / EXIT))
                f = n - round(start * FPS)
                phone, spots = layout.phones(scene)
                for k, (clip, spot) in enumerate(zip(scene["clips"], spots)):
                    frames = clip_frames[clip]
                    screen = Image.open(frames[min(f, len(frames) - 1)]).convert("RGB")
                    rise = ease_out_back(clamp((local - 0.1 * k) / 0.5), 1.2)
                    phone.draw(frame, screen, (spot[0], spot[1] + (1 - rise) * h * 1.1 + leave * h * 1.1))
                at = layout.caption_at(scene, captions[i], badges[i] is not None)
                place(frame, captions[i], at, pop(t, start + 0.1) * (1 - 0.3 * leave), 1 - leave)
                if badges[i]:
                    place(frame, badges[i], layout.badge_at(scene, captions[i], at), pop(t, start + 0.3), 1 - leave)
            else:
                local = t - end
                frame = backdrop.at(t, "navy", scenes[-1]["color"], clamp(local / BLEND))
                place(frame, outro_logo, (w / 2, o["logo"][1]), pop(t, end + 0.25, 0.5))
                place(frame, tagline, (w / 2, o["tagline"][1]), pop(t, end + 0.7))
                fade = clamp((local - 1.1) / 0.4)
                slide = (1 - ease_out_back(fade, 1.2)) * 60
                place(frame, mark, (o["mark"][1], o["mark"][2] + slide), 1, fade)
                place(frame, wordmark, (o["wordmark"][1], o["wordmark"][2] + slide), 1, fade)
            ffmpeg.stdin.write(frame.tobytes())
            if n % 60 == 0:
                print(f"{name}: {n}/{count}", end="\r", flush=True)
        ffmpeg.stdin.close()
        if ffmpeg.wait():
            sys.exit("ffmpeg failed")
    print(f"{out.relative_to(ROOT)}: {total:.1f} s")


if __name__ == "__main__":
    for video in sys.argv[1:] or VIDEOS:
        make(video)
