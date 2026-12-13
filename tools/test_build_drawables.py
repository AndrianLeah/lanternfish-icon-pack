import json
import tempfile
import unittest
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

    def test_realSetMatchesPackages(self):
        with tempfile.TemporaryDirectory() as tmp:
            res, assets = Path(tmp) / "res", Path(tmp) / "assets"
            main(ROOT / "svg", res, assets, ROOT / "packages.json")
            drawables = sorted(p.stem for p in (res / "drawable").glob("ic_set_*.xml"))
            self.assertEqual(15, len(drawables))
            names = sorted(p.stem for p in (ROOT / "svg").glob("*.svg"))
            self.assertEqual([f"ic_set_{n}" for n in names], drawables)
            for value in json.loads((ROOT / "packages.json").read_text("utf-8")).values():
                self.assertIn(f"ic_set_{value}", drawables)
            self.assertTrue((res / "values/icon_set.xml").exists())
            self.assertTrue((assets / "icon_packages.json").exists())


if __name__ == "__main__":
    unittest.main()
