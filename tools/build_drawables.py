"""Turn svg/*.svg into the pack's VectorDrawables and its appfilter.xml.

Run from the pack root, with no arguments: python -I tools/build_drawables.py
It rewrites app/src/main/res/drawable/ and app/src/main/res/xml/appfilter.xml.
"""
import json
import re
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path
from xml.sax.saxutils import quoteattr

SVG_NS = "http://www.w3.org/2000/svg"
ROOT = Path(__file__).resolve().parents[1]
# A fully qualified class name: dotted, no package/ prefix, no leading dot.
CLASS_NAME = re.compile(r"[A-Za-z_$][A-Za-z0-9_$]*(\.[A-Za-z_$][A-Za-z0-9_$]*)+")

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


def check_components(where: str, pkg: str, components: list) -> None:
    seen = set()
    for c in components:
        label = f"{where}: {pkg} component {c!r}"
        if not c:
            raise SystemExit(f"{label} is empty (use an empty list for the whole package)")
        if any(ch in c for ch in "/{}") or any(ch.isspace() for ch in c):
            raise SystemExit(f"{label} must be a bare class name, with no package/ prefix, braces or spaces")
        if c.startswith("."):
            raise SystemExit(f"{label} is relative; write the fully qualified class name")
        if not CLASS_NAME.fullmatch(c):
            raise SystemExit(f"{label} is not a fully qualified Java class name (like com.example.Main)")
        if c in seen:
            raise SystemExit(f"{label} is listed twice")
        seen.add(c)


def load_packages(packages_json: Path, names: set) -> dict:
    packages = json.loads(packages_json.read_text(encoding="utf-8"))
    for pkg, entry in packages.items():
        if not isinstance(entry, dict) or not isinstance(entry.get("icon"), str):
            raise SystemExit(f"{packages_json}: {pkg} needs an object with an \"icon\"")
        components = entry.get("components")
        if not isinstance(components, list) or not all(isinstance(c, str) for c in components):
            raise SystemExit(f"{packages_json}: {pkg} needs a \"components\" list of strings")
        check_components(str(packages_json), pkg, components)
    missing = sorted({e["icon"] for e in packages.values() if e["icon"] not in names})
    if missing:
        raise SystemExit(f"{packages_json} names icons with no SVG: {', '.join(missing)}")
    unused = sorted(names - {e["icon"] for e in packages.values()})
    if unused:
        raise SystemExit(f"SVGs no package uses: {', '.join(unused)}")
    return packages


def main(svg_dir: Path, packages_json: Path, res_dir: Path) -> None:
    svg_dir, packages_json, res_dir = Path(svg_dir), Path(packages_json), Path(res_dir)
    svgs = sorted(svg_dir.glob("*.svg"))
    packages = load_packages(packages_json, {p.stem for p in svgs})

    vectors = {}
    for svg in svgs:
        try:
            vectors[svg.stem] = svg_to_vector(svg.read_text(encoding="utf-8"))
        except (ValueError, ET.ParseError) as e:
            raise SystemExit(f"{svg}: {e}")

    drawable_dir = res_dir / "drawable"
    xml_dir = res_dir / "xml"
    shutil.rmtree(drawable_dir, ignore_errors=True)
    drawable_dir.mkdir(parents=True)
    xml_dir.mkdir(parents=True, exist_ok=True)
    for name, vector in vectors.items():
        (drawable_dir / f"{name}.xml").write_text(vector, encoding="utf-8", newline="\n")

    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    for pkg in sorted(packages):
        entry = packages[pkg]
        for component in sorted(entry["components"]) or [""]:
            info = quoteattr(f"ComponentInfo{{{pkg}/{component}}}")
            lines.append(f'    <item component={info} drawable="{entry["icon"]}"/>')
    lines += ["</resources>", ""]
    (xml_dir / "appfilter.xml").write_text("\n".join(lines), encoding="utf-8", newline="\n")


if __name__ == "__main__":
    if len(sys.argv) != 1:
        raise SystemExit("usage: python -I tools/build_drawables.py (from the pack root, no arguments)")
    main(ROOT / "svg", ROOT / "packages.json", ROOT / "app/src/main/res")
