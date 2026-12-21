"""The store screenshots: each screen from raw/ on a card with its caption, at 1080 x 1920, in en, fr and ar.

  ./gradlew :app:testDebugUnitTest --tests '*StoreShots*' -PstoreShots --rerun   # the screens, into raw/
  python3 store/screenshots/make.py                                             # the cards, next to raw/

Cards are HTML drawn by headless Chrome (google-chrome or chromium on the PATH), with the game's own fonts.
Needs Pillow (pip install pillow).
"""
import html
import shutil
import subprocess
import tempfile
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
FONTS = ROOT / "app/src/main/res/font"
W, H = 1080, 1920

# Each screen: its colours (light, dark), whether it's new in this version, a tilt, and a part shown up close
SHOTS = {
    "1-game": dict(colors=("#ffc94a", "#ff7a3d"), tilt=-3),
    "2-arcade": dict(colors=("#7ee06b", "#17966b"), tilt=3, new=True, zoom=(250, 1455, 580, 200)),
    "3-puzzles": dict(colors=("#6cc0ff", "#2459d6"), tilt=-3, new=True),
    "4-learn": dict(colors=("#ffe066", "#ff9a3c"), tilt=3),
    "5-looks": dict(colors=("#8d7bff", "#2a1b72"), tilt=-3),
    "6-achievements": dict(colors=("#ff8a8a", "#d6336c"), tilt=3, new=True),
}

TEXT = {
    "en": dict(dir="ltr", font="Fredoka", new="NEW", shots={
        "1-game": ("Line up three to win", "Place your beads, then slide them"),
        "2-arcade": ("Arcade: three powers", "Jump, freeze or swap, once each"),
        "3-puzzles": ("A new puzzle every day", "And 71 more to collect stars on"),
        "4-learn": ("Learn by playing", "A short tutorial on the real board"),
        "5-looks": ("Play a friend, your way", "One phone, your names, your look"),
        "6-achievements": ("Unlock achievements", "Each one brings a new look"),
    }),
    "fr": dict(dir="ltr", font="Fredoka", new="NOUVEAU", shots={
        "1-game": ("Aligne trois pour gagner", "Pose tes perles, puis fais-les glisser"),
        "2-arcade": ("Arcade : trois pouvoirs", "Saute, gèle ou échange, une fois chacun"),
        "3-puzzles": ("Un puzzle chaque jour", "Et 71 autres pour gagner des étoiles"),
        "4-learn": ("Apprends en jouant", "Un court tutoriel sur le vrai plateau"),
        "5-looks": ("Joue avec un ami", "Un téléphone, vos noms, votre style"),
        "6-achievements": ("Débloque des succès", "Chacun apporte un nouveau style"),
    }),
    "ar": dict(dir="rtl", font="Baloo", new="جديد", shots={
        "1-game": ("رتّب ثلاثًا لتفوز", "ضع خرزاتك ثم حرّكها على الخطوط"),
        "2-arcade": ("أركيد: ثلاث قدرات", "اقفز أو جمّد أو بدّل، مرة لكلٍّ منها"),
        "3-puzzles": ("لغز جديد كل يوم", "و71 لغزًا آخر لجمع النجوم"),
        "4-learn": ("تعلّم وأنت تلعب", "درس قصير على اللوح نفسه"),
        "5-looks": ("العب مع صديق", "هاتف واحد، بأسمائكما وبمظهركما"),
        "6-achievements": ("اربح الإنجازات", "كل إنجاز يفتح مظهرًا جديدًا"),
    }),
}

# Glossy beads floating around the phone: x, y, size (px), colour, blur for the far ones
BEADS = [
    (70, 560, 120, "#3d7bff", 0), (950, 470, 90, "#ff4d4d", 0), (980, 1280, 140, "#ffcf2e", 3),
    (40, 1500, 80, "#ff4d4d", 2), (880, 1790, 110, "#3d7bff", 0), (160, 1840, 70, "#ffcf2e", 4),
]

INK = "#3b2314"


def bead(x, y, size, color, blur):
    return (f'<i class="bead" style="left:{x - size // 2}px;top:{y - size // 2}px;width:{size}px;height:{size}px;'
            f'--c:{color};filter:blur({blur}px)"></i>')


def card(lang, name, raw):
    t, s = TEXT[lang], SHOTS[name]
    title, sub = t["shots"][name]
    light, dark = s["colors"]
    tilt = s["tilt"]
    phone_w = 690
    scale = phone_w / W
    phone_h = round(H * scale)
    zoom = ""
    if "zoom" in s:
        x, y, w, h = s["zoom"]
        z = 1.45
        zoom = (f'<div class="zoom" style="width:{w * z:.0f}px;height:{h * z:.0f}px;background-image:url({raw.as_uri()});'
                f'background-size:{W * z:.0f}px {H * z:.0f}px;background-position:-{x * z:.0f}px -{y * z:.0f}px"></div>')
    new = f'<div class="new">{html.escape(t["new"])}</div>' if s.get("new") else ""
    beads = "".join(bead(*b) for b in BEADS)
    return f"""<!DOCTYPE html><html lang="{lang}" dir="{t['dir']}"><meta charset="utf-8"><style>
@font-face {{ font-family: Fredoka; src: url({(FONTS / 'fredoka.ttf').as_uri()}); font-weight: 300 700; }}
@font-face {{ font-family: Baloo; src: url({(FONTS / 'baloo_arabic.ttf').as_uri()}); font-weight: 400 800; }}
* {{ box-sizing: border-box; margin: 0; }}
html, body {{ width: {W}px; height: {H}px; overflow: hidden; }}
body {{ position: relative; font-family: {t['font']}, Fredoka, sans-serif; color: {INK};
  background:
    radial-gradient(120% 70% at 50% 34%, transparent 55%, rgba(0,0,0,.18)),
    repeating-conic-gradient(from 0deg at 50% 30%, rgba(255,255,255,.16) 0 9deg, rgba(255,255,255,0) 9deg 18deg),
    linear-gradient(170deg, {light}, {dark}); }}
.bead {{ position: absolute; border-radius: 50%; border: 6px solid {INK};
  background: radial-gradient(circle at 34% 30%, #fff 0 9%, color-mix(in srgb, var(--c), #fff 40%) 10%, var(--c) 48%, color-mix(in srgb, var(--c), #000 25%) 100%);
  box-shadow: 0 10px 0 rgba(59,35,20,.35); }}
header {{ position: absolute; top: 96px; left: 60px; right: 60px; text-align: center; }}
h1 {{ font-size: 108px; line-height: 1.02; font-weight: 700; color: #fff; letter-spacing: .01em;
  -webkit-text-stroke: 16px {INK}; paint-order: stroke fill; text-shadow: 0 12px 0 {INK}; text-wrap: balance; }}
p {{ display: inline-block; margin-top: 34px; padding: 16px 38px; max-width: 920px; border: 6px solid {INK};
  border-radius: 999px; background: #fff7e6; box-shadow: 0 9px 0 {INK}; white-space: nowrap; font-size: {'40' if len(sub) <= 40 else '36'}px; font-weight: 600; line-height: 1.25; }}
.stage {{ position: absolute; left: 50%; top: 560px; width: {phone_w}px; height: {phone_h}px; transform: translateX(-50%) rotate({tilt}deg); }}
.phone {{ position: absolute; inset: -22px; border-radius: 86px; background: #1e140d; border: 10px solid {INK};
  box-shadow: 0 26px 0 rgba(59,35,20,.55), 0 60px 90px rgba(0,0,0,.35); }}
.phone::after {{ content: ""; position: absolute; top: 22px; left: 50%; width: 120px; height: 14px; margin-left: -60px; border-radius: 99px; background: #000; }}
.screen {{ position: absolute; inset: 0; border-radius: 64px; overflow: hidden; background: url({raw.as_uri()}) center / cover; }}
.screen::after {{ content: ""; position: absolute; inset: 0; background: linear-gradient(115deg, rgba(255,255,255,.22), rgba(255,255,255,0) 38%); }}
.new {{ position: absolute; top: -70px; inset-inline-end: -64px; width: 190px; height: 190px; display: grid; place-items: center;
  border-radius: 50%; border: 8px solid {INK}; background: radial-gradient(circle at 35% 30%, #fff3a0, #ffcf2e 55%, #f5a300);
  box-shadow: 0 10px 0 {INK}; transform: rotate({-tilt * 4}deg); font-size: {'56' if len(t['new']) < 6 else '33'}px; font-weight: 700; color: #fff;
  -webkit-text-stroke: 10px {INK}; paint-order: stroke fill; }}
.zoom {{ position: absolute; left: 50%; bottom: -70px; transform: translateX(-50%) rotate({-tilt}deg); border-radius: 46px; border: 9px solid {INK};
  box-shadow: 0 14px 0 {INK}, 0 30px 50px rgba(0,0,0,.3); background-color: #fff7e6; background-repeat: no-repeat; }}
</style><body>{beads}
<header><h1>{html.escape(title)}</h1><p>{html.escape(sub)}</p></header>
<div class="stage"><div class="phone"></div><div class="screen"></div>{zoom}{new}</div>
</body></html>"""


def chrome():
    for name in ("google-chrome", "chromium", "chromium-browser"):
        if path := shutil.which(name):
            return path
    raise SystemExit("Needs google-chrome or chromium on the PATH")


def main():
    browser = chrome()
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        for lang in TEXT:
            out = HERE / lang
            out.mkdir(exist_ok=True)
            for old in out.glob("*.png"):
                old.unlink()
            for name in SHOTS:
                raw = HERE / "raw" / lang / f"{name}.png"
                if not raw.exists():
                    raise SystemExit(f"No {raw}: render the screens first, see the top of this file")
                page = tmp / f"{lang}-{name}.html"
                page.write_text(card(lang, name, raw), encoding="utf-8")
                subprocess.run(
                    [browser, "--headless=new", "--disable-gpu", "--no-sandbox", "--hide-scrollbars", "--allow-file-access-from-files",
                     f"--user-data-dir={tmp / 'profile'}", f"--window-size={W},{H}", "--force-device-scale-factor=1",
                     "--virtual-time-budget=3000", f"--screenshot={out / (name + '.png')}", page.as_uri()],
                    check=True, capture_output=True,
                )
                # Chrome writes big files: the same pixels, smaller
                shot = out / f"{name}.png"
                Image.open(shot).convert("RGB").save(shot, optimize=True)
                print(shot)


if __name__ == "__main__":
    main()
