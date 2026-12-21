"""The store screenshots: each screen from raw/ in a phone under its caption, at 1080 x 1920, in en, fr and ar.

  ./gradlew :app:testGithubDebugUnitTest --tests '*StoreShots*' -PstoreShots --rerun   # the screens, into raw/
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

# Each screen: its colours (light, dark), and whether it's new in this version
SHOTS = {
    "1-game": dict(colors=("#ffc94a", "#ff7a3d")),
    "2-arcade": dict(colors=("#7ee06b", "#17966b"), new=True),
    "3-puzzles": dict(colors=("#6cc0ff", "#2459d6"), new=True),
    "4-learn": dict(colors=("#3fd1c4", "#147a8f")),
    "5-looks": dict(colors=("#8d7bff", "#2a1b72")),
    "6-achievements": dict(colors=("#ff8a8a", "#d6336c"), new=True),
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

def card(lang, name, raw, index):
    """The App Store template's look: a white headline at the top, and a thin black phone with a notch, upright on
    every other card and tilted on the rest, running off the bottom edge"""
    t, s = TEXT[lang], SHOTS[name]
    title, sub = t["shots"][name]
    light, dark = s["colors"]
    upright = index % 2 == 0
    phone_w = 780 if upright else 760
    phone_h = round(H * phone_w / W)
    side = -1 if (index // 2) % 2 else 1
    place = (f"left:50%;top:640px;transform:translateX(-50%)" if upright
             else f"left:50%;top:600px;transform:translateX(-50%) rotate({side * 14}deg)")
    new = f'<div class="new">{html.escape(t["new"])}</div>' if s.get("new") else ""
    return f"""<!DOCTYPE html><html lang="{lang}" dir="{t['dir']}"><meta charset="utf-8"><style>
@font-face {{ font-family: Fredoka; src: url({(FONTS / 'fredoka.ttf').as_uri()}); font-weight: 300 700; }}
@font-face {{ font-family: Baloo; src: url({(FONTS / 'baloo_arabic.ttf').as_uri()}); font-weight: 400 800; }}
* {{ box-sizing: border-box; margin: 0; }}
html, body {{ width: {W}px; height: {H}px; overflow: hidden; }}
body {{ position: relative; font-family: {t['font']}, Fredoka, sans-serif; color: #fff;
  background: radial-gradient(90% 60% at 50% 75%, rgba(255,255,255,.28), transparent 70%), linear-gradient(165deg, {light}, {dark}); }}
header {{ position: absolute; top: 110px; left: 90px; right: 90px; text-align: start; }}
h1 {{ font-size: 112px; line-height: 1.04; font-weight: 700; letter-spacing: -.01em; text-shadow: 0 6px 24px rgba(0,0,0,.18); text-wrap: balance; }}
p {{ margin-top: 26px; font-size: 44px; font-weight: 500; line-height: 1.25; opacity: .92; }}
.stage {{ position: absolute; width: {phone_w}px; height: {phone_h}px; {place}; }}
.phone {{ position: absolute; inset: -26px; border-radius: 118px; background: #0d0d0f;
  box-shadow: inset 0 0 0 4px #3a3a3f, 0 50px 90px rgba(0,0,0,.35); }}
.phone::before {{ content: ""; position: absolute; top: 210px; right: -8px; width: 8px; height: 150px; border-radius: 0 6px 6px 0; background: #1a1a1d; }}
.screen {{ position: absolute; inset: 0; border-radius: 96px; overflow: hidden; background: url({raw.as_uri()}) center / cover; }}
.notch {{ position: absolute; top: -2px; left: 50%; width: 300px; height: 62px; margin-left: -150px; border-radius: 0 0 36px 36px; background: #0d0d0f; }}
.notch::after {{ content: ""; position: absolute; top: 18px; left: 50%; width: 90px; height: 12px; margin-left: -45px; border-radius: 99px; background: #26262b; }}
.new {{ display: inline-block; margin-bottom: 22px; padding: 8px 28px; border-radius: 99px; background: #fff; color: {dark};
  font-size: 38px; font-weight: 700; letter-spacing: .04em; box-shadow: 0 10px 30px rgba(0,0,0,.18); }}
</style><body>
<header>{new}<h1>{html.escape(title)}</h1><p>{html.escape(sub)}</p></header>
<div class="stage"><div class="phone"></div><div class="screen"></div><div class="notch"></div></div>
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
            for index, name in enumerate(SHOTS):
                raw = HERE / "raw" / lang / f"{name}.png"
                if not raw.exists():
                    raise SystemExit(f"No {raw}: render the screens first, see the top of this file")
                page = tmp / f"{lang}-{name}.html"
                page.write_text(card(lang, name, raw, index), encoding="utf-8")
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
