"""Turn svg/*.svg into Android VectorDrawables, an icon list and a copy of packages.json.

Run from the pack root: python -I tools/build_drawables.py RES_DIR ASSETS_DIR
"""
import json
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path
from xml.sax.saxutils import escape, quoteattr

SVG_NS = "http://www.w3.org/2000/svg"
ROOT = Path(__file__).resolve().parents[1]
PREFIX = "ic_set_"

VECTOR_OPEN = (
    '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
    '    android:width="24dp"\n'
    '    android:height="24dp"\n'
    '    android:viewportWidth="24"\n'
    '    android:viewportHeight="24">'
)


def svg_to_vector(svg_text: str) -> str:
    root = ET.fromstring(svg_text)
    view_box = root.get("viewBox", "").split()
    if view_box != ["0", "0", "24", "24"]:
        raise ValueError(f"viewBox must be 0 0 24 24, got {root.get('viewBox')!r}")
    paths = list(root.iter(f"{{{SVG_NS}}}path"))
    if not paths:
        raise ValueError("SVG has no path")
    root_evenodd = root.get("fill-rule") == "evenodd"
    lines = [VECTOR_OPEN]
    for path in paths:
        evenodd = root_evenodd or path.get("fill-rule") == "evenodd"
        fill_type = ' android:fillType="evenOdd"' if evenodd else ""
        lines.append(
            f'    <path android:fillColor="#FFFFFFFF"{fill_type} '
            f"android:pathData={quoteattr(path.get('d', ''))}/>"
        )
    lines.append("</vector>\n")
    return "\n".join(lines)


def main(svg_dir, res_dir, assets_dir, packages_json):
    svg_dir, res_dir, assets_dir = Path(svg_dir), Path(res_dir), Path(assets_dir)
    packages_json = Path(packages_json)
    svgs = sorted(svg_dir.glob("*.svg"))
    names = sorted(p.stem for p in svgs)

    packages = json.loads(packages_json.read_text(encoding="utf-8"))
    missing = sorted({v for v in packages.values() if v not in names})
    if missing:
        raise SystemExit(f"{packages_json} names icons with no SVG in {svg_dir}: {', '.join(missing)}")

    drawable_dir = res_dir / "drawable"
    values_dir = res_dir / "values"
    drawable_dir.mkdir(parents=True, exist_ok=True)
    values_dir.mkdir(parents=True, exist_ok=True)
    assets_dir.mkdir(parents=True, exist_ok=True)

    for svg in svgs:
        try:
            vector = svg_to_vector(svg.read_text(encoding="utf-8"))
        except ValueError as e:
            raise SystemExit(f"{svg}: {e}")
        (drawable_dir / f"{PREFIX}{svg.stem}.xml").write_text(vector, encoding="utf-8", newline="\n")

    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", '    <string-array name="icon_set_names">']
    lines += [f"        <item>{escape(n)}</item>" for n in names]
    lines += ["    </string-array>", '    <array name="icon_set_drawables">']
    lines += [f"        <item>@drawable/{PREFIX}{escape(n)}</item>" for n in names]
    lines += ["    </array>", "</resources>", ""]
    (values_dir / "icon_set.xml").write_text("\n".join(lines), encoding="utf-8", newline="\n")

    shutil.copyfile(packages_json, assets_dir / "icon_packages.json")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        raise SystemExit("usage: python -I tools/build_drawables.py RES_DIR ASSETS_DIR (from the pack root)")
    main(ROOT / "svg", sys.argv[1], sys.argv[2], ROOT / "packages.json")
