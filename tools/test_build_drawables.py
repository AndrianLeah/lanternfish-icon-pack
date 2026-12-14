import json
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

from build_drawables import main, svg_to_vector

NS = 'xmlns="http://www.w3.org/2000/svg"'
ROOT = Path(__file__).resolve().parents[1]


def svg(body, view_box="0 0 24 24", attrs=""):
    return f'<svg {NS} width="24" height="24" viewBox="{view_box}" {attrs}><title>t</title><g id="Layer_1">{body}</g></svg>'


class SvgToVectorTest(unittest.TestCase):
    def test_convertsSinglePath(self):
        out = svg_to_vector(svg('<path d="M0 0h24v24H0z" fill="#000000"/>'))
        self.assertIn('android:width="24dp"', out)
        self.assertIn('android:viewportHeight="24"', out)
        self.assertIn('<path android:fillColor="#FFFFFFFF" android:pathData="M0 0h24v24H0z"/>', out)
        self.assertNotIn("fillType", out)

    def test_evenOddBecomesFillType(self):
        on_path = svg_to_vector(svg('<path d="M0 0z" fill-rule="evenodd"/>'))
        self.assertIn('android:fillType="evenOdd"', on_path)
        on_svg = svg_to_vector(svg('<path d="M0 0z"/>', attrs='fill-rule="evenodd"'))
        self.assertIn('android:fillType="evenOdd"', on_svg)

    def test_rejectsOtherViewBox(self):
        with self.assertRaises(ValueError):
            svg_to_vector(svg('<path d="M0 0z"/>', view_box="0 0 32 32"))

    def test_rejectsNoPath(self):
        with self.assertRaises(ValueError):
            svg_to_vector(svg(""))


class BuildTest(unittest.TestCase):
    def build(self, packages, extra_svgs=()):
        tmp = Path(self.enterContext(tempfile.TemporaryDirectory()))
        svg_dir = tmp / "svg"
        svg_dir.mkdir()
        for stem in {icon for icon, _ in packages.values() if icon != "nope"} | set(extra_svgs):
            (svg_dir / f"{stem}.svg").write_text(svg('<path d="M0 0h24v24H0z"/>'), encoding="utf-8")
        packages_json = tmp / "packages.json"
        packages_json.write_text(
            json.dumps({pkg: {"icon": icon, "components": comps} for pkg, (icon, comps) in packages.items()}),
            encoding="utf-8",
        )
        res = tmp / "res"
        main(svg_dir, packages_json, res)
        return res

    def items(self, res):
        root = ET.parse(res / "xml/appfilter.xml").getroot()
        return [(i.get("component"), i.get("drawable")) for i in root.iter("item")]

    def test_drawablesAreNamedAfterTheSvg(self):
        res = self.build({"com.android.vending": ("play_store", [])})
        self.assertTrue((res / "drawable/play_store.xml").exists())
        self.assertEqual([], list((res / "drawable").glob("ic_set_*")))

    def test_appfilterListsEveryComponent(self):
        res = self.build({"com.a": ("play_store", ["com.a.One", "com.a.Two"])})
        items = self.items(res)
        self.assertEqual(
            [("ComponentInfo{com.a/com.a.One}", "play_store"), ("ComponentInfo{com.a/com.a.Two}", "play_store")],
            items,
        )

    def test_packageWithoutComponentsMatchesThePackage(self):
        res = self.build({"com.a": ("play_store", [])})
        self.assertEqual([("ComponentInfo{com.a/}", "play_store")], self.items(res))

    def test_itemsAreSortedByPackageThenComponent(self):
        res = self.build({"com.b": ("play_store", []), "com.a": ("play_store", ["com.a.Z", "com.a.A"])})
        self.assertEqual(
            ["ComponentInfo{com.a/com.a.A}", "ComponentInfo{com.a/com.a.Z}", "ComponentInfo{com.b/}"],
            [c for c, _ in self.items(res)],
        )

    def test_unknownIconFails(self):
        with self.assertRaises(SystemExit) as ctx:
            self.build({"com.a": ("nope", [])})
        self.assertNotEqual(0, ctx.exception.code)

    def test_unusedSvgFails(self):
        with self.assertRaises(SystemExit) as ctx:
            self.build({"com.a": ("play_store", [])}, extra_svgs=["unused"])
        self.assertNotEqual(0, ctx.exception.code)

    def test_realPackBuilds(self):
        with tempfile.TemporaryDirectory() as tmp:
            res = Path(tmp) / "res"
            main(ROOT / "svg", ROOT / "packages.json", res)
            self.assertEqual(15, len(list((res / "drawable").glob("*.xml"))))
            self.assertGreaterEqual(len(self.items(res)), 16)


if __name__ == "__main__":
    unittest.main()
