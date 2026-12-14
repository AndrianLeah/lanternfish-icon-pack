"""Write preview.html: every icon at 30, 56 and 104 px on dark tiles, to review them as the TV shows them.

Run from the pack root: python -I tools/preview.py [folder ...]
It shows svg/ and, after it, each folder given, such as the launcher's design/icons. Open preview.html
in a browser: it needs no network. The 30 px glyph is the launcher's toolbar size, 56 px an app card at
rest and 104 px a focused one; the tiles use the launcher's dark surfaces. "Keyline" shows the 2-22 square.
"""
import html
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

SVG_NS = "{http://www.w3.org/2000/svg}"
ROOT = Path(__file__).resolve().parents[1]
# Glyph size -> (tile size, tile corner radius), as Lanternfish draws them.
TILES = {30: (56, 16), 56: (104, 52), 104: (200, 64)}

STYLE = """
body { margin: 0; padding: 32px; background: #000; color: #b4b4bc; font: 15px system-ui, sans-serif; }
header { display: flex; gap: 24px; align-items: baseline; }
h1 { margin: 0; font-size: 22px; color: #fff; }
h2 { margin: 32px 0 12px; font-size: 17px; color: #fff; }
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(420px, 1fr)); gap: 16px; }
.card { background: #121214; border-radius: 24px; padding: 16px; }
.tiles { display: flex; gap: 16px; align-items: flex-end; }
.tile { background: #26262a; display: flex; align-items: center; justify-content: center; }
.tile svg { color: #fff; overflow: visible; }
.name { margin-top: 10px; }
.error { color: #ff8a80; }
.keyline { display: none; fill: none; stroke: #4da3ff; stroke-opacity: .55; }
body:has(#keyline:checked) .keyline { display: inline; }
"""


def glyph(paths, size):
    """An inline SVG with only the path data and fill rules, so nothing else in the file can run."""
    shapes = "".join(f'<path d="{html.escape(d)}"{rule}/>' for d, rule in paths)
    return (
        f'<svg viewBox="0 0 24 24" width="{size}" height="{size}" fill="currentColor">{shapes}'
        f'<rect class="keyline" x="2" y="2" width="20" height="20" vector-effect="non-scaling-stroke"/></svg>'
    )


def card(svg: Path) -> str:
    name = html.escape(svg.stem)
    try:
        root = ET.parse(svg).getroot()
    except ET.ParseError as e:
        return f'<div class="card"><div class="error">{html.escape(str(e))}</div><div class="name">{name}</div></div>'
    root_rule = root.get("fill-rule")
    paths = []
    for path in root.iter(f"{SVG_NS}path"):
        rule = path.get("fill-rule") or root_rule
        paths.append((path.get("d", ""), f' fill-rule="{html.escape(rule)}"' if rule else ""))
    tiles = "".join(
        f'<div class="tile" style="width:{tile}px;height:{tile}px;border-radius:{radius}px">{glyph(paths, size)}</div>'
        for size, (tile, radius) in TILES.items()
    )
    return f'<div class="card"><div class="tiles">{tiles}</div><div class="name">{name}</div></div>'


def build_page(folders) -> str:
    """folders: (title, path) pairs, shown in order."""
    sections = []
    for title, folder in folders:
        svgs = sorted(Path(folder).glob("*.svg"))
        cards = "".join(card(svg) for svg in svgs)
        sections.append(f'<h2>{html.escape(title)}</h2><div class="grid">{cards}</div>')
    return (
        '<!DOCTYPE html><html lang="en"><head><meta charset="utf-8"><title>Icon preview</title>'
        f"<style>{STYLE}</style></head><body><header><h1>Icon preview</h1>"
        '<label><input type="checkbox" id="keyline"> Keyline 2–22</label></header>'
        f'{"".join(sections)}</body></html>\n'
    )


def main(out: Path, extra_folders) -> None:
    folders = [("svg", ROOT / "svg")]
    for folder in map(Path, extra_folders):
        if not folder.is_dir():
            raise SystemExit(f"{folder} is not a folder")
        folders.append(("/".join(folder.resolve().parts[-2:]), folder))
    Path(out).write_text(build_page(folders), encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main(ROOT / "preview.html", sys.argv[1:])
    print(ROOT / "preview.html")
