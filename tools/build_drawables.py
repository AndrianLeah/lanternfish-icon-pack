"""Turn svg/*.svg into the pack's VectorDrawables, its appfilter.xml, the icons' display names, white copies of the
SVGs in docs/icons and the README's icon grid.

Run from the pack root, with no arguments: python -I tools/build_drawables.py
It checks every SVG against the measurable rules of ICON-GUIDELINES.md (filled paths only, content inside
the keyline) and stops at the first that breaks one; it warns about an icon that is unusually small.
Then it rewrites app/src/main/res/drawable/, app/src/main/res/xml/appfilter.xml and
app/src/main/res/values/icon_names.xml (the only file it owns in values/).
"""
import json
import math
import re
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path
from xml.sax.saxutils import escape, quoteattr

SVG_NS = "http://www.w3.org/2000/svg"
ROOT = Path(__file__).resolve().parents[1]
# A fully qualified class name: dotted, no package/ prefix, no leading dot.
CLASS_NAME = re.compile(r"[A-Za-z_$][A-Za-z0-9_$]*(\.[A-Za-z_$][A-Za-z0-9_$]*)+")

# The construction rules that can be measured; ICON-GUIDELINES.md explains them.
KEYLINE = (2.0, 22.0)
# Round ends may cross the keyline by this much, as round letters overshoot the baseline. It is the
# most the set uses: the pill ends of button_mapper reach 1.8 and 22.2.
OVERSHOOT = 0.2
# The smallest keyline shape is 18 on its longer side; an icon under that looks small beside the others.
MIN_SIDE = 18.0
# Presentation attributes the drawable would drop, leaving the icon looking different from its SVG.
UNSUPPORTED_ATTRIBUTES = {"opacity", "fill-opacity", "clip-path", "mask"}
DRAWING_ELEMENTS = {"svg", "g", "path", "title", "desc"}
PATH_TOKEN = re.compile(r"[A-Za-z]|[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?")
ARG_COUNT = {"M": 2, "L": 2, "H": 1, "V": 1, "C": 6, "S": 4, "Q": 4, "T": 2, "A": 7}

VECTOR_OPEN = (
    '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
    '    android:width="24dp"\n'
    '    android:height="24dp"\n'
    '    android:viewportWidth="24"\n'
    '    android:viewportHeight="24">'
)


def check_content(root: ET.Element) -> None:
    """Only filled paths may draw: no other elements, strokes, transforms, opacity, clipping or masks, which the drawable drops."""
    for el in root.iter():
        namespace, _, tag = el.tag.rpartition("}")
        if namespace != f"{{{SVG_NS}" or tag not in DRAWING_ELEMENTS:
            raise ValueError(f"found <{tag}>: only <path> may draw; outline it into the icon's path")
        attrs = {name.rpartition("}")[2]: value.strip() for name, value in el.attrib.items()}
        for declaration in attrs.pop("style", "").split(";"):
            name, _, value = declaration.partition(":")
            if name.strip():
                attrs[name.strip()] = value.strip()
        for name, value in attrs.items():
            if name == "transform":
                raise ValueError(f"transform on <{tag}>: apply it to the path data before exporting")
            if name.startswith("stroke") and not (name == "stroke" and value == "none"):
                raise ValueError(f'{name}="{value}" on <{tag}>: outline strokes and unite them into the shape')
            if name in UNSUPPORTED_ATTRIBUTES:
                raise ValueError(f'{name} on <{tag}>: the drawable would ignore it; draw the final shape instead')
            if name == "fill" and value == "none":
                raise ValueError(f'fill="none" on <{tag}>: every path is drawn filled, so it would show')


def _cubic_extremes(p0, c1, c2, p1) -> list:
    """The points where a cubic Bezier turns in x or in y."""
    points = []
    for axis in (0, 1):
        a, b, c, d = p0[axis], c1[axis], c2[axis], p1[axis]
        qa, qb, qc = -a + 3 * b - 3 * c + d, 2 * (a - 2 * b + c), b - a   # derivative / 3
        if abs(qa) < 1e-12:
            roots = [-qc / qb] if abs(qb) > 1e-12 else []
        else:
            disc = qb * qb - 4 * qa * qc
            roots = [(-qb + s * math.sqrt(disc)) / (2 * qa) for s in (1, -1)] if disc >= 0 else []
        for t in roots:
            if 0 < t < 1:
                u = 1 - t
                points.append(tuple(
                    u ** 3 * p0[k] + 3 * u * u * t * c1[k] + 3 * u * t * t * c2[k] + t ** 3 * p1[k] for k in (0, 1)
                ))
    return points


def _arc_extremes(p0, rx, ry, phi, large, sweep, p1) -> list:
    """The points where an SVG elliptical arc turns in x or in y (SVG 1.1, appendix F.6.5)."""
    rx, ry = abs(rx), abs(ry)
    if p0 == p1 or not rx or not ry:
        return []
    cos_p, sin_p = math.cos(math.radians(phi)), math.sin(math.radians(phi))
    hx, hy = (p0[0] - p1[0]) / 2, (p0[1] - p1[1]) / 2
    x1, y1 = cos_p * hx + sin_p * hy, -sin_p * hx + cos_p * hy
    grow = (x1 / rx) ** 2 + (y1 / ry) ** 2
    if grow > 1:
        rx, ry = rx * math.sqrt(grow), ry * math.sqrt(grow)
    num = (rx * ry) ** 2 - (rx * y1) ** 2 - (ry * x1) ** 2
    k = math.sqrt(max(0.0, num / ((rx * y1) ** 2 + (ry * x1) ** 2))) * (-1 if large == sweep else 1)
    cx1, cy1 = k * rx * y1 / ry, -k * ry * x1 / rx
    cx = cos_p * cx1 - sin_p * cy1 + (p0[0] + p1[0]) / 2
    cy = sin_p * cx1 + cos_p * cy1 + (p0[1] + p1[1]) / 2
    start = math.atan2((y1 - cy1) / ry, (x1 - cx1) / rx)
    delta = math.atan2((-y1 - cy1) / ry, (-x1 - cx1) / rx) - start
    if sweep and delta < 0:
        delta += 2 * math.pi
    elif not sweep and delta > 0:
        delta -= 2 * math.pi
    points = []
    for turn in (math.atan2(-ry * sin_p, rx * cos_p), math.atan2(ry * cos_p, rx * sin_p)):
        for a in (turn, turn + math.pi):
            if ((a - start) if delta > 0 else (start - a)) % (2 * math.pi) <= abs(delta):
                points.append((cx + rx * cos_p * math.cos(a) - ry * sin_p * math.sin(a),
                               cy + rx * sin_p * math.cos(a) + ry * cos_p * math.sin(a)))
    return points


def path_points(d: str) -> list:
    """Every point that bounds the path: segment ends plus the turning points of curves and arcs."""
    tokens = PATH_TOKEN.findall(d)
    points, i, cmd = [], 0, None
    x = y = start_x = start_y = 0.0
    last_cubic = last_quad = None   # control points that S and T reflect

    def numbers(count, flags=()):
        nonlocal i
        out = []
        for k in range(count):
            if i >= len(tokens) or tokens[i].isalpha():
                raise ValueError(f"path data ends inside a {cmd} command")
            token = tokens[i]
            if k in flags and len(token) > 1:      # arc flags may run together: "01"
                out.append(float(token[0]))
                tokens[i] = token[1:]
                continue
            out.append(float(token))
            i += 1
        return out

    while i < len(tokens):
        if tokens[i].isalpha():
            cmd = tokens[i]
            i += 1
            if cmd in "Zz":
                x, y, last_cubic, last_quad = start_x, start_y, None, None
                continue
        if cmd is None or cmd.upper() not in ARG_COUNT:
            raise ValueError(f"path data has numbers after {cmd or 'nothing'}")
        big = cmd.upper()
        ox, oy = (x, y) if cmd.islower() else (0.0, 0.0)
        v = numbers(ARG_COUNT[big], flags=(3, 4) if big == "A" else ())
        p0 = (x, y)
        cubic = quad = None
        if big in "ML":
            x, y = ox + v[0], oy + v[1]
            if big == "M":
                start_x, start_y = x, y
                cmd = "l" if cmd == "m" else "L"
        elif big == "H":
            x = ox + v[0]
        elif big == "V":
            y = oy + v[0]
        elif big in "CS":
            c1 = (2 * x - last_cubic[0], 2 * y - last_cubic[1]) if big == "S" and last_cubic else p0
            if big == "C":
                c1, v = (ox + v[0], oy + v[1]), v[2:]
            cubic = (ox + v[0], oy + v[1])
            x, y = ox + v[2], oy + v[3]
            points += _cubic_extremes(p0, c1, cubic, (x, y))
        elif big in "QT":
            if big == "Q":
                quad, v = (ox + v[0], oy + v[1]), v[2:]
            else:
                quad = (2 * x - last_quad[0], 2 * y - last_quad[1]) if last_quad else p0
            x, y = ox + v[0], oy + v[1]
            c1 = (p0[0] + 2 / 3 * (quad[0] - p0[0]), p0[1] + 2 / 3 * (quad[1] - p0[1]))
            c2 = (x + 2 / 3 * (quad[0] - x), y + 2 / 3 * (quad[1] - y))
            points += _cubic_extremes(p0, c1, c2, (x, y))
        else:
            x, y = ox + v[5], oy + v[6]
            points += _arc_extremes(p0, v[0], v[1], v[2], int(v[3]), int(v[4]), (x, y))
        last_cubic, last_quad = cubic, quad
        points.append((x, y))
    return points


def content_bounds(root: ET.Element) -> tuple:
    points = [p for path in root.iter(f"{{{SVG_NS}}}path") for p in path_points(path.get("d", ""))]
    if not points:
        raise ValueError("SVG has no path data")
    xs, ys = [p[0] for p in points], [p[1] for p in points]
    return min(xs), min(ys), max(xs), max(ys)


def check_keyline(bounds: tuple) -> None:
    low, high = KEYLINE[0] - OVERSHOOT - 1e-6, KEYLINE[1] + OVERSHOOT + 1e-6
    x0, y0, x1, y1 = bounds
    if x0 < low or y0 < low or x1 > high or y1 > high:
        raise ValueError(
            f"content spans {x0:.2f},{y0:.2f} to {x1:.2f},{y1:.2f}, past the {KEYLINE[0]:g}-{KEYLINE[1]:g} "
            f"keyline (round ends may cross it by {OVERSHOOT:g})"
        )


def size_warning(svg_text: str):
    """A note when the icon is unusually small for the set, or None."""
    x0, y0, x1, y1 = content_bounds(ET.fromstring(svg_text))
    side = max(x1 - x0, y1 - y0)
    if side < MIN_SIDE:
        return f"its longer side is {side:.1f}, under the {MIN_SIDE:g} of the keyline shapes: it will look small"
    return None


def svg_to_vector(svg_text: str) -> str:
    root = ET.fromstring(svg_text)
    view_box = root.get("viewBox", "").split()
    if view_box != ["0", "0", "24", "24"]:
        raise ValueError(f"viewBox must be 0 0 24 24, got {root.get('viewBox')!r}")
    check_content(root)
    paths = list(root.iter(f"{{{SVG_NS}}}path"))
    if not paths:
        raise ValueError("SVG has no path")
    check_keyline(content_bounds(root))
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
        name = entry.get("name")
        if not isinstance(name, str) or not name.strip() or "\n" in name or "\r" in name:
            raise SystemExit(f"{packages_json}: {pkg} needs a \"name\": a non-empty string on one line")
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


def svg_white(svg_text: str) -> str:
    """The icon as a white SVG, for the README on a dark page: the same paths and fill rules, nothing else."""
    root = ET.fromstring(svg_text)
    root_evenodd = root.get("fill-rule") == "evenodd"
    lines = [f'<svg xmlns="{SVG_NS}" width="24" height="24" viewBox="0 0 24 24">']
    for path in root.iter(f"{{{SVG_NS}}}path"):
        rule = ' fill-rule="evenodd"' if root_evenodd or path.get("fill-rule") == "evenodd" else ""
        lines.append(f'  <path fill="#FFFFFF"{rule} d={quoteattr(path.get("d", ""))}/>')
    lines.append("</svg>\n")
    return "\n".join(lines)


README_START, README_END = "<!-- icons:start -->", "<!-- icons:end -->"
README_COLUMNS = 6


def readme_grid(names: dict) -> str:
    """The README's grid of icons, by name: each cell shows svg/<icon>.svg, or its white copy on a dark page."""
    stems = sorted(names, key=lambda stem: names[stem].casefold())
    rows = []
    for start in range(0, len(stems), README_COLUMNS):
        cells = []
        for stem in stems[start:start + README_COLUMNS]:
            name = escape(names[stem])
            cells.append(
                f'    <td align="center" width="96"><picture>'
                f'<source media="(prefers-color-scheme: dark)" srcset="docs/icons/{stem}.svg">'
                f'<img src="svg/{stem}.svg" width="40" height="40" alt="{name}"></picture><br><sub>{name}</sub></td>'
            )
        rows.append("  <tr>\n" + "\n".join(cells) + "\n  </tr>")
    return "<table>\n" + "\n".join(rows) + "\n</table>"


def with_grid(readme: str, grid: str) -> str:
    """The README with the text between its icons markers replaced by the grid."""
    start, end = readme.find(README_START), readme.find(README_END)
    if start == -1 or end < start:
        raise ValueError(f"README needs {README_START} and {README_END} around the icon grid")
    return readme[:start + len(README_START)] + "\n" + grid + "\n" + readme[end:]


def android_string(text: str) -> str:
    """Escape text for an Android string resource: XML characters, quotes and a leading @ or ?."""
    escaped = escape(text.strip()).replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"')
    return "\\" + escaped if escaped[0] in "@?" else escaped


def icon_names(packages: dict) -> dict:
    """Each icon's display name, from the first package (in sorted order) that uses it."""
    names = {}
    for pkg in sorted(packages):
        names.setdefault(packages[pkg]["icon"], packages[pkg]["name"])
    return names


def main(svg_dir: Path, packages_json: Path, res_dir: Path, icons_dir: Path = None, readme: Path = None) -> None:
    """Writes the drawables, appfilter.xml and the icon names; with icons_dir and readme, also the white SVG copies
    and the README's icon grid."""
    svg_dir, packages_json, res_dir = Path(svg_dir), Path(packages_json), Path(res_dir)
    svgs = sorted(svg_dir.glob("*.svg"))
    packages = load_packages(packages_json, {p.stem for p in svgs})

    vectors = {}
    for svg in svgs:
        text = svg.read_text(encoding="utf-8")
        try:
            vectors[svg.stem] = svg_to_vector(text)
        except (ValueError, ET.ParseError) as e:
            raise SystemExit(f"{svg}: {e}")
        warning = size_warning(text)
        if warning:
            print(f"warning: {svg}: {warning}", file=sys.stderr)

    drawable_dir = res_dir / "drawable"
    xml_dir = res_dir / "xml"
    shutil.rmtree(drawable_dir, ignore_errors=True)
    drawable_dir.mkdir(parents=True)
    xml_dir.mkdir(parents=True, exist_ok=True)
    values_dir = res_dir / "values"
    values_dir.mkdir(parents=True, exist_ok=True)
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

    names = icon_names(packages)
    stems = sorted(names)
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", '    <string-array name="icon_set">']
    lines += [f"        <item>{stem}</item>" for stem in stems]
    lines += ["    </string-array>", '    <string-array name="icon_names">']
    lines += [f"        <item>{android_string(names[stem])}</item>" for stem in stems]
    lines += ["    </string-array>", "</resources>", ""]
    (values_dir / "icon_names.xml").write_text("\n".join(lines), encoding="utf-8", newline="\n")

    if icons_dir is not None:
        icons_dir = Path(icons_dir)
        shutil.rmtree(icons_dir, ignore_errors=True)
        icons_dir.mkdir(parents=True)
        for svg in svgs:
            (icons_dir / svg.name).write_text(svg_white(svg.read_text(encoding="utf-8")), encoding="utf-8", newline="\n")
    if readme is not None:
        readme = Path(readme)
        text = readme.read_text(encoding="utf-8")
        try:
            updated = with_grid(text, readme_grid(names))
        except ValueError as e:
            raise SystemExit(f"{readme}: {e}")
        if updated != text:
            readme.write_text(updated, encoding="utf-8", newline="\n")


if __name__ == "__main__":
    if len(sys.argv) != 1:
        raise SystemExit("usage: python -I tools/build_drawables.py (from the pack root, no arguments)")
    main(ROOT / "svg", ROOT / "packages.json", ROOT / "app/src/main/res", ROOT / "docs/icons", ROOT / "README.md")
