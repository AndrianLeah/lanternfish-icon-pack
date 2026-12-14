"""Builds the landing page into _site/ (or the folder given with --out), for GitHub Pages.

site/index.html, site/style.css and site/app.js are templates: the page gets every icon of svg/ as a symbol, its name,
packages and category from packages.json, the category chips and sections and the hero's mosaic; the stylesheet gets the
cookie shape. The stylesheet and the script are written under names that carry a hash of their content, so a new
deploy never runs with an old copy from the browser's cache. The page uses relative paths only: Pages serves it under
/lanternfish-icon-pack/.
"""
import argparse
import hashlib
import html
import json
import math
import shutil
import sys
import unicodedata
import xml.etree.ElementTree as ET
from pathlib import Path
from string import Template

sys.path.insert(0, str(Path(__file__).resolve().parent))
from build_drawables import load_packages  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
REPO = "https://github.com/AndrianLeah/lanternfish-icon-pack"
SITE_URL = "https://andrianleah.github.io/lanternfish-icon-pack/"
REQUEST = f"{REPO}/issues/new?template=icon-request.yml"
FONT = "inter-4.001.woff"
CATEGORIES = ["Video", "Players and servers", "Music", "Games", "Tools"]
# The hero's mosaic, as in design/landing.figcraft: icon, shape, and whether it sits on the strong (primary) tone.
MOSAIC = [("netflix", "circle", False), ("spotify", "cookie", True), ("youtube", "squircle", False),
          ("kodi", "squircle", False), ("prime_video", "circle", False), ("steam_link", "circle", True),
          ("twitch", "cookie", True), ("disney_plus", "squircle", False), ("plex", "cookie", False)]
SVG_NS = "{http://www.w3.org/2000/svg}"
CHECK = '<svg class="ui" viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12.5 9.8 17.2 19 7.5"/></svg>'


def slug(category: str) -> str:
    return category.lower().replace(" ", "-")


def fold(text: str) -> str:
    """Lower case without accents, as the page's script folds what is typed."""
    return "".join(c for c in unicodedata.normalize("NFD", text) if not unicodedata.combining(c)).lower()


def icon_path(svg_text: str) -> tuple:
    """The icon's one path: its data and its fill rule ("" for the default)."""
    paths = list(ET.fromstring(svg_text).iter(f"{SVG_NS}path"))
    if len(paths) != 1:
        raise SystemExit(f"an icon needs exactly one <path>, found {len(paths)}")
    return paths[0].get("d"), paths[0].get("fill-rule", "")


def load_icons(svg_dir: Path, packages_json: Path) -> list:
    """Every icon of svg_dir with its name, packages and category, sorted by name."""
    svgs = {p.stem: p for p in sorted(Path(svg_dir).glob("*.svg"))}
    packages = load_packages(Path(packages_json), set(svgs))
    icons = {}
    for pkg in sorted(packages):
        entry = packages[pkg]
        category = entry.get("category")
        if category not in CATEGORIES:
            raise SystemExit(f"{packages_json}: {pkg} needs a \"category\", one of {', '.join(CATEGORIES)} (found {category!r})")
        icon = icons.setdefault(entry["icon"], {"icon": entry["icon"], "name": entry["name"], "category": category, "packages": []})
        if icon["category"] != category:
            raise SystemExit(f"{packages_json}: {pkg} puts {entry['icon']} in {category}, another package in {icon['category']}")
        icon["packages"].append(pkg)
    for icon in icons.values():
        icon["d"], icon["rule"] = icon_path(svgs[icon["icon"]].read_text(encoding="utf-8"))
    return sorted(icons.values(), key=lambda i: fold(i["name"]))


def by_category(icons: list) -> dict:
    return {c: [i for i in icons if i["category"] == c] for c in CATEGORIES}


def symbol(icon: dict) -> str:
    rule = f' fill-rule="{icon["rule"]}"' if icon["rule"] else ""
    return f'<symbol id="i-{icon["icon"]}" viewBox="0 0 24 24"><path d="{html.escape(icon["d"])}"{rule}/></symbol>'


def use(name: str) -> str:
    return f'<svg class="glyph" aria-hidden="true"><use href="#i-{name}"/></svg>'


def tile(icon: dict) -> str:
    search = html.escape(" ".join([fold(icon["name"])] + icon["packages"]))
    return (f'<li class="tile" data-category="{slug(icon["category"])}" data-search="{search}">'
            f'<span class="badge" title="{html.escape(", ".join(icon["packages"]))}">{use(icon["icon"])}</span><span class="name">{html.escape(icon["name"])}</span></li>')


def chip(key: str, label: str, count: int, pressed: bool) -> str:
    return (f'<button class="chip" type="button" data-category="{key}" aria-pressed="{str(pressed).lower()}">{CHECK}'
            f'<span class="label">{html.escape(label)}</span> <span class="count">{count}</span></button>')


def section(category: str, icons: list) -> str:
    key = slug(category)
    tiles = "".join(tile(i) for i in icons)
    return (f'    <section class="category" data-category="{key}" aria-labelledby="h-{key}"><h2 id="h-{key}">{html.escape(category)} '
            f'<span class="count">{len(icons)}</span></h2><ul class="grid">{tiles}</ul></section>')


def cookie(size: float = 120, waves: int = 12, depth: float = 3.2, steps: int = 192) -> str:
    """A scalloped circle, Material 3 Expressive's "cookie", as path data for a size × size box."""
    r, c = size / 2 - depth, size / 2
    points = []
    for k in range(steps):
        t = 2 * math.pi * k / steps
        rad = r + depth * math.cos(waves * t)
        points.append(f"{c + rad * math.sin(t):.1f} {c - rad * math.cos(t):.1f}")
    return "M" + " L".join(points) + " Z"


def hashed(source: Path, out: Path, text: str) -> str:
    """Writes text as <stem>.<hash><suffix> in out and returns that name."""
    name = f"{source.stem}.{hashlib.sha256(text.encode('utf-8')).hexdigest()[:10]}{source.suffix}"
    (out / name).write_text(text, encoding="utf-8", newline="\n")
    return name


def favicon(icon: dict) -> str:
    return ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><style>path{fill:#7A5900}'
            '@media (prefers-color-scheme:dark){path{fill:#F2BF4E}}</style>'
            f'<path d="{html.escape(icon["d"])}"/></svg>\n')


def build(out: Path, root: Path = ROOT) -> None:
    site, out = root / "site", Path(out)
    icons = load_icons(root / "svg", root / "packages.json")
    groups = by_category(icons)
    preview = root / "docs/images/social-preview.webp"
    if not preview.is_file():
        raise SystemExit(f"{preview} is missing: the page's link preview")
    shutil.rmtree(out, ignore_errors=True)
    (out / "fonts").mkdir(parents=True)
    css = hashed(site / "style.css", out, Template((site / "style.css").read_text(encoding="utf-8")).substitute(cookie=cookie()))
    js = hashed(site / "app.js", out, (site / "app.js").read_text(encoding="utf-8"))
    chips = [chip("all", "All", len(icons), True)] + [chip(slug(c), c, len(groups[c]), False) for c in CATEGORIES]
    mosaic = "".join(f'<div class="cell {shape}{" strong" if strong else ""}">{use(name)}</div>' for name, shape, strong in MOSAIC)
    page = Template((site / "index.html").read_text(encoding="utf-8")).substitute(
        count=len(icons), site_url=SITE_URL, repo=REPO, request=html.escape(REQUEST), font=FONT, css=css, js=js,
        sprite="".join(symbol(i) for i in icons), chips="".join(chips), mosaic=mosaic,
        sections="\n".join(section(c, groups[c]) for c in CATEGORIES))
    (out / "index.html").write_text(page, encoding="utf-8", newline="\n")
    (out / "favicon.svg").write_text(favicon(next(i for i in icons if i["icon"] == "lanternfish")), encoding="utf-8", newline="\n")
    for name in (FONT, "OFL.txt"):
        shutil.copyfile(site / "fonts" / name, out / "fonts" / name)
    shutil.copyfile(preview, out / "social-preview.webp")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--out", type=Path, default=ROOT / "_site", help="where to write the site (default: _site)")
    build(parser.parse_args().out)
