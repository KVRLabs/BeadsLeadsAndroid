"""Builds the website into _site: python3 site/build.py

The store texts come from store/listing and the policies from site/privacy, so each is written once.
"""
import hashlib
import html
import re
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "_site"
# Each store, its logo in site/icons and the game's page there, once it is published: until then it is listed as coming soon
STORES = {
    "HUAWEI AppGallery": ("appgallery", "https://appgallery.huawei.com/app/C120296817"),
    "Google Play": ("googleplay", ""),
}
# The latest GitHub release's APK: every release also carries it as BeadsLeads.apk, so this link never goes stale
APK = "https://github.com/KVRLabs/BeadsLeadsAndroid/releases/latest/download/BeadsLeads.apk"

TEXT = {
    "en": dict(name="English", dir="ltr", home="Home", privacy="Privacy policy", soon="Available soon on", get="Get it on {store}", apk="Download APK", about="Android 8.0 or newer · English, French and Arabic", shots="Screenshots", video="Watch the video", prev="Previous screenshot", next="Next screenshot", by="Made by KVR Lab"),
    "fr": dict(name="Français", dir="ltr", home="Accueil", privacy="Politique de confidentialité", soon="Bientôt disponible sur", get="Disponible sur {store}", apk="Télécharger l'APK", about="Android 8.0 ou plus · anglais, français et arabe", shots="Captures d'écran", video="Voir la vidéo", prev="Capture précédente", next="Capture suivante", by="Créé par KVR Lab"),
    "ar": dict(name="العربية", dir="rtl", home="الرئيسية", privacy="سياسة الخصوصية", soon="متوفرة قريبًا على", get="حمّلها من {store}", apk="تنزيل ملف APK", about="Android 8.0 أو أحدث · بالعربية والفرنسية والإنجليزية", shots="صور من اللعبة", video="شاهد الفيديو", prev="الصورة السابقة", next="الصورة التالية", by="من KVR Lab"),
}


def icon(name: str) -> str:
    """A store's logo, from Simple Icons (CC0), in the text's colour"""
    path = re.search(r'<path d="([^"]+)"', (ROOT / "site/icons" / f"{name}.svg").read_text()).group(1)
    return f'<svg class="logo" viewBox="0 0 24 24" aria-hidden="true"><path fill="currentColor" d="{path}"/></svg>'


def folder(lang: str, page: str) -> str:
    return ("" if lang == "en" else f"{lang}/") + page


def versioned(page: str) -> str:
    """Each asset's link carries a hash of its content, so a browser fetches it again as soon as it changes"""
    def link(m: re.Match) -> str:
        return f'{m[0]}?v={hashlib.sha1((OUT / "assets" / m[1]).read_bytes()).hexdigest()[:8]}'
    return re.sub(r'(?<=assets/)([^"?]+)', link, page)


def layout(lang: str, page: str, title: str, description: str, body: str) -> None:
    t = TEXT[lang]
    path = folder(lang, page)
    up = "../" * path.count("/") or "./"
    languages = "".join(
        f'<a href="{up}{folder(k, page)}" lang="{k}" hreflang="{k}"{" aria-current=page" if k == lang else ""}>{v["name"]}</a>'
        for k, v in TEXT.items()
    )
    alternates = "".join(f'<link rel="alternate" hreflang="{k}" href="{up}{folder(k, page)}">' for k in TEXT)
    link = f'<a href="{up}{folder(lang, "")}">{t["home"]}</a>' if page else f'<a href="{up}{folder(lang, "privacy/")}">{t["privacy"]}</a>'
    (OUT / path).mkdir(parents=True, exist_ok=True)
    (OUT / path / "index.html").write_text(versioned(f"""<!DOCTYPE html>
<html lang="{lang}" dir="{t["dir"]}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{html.escape(title)}</title>
<meta name="description" content="{html.escape(description)}">
<meta name="theme-color" content="#FFC765">
<link rel="icon" href="{up}assets/icon.png">
{alternates}
<link rel="stylesheet" href="{up}assets/style.css">
</head>
<body>
<nav>{languages}</nav>
{body.replace("{up}", up)}
<footer><img src="{up}assets/kvr-lab.svg" alt="" width="40" height="40"><span>{t["by"]}</span>{link}</footer>
<script>
// The screenshots move along by themselves, one at a time, and the arrows move them by hand
const strip = document.querySelector(".shots");
if (strip) {{
  const calm = matchMedia("(prefers-reduced-motion: reduce)").matches, rtl = document.dir == "rtl";
  const [prev, next] = document.querySelectorAll(".carousel .arrow");
  const step = () => strip.firstElementChild.offsetWidth + 16;
  const atEnd = () => Math.abs(strip.scrollLeft) + strip.clientWidth >= strip.scrollWidth - 4;
  const atStart = () => Math.abs(strip.scrollLeft) <= 4;
  const move = n => n > 0 && atEnd() || n < 0 && atStart() ? strip.scrollTo({{ left: n > 0 ? 0 : (rtl ? -1 : 1) * strip.scrollWidth, behavior: calm ? "auto" : "smooth" }}) : strip.scrollBy({{ left: n * step() * (rtl ? -1 : 1), behavior: calm ? "auto" : "smooth" }});
  const fits = () => prev.hidden = next.hidden = strip.scrollWidth <= strip.clientWidth + 4;
  addEventListener("resize", fits); addEventListener("load", fits); fits();
  let held = false;
  prev.onclick = () => move(-1); next.onclick = () => move(1);
  const carousel = strip.parentElement;
  ["pointerenter", "focusin", "touchstart"].forEach(e => carousel.addEventListener(e, () => held = true, {{ passive: true }}));
  ["pointerleave", "focusout"].forEach(e => carousel.addEventListener(e, () => held = false));
  if (!calm) setInterval(() => !held && !document.hidden && !next.hidden && move(1), 3500);
}}
</script>
<script>
// Sections rise into view, and each click pops a few beads in the game's colours
if (!matchMedia("(prefers-reduced-motion: reduce)").matches) {{
  const seen = new IntersectionObserver(es => es.forEach(e => e.isIntersecting && (e.target.classList.add("shown"), seen.unobserve(e.target))), {{ threshold: .12 }});
  document.querySelectorAll("main > *").forEach(el => (el.classList.add("reveal"), seen.observe(el)));
  const colours = ["#2F6BFF", "#FF4B4B", "#FFCF2E", "#5CCF55", "#FF5FA2"];
  addEventListener("pointerdown", e => {{
    for (let i = 0; i < 6; i++) {{
      const b = document.createElement("i"), a = i / 6 * 6.283 + Math.random();
      b.className = "pop";
      b.style.cssText = `left:${{e.clientX}}px;top:${{e.clientY}}px;background:${{colours[i % 5]}};--x:${{Math.cos(a) * 40}}px;--y:${{Math.sin(a) * 40}}px`;
      b.onanimationend = () => b.remove();
      document.body.append(b);
    }}
  }});
}}
</script>
</body>
</html>
"""), encoding="utf-8")


def described(text: str) -> str:
    """The store text as HTML: the opening line, then a heading and its text in each part. The last line is in the footer."""
    intro, *sections = text.strip().split("\n\n")
    out = [f'<p class="lead">{html.escape(intro)}</p><div class="cards">']
    for section in sections[:-1]:
        heading, *lines = section.split("\n")
        points = [f"<li>{html.escape(line[2:])}</li>" for line in lines if line.startswith("• ")]
        rest = "".join(f"<p>{html.escape(line)}</p>" for line in lines if not line.startswith("• "))
        out.append(f"<section><h2>{html.escape(heading)}</h2>{rest}{'<ul>' + ''.join(points) + '</ul>' if points else ''}</section>")
    return "".join(out) + "</div>"


def main() -> None:
    shutil.rmtree(OUT, ignore_errors=True)
    assets = OUT / "assets"
    assets.mkdir(parents=True)
    for source, name in {
        "site/style.css": "style.css",
        "store/icon/icon-216.png": "icon.png",
        "store/logo/beadsleads-logo.svg": "logo.svg",
        "store/kvr-labs/kvr-labs-mark.svg": "kvr-lab.svg",
        "store/banner/banner-1024x500.png": "banner.png",
        "store/video/promotion-1600x1200.mp4": "video.mp4",
        "app/src/main/res/font/fredoka.ttf": "fredoka.ttf",
        "app/src/main/res/font/baloo_arabic.ttf": "baloo_arabic.ttf",
        "licenses/Fredoka-OFL.txt": "Fredoka-OFL.txt",
        "licenses/BalooBhaijaan2-OFL.txt": "BalooBhaijaan2-OFL.txt",
    }.items():
        shutil.copy(ROOT / source, assets / name)

    for lang, t in TEXT.items():
        listing = ROOT / "store/listing" / lang
        short = (listing / "short.txt").read_text(encoding="utf-8").strip()
        shots = sorted((ROOT / "store/screenshots" / lang).glob("*.png"))
        (assets / lang).mkdir()
        for shot in shots:
            shutil.copy(shot, assets / lang / shot.name)
        pictures = "".join(f'<img src="{{up}}assets/{lang}/{s.name}" alt="" width="1080" height="1920" loading="lazy">' for s in shots)
        # The stores first, where updates come by themselves; the APK beside them for everyone else
        stores = "".join(f'<a class="button" href="{html.escape(url)}">{icon(logo)}<span>{t["get"].format(store=name)}</span></a>' for name, (logo, url) in STORES.items() if url)
        soon = "".join(f'<li dir="ltr">{icon(logo)}<span>{name}</span></li>' for name, (logo, url) in STORES.items() if not url)
        download = f'<div class="get">{stores}<a class="button{" other" if stores else ""}" href="{APK}">{icon("android")}<span>{t["apk"]}</span></a></div><p class="about">{t["about"]}</p>'
        if soon:
            download += f'<div class="soon"><p>{t["soon"]}</p><ul>{soon}</ul></div>'
        layout(lang, "", "BeadsLeads", short, f"""<header><h1><img src="{{up}}assets/logo.svg" alt="BeadsLeads" width="400" height="312"></h1><p class="tagline">{html.escape(short)}</p>{download}</header>
<main>
<h2 class="title">{t["shots"]}</h2><div class="carousel"><button class="arrow prev" type="button" aria-label="{t["prev"]}" hidden><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 5l-7 7 7 7" fill="none" stroke="currentColor" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"/></svg></button><div class="shots" tabindex="0" role="region" aria-label="{t["shots"]}">{pictures}</div><button class="arrow next" type="button" aria-label="{t["next"]}" hidden><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 5l-7 7 7 7" fill="none" stroke="currentColor" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"/></svg></button></div>
<article>{described((listing / "description.txt").read_text(encoding="utf-8"))}</article>
<h2 class="title">{t["video"]}</h2><video controls preload="none" poster="{{up}}assets/banner.png" src="{{up}}assets/video.mp4" aria-label="{t["video"]}"></video>
</main>""")
        policy = (ROOT / "site/privacy" / f"{lang}.html").read_text(encoding="utf-8")
        layout(lang, "privacy/", f'{t["privacy"]} · BeadsLeads', t["privacy"], f'<main class="policy"><a href="{{up}}{folder(lang, "")}"><img class="small" src="{{up}}assets/logo.svg" alt="BeadsLeads" width="400" height="312"></a><article>{policy}</article></main>')


if __name__ == "__main__":
    main()
