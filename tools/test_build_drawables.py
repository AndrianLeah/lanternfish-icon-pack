import contextlib
import io
import json
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

from build_drawables import main, readme_grid, size_warning, svg_to_vector, svg_white, with_grid

NS = 'xmlns="http://www.w3.org/2000/svg"'
SQUARE = '<path d="M3 3h18v18H3z"/>'
ROOT = Path(__file__).resolve().parents[1]


def svg(body, view_box="0 0 24 24", attrs=""):
    return f'<svg {NS} width="24" height="24" viewBox="{view_box}" {attrs}><title>t</title><g id="Layer_1">{body}</g></svg>'


class SvgToVectorTest(unittest.TestCase):
    def test_convertsSinglePath(self):
        out = svg_to_vector(svg('<path d="M3 3h18v18H3z" fill="#000000"/>'))
        self.assertIn('android:width="24dp"', out)
        self.assertIn('android:viewportHeight="24"', out)
        self.assertIn('<path android:fillColor="#FFFFFFFF" android:pathData="M3 3h18v18H3z"/>', out)
        self.assertNotIn("fillType", out)

    def test_evenOddBecomesFillType(self):
        on_path = svg_to_vector(svg('<path d="M3 3h18v18H3z" fill-rule="evenodd"/>'))
        self.assertIn('android:fillType="evenOdd"', on_path)
        on_svg = svg_to_vector(svg(SQUARE, attrs='fill-rule="evenodd"'))
        self.assertIn('android:fillType="evenOdd"', on_svg)

    def test_rejectsOtherViewBox(self):
        with self.assertRaises(ValueError):
            svg_to_vector(svg(SQUARE, view_box="0 0 32 32"))

    def test_rejectsNoPath(self):
        with self.assertRaises(ValueError):
            svg_to_vector(svg(""))



class ContentTest(unittest.TestCase):
    def assertRejected(self, body, message, attrs=""):
        with self.assertRaises(ValueError) as ctx:
            svg_to_vector(svg(body, attrs=attrs))
        self.assertIn(message, str(ctx.exception))

    def test_rejectsElementsOtherThanPaths(self):
        self.assertRejected('<circle cx="12" cy="12" r="9"/>', "<circle>")
        self.assertRejected(SQUARE + '<rect x="3" y="3" width="4" height="4"/>', "<rect>")

    def test_rejectsUse(self):
        self.assertRejected(SQUARE + '<use href="#Layer_1"/>', "<use>")

    def test_rejectsEmbeddedImages(self):
        self.assertRejected(SQUARE + '<image href="data:image/png;base64,AAAA" width="24" height="24"/>', "<image>")

    def test_rejectsStrokeAttributes(self):
        self.assertRejected('<path d="M3 3h18v18H3z" stroke="#000" stroke-width="2"/>', "stroke")
        self.assertRejected('<path d="M3 3h18v18H3z" stroke-linecap="round"/>', "stroke-linecap")
        self.assertRejected('<path d="M3 3h18v18H3z" style="fill:#000;stroke:#000"/>', "stroke")
        self.assertRejected(SQUARE, "stroke", attrs='stroke-width="2"')

    def test_strokeNoneIsAllowed(self):
        self.assertIn("pathData", svg_to_vector(svg('<path d="M3 3h18v18H3z" stroke="none"/>')))

    def test_rejectsTransforms(self):
        self.assertRejected('<path d="M3 3h18v18H3z" transform="translate(1 0)"/>', "transform")
        self.assertRejected(f'<g transform="scale(0.5)">{SQUARE}</g>', "transform")

    def test_rejectsOpacity(self):
        self.assertRejected('<path d="M3 3h18v18H3z" opacity="0.5"/>', "opacity")
        self.assertRejected('<path d="M3 3h18v18H3z" style="opacity:.5"/>', "opacity")
        self.assertRejected(SQUARE, "opacity", attrs='opacity="0.5"')

    def test_rejectsFillOpacity(self):
        self.assertRejected('<path d="M3 3h18v18H3z" fill-opacity="0.5"/>', "fill-opacity")

    def test_rejectsClipPath(self):
        self.assertRejected('<path d="M3 3h18v18H3z" clip-path="url(#c)"/>', "clip-path")

    def test_rejectsMask(self):
        self.assertRejected('<path d="M3 3h18v18H3z" mask="url(#m)"/>', "mask")

    def test_rejectsUnfilledPaths(self):
        self.assertRejected('<path d="M3 3h18v18H3z" fill="none"/>', "fill")

    def test_acceptsTheExportedForm(self):
        out = svg_to_vector(svg('<path d="M3 3h18v18H3z" fill="#000000"/>'))
        self.assertIn('android:pathData="M3 3h18v18H3z"', out)


class KeylineTest(unittest.TestCase):
    def assertInside(self, d):
        self.assertIn("pathData", svg_to_vector(svg(f'<path d="{d}"/>')))

    def assertOutside(self, d):
        with self.assertRaises(ValueError) as ctx:
            svg_to_vector(svg(f'<path d="{d}"/>'))
        self.assertIn("keyline", str(ctx.exception))

    def test_contentOnTheKeylinePasses(self):
        self.assertInside("M2 2H22V22H2Z")

    def test_contentPastTheKeylineFails(self):
        self.assertOutside("M1 2H22V22H1Z")
        self.assertOutside("M2 2H22V23H2Z")
        self.assertOutside("M2 2H22.5V22H2Z")
        self.assertOutside("M2 0.5H22V22H2Z")

    def test_overshootUpToTheToleranceIsAllowed(self):
        self.assertInside("M1.8 2H22.2V22H1.8Z")
        self.assertInside("M2 1.8H22V22.2H2Z")
        self.assertOutside("M1.75 2H22V22H1.75Z")
        self.assertOutside("M2 2H22V22.25H2Z")

    def test_curvesAreMeasuredNotTheirControlPoints(self):
        # Control points at y 0, but the curve itself peaks at y 3.
        self.assertInside("M4 12C4 0 20 0 20 12Z")
        # Control points at y -2 pull the curve up to y 1.5.
        self.assertOutside("M4 12C4 -2 20 -2 20 12Z")

    def test_relativeShorthandAndArcCommandsAreMeasured(self):
        self.assertInside("m3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0z")
        self.assertOutside("m1.5 12a10.5 10.5 0 1 0 21 0a10.5 10.5 0 1 0-21 0z")
        # A half circle from 4,12 to 20,12 bulging up to y 4; the sweep flag decides which way.
        self.assertInside("M4 12A8 8 0 0 1 20 12Z")
        self.assertOutside("M4 12A10 8 0 0 1 24 12Z")
        self.assertInside("M3 3h4v4h-4z m10 0 l4 0 v4 h-4 z M3 13 Q7.5 17 12 13 T21 13 S12 21 12 21 V3 H12")
        self.assertOutside("M3 3 Q12 -3 21 3Z")

    def test_compactArcFlagsAreParsed(self):
        # Flags written without separators ("01"), as minifiers do.
        self.assertInside("M4 12a8 8 0 0116 0z")
        self.assertOutside("M2 12a11 11 0 1120 0z")

    def test_everyPathCounts(self):
        with self.assertRaises(ValueError):
            svg_to_vector(svg('<path d="M3 3h18v18H3z"/><path d="M0 0h1v1H0z"/>'))


class SizeWarningTest(unittest.TestCase):
    def test_smallIconIsFlagged(self):
        warning = size_warning(svg('<path d="M7 7h10v10H7z"/>'))
        self.assertIn("10.0", warning)
        self.assertIn("18", warning)

    def test_longerSideDecides(self):
        self.assertIsNotNone(size_warning(svg('<path d="M4 7h16v10H4z"/>')))
        self.assertIsNone(size_warning(svg('<path d="M2 5h20v14H2z"/>')))
        self.assertIsNone(size_warning(svg('<path d="M9 2h6v20H9z"/>')))

    def test_keylineShapesPass(self):
        self.assertIsNone(size_warning(svg(SQUARE)))
        self.assertIsNone(size_warning(svg('<path d="M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0z"/>')))


class BuildTest(unittest.TestCase):
    def build(self, packages, extra_svgs=(), body=SQUARE):
        """packages maps a package to (icon, components) or (icon, components, name)."""
        tmp = Path(self.enterContext(tempfile.TemporaryDirectory()))
        svg_dir = tmp / "svg"
        svg_dir.mkdir()
        for stem in {v[0] for v in packages.values() if v[0] != "nope"} | set(extra_svgs):
            (svg_dir / f"{stem}.svg").write_text(svg(body), encoding="utf-8")
        packages_json = tmp / "packages.json"
        packages_json.write_text(
            json.dumps({
                pkg: {"icon": v[0], "name": v[2] if len(v) > 2 else f"Name {v[0]}", "components": v[1]}
                for pkg, v in packages.items()
            }),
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

    def test_smallIconIsReportedButStillBuilt(self):
        err = io.StringIO()
        with contextlib.redirect_stderr(err):
            res = self.build({"com.a": ("play_store", [])}, body='<path d="M7 7h10v10H7z"/>')
        self.assertIn("warning:", err.getvalue())
        self.assertIn("play_store.svg", err.getvalue())
        self.assertTrue((res / "drawable/play_store.xml").exists())

    def test_keylineFailureNamesTheFile(self):
        with self.assertRaises(SystemExit) as ctx:
            self.build({"com.a": ("play_store", [])}, body='<path d="M0 0h24v24H0z"/>')
        self.assertIn("play_store.svg", str(ctx.exception.code))
        self.assertIn("keyline", str(ctx.exception.code))

    def names(self, res):
        root = ET.parse(res / "values/icon_names.xml").getroot()
        return {a.get("name"): [i.text for i in a.iter("item")] for a in root.iter("string-array")}

    def test_iconNamesListEveryIconOnce(self):
        with tempfile.TemporaryDirectory() as tmp:
            res = Path(tmp) / "res"
            main(ROOT / "svg", ROOT / "packages.json", res)
            arrays = self.names(res)
        self.assertEqual(len(list((ROOT / "svg").glob("*.svg"))), len(arrays["icon_set"]))
        self.assertEqual(len(arrays["icon_set"]), len(arrays["icon_names"]))
        self.assertEqual(1, arrays["icon_set"].count("smarttube"))
        self.assertEqual("SmartTube", arrays["icon_names"][arrays["icon_set"].index("smarttube")])

    def test_namesFollowStemOrder(self):
        res = self.build({
            "com.a": ("zeta", [], "Zeta App"),
            "com.b": ("alpha", [], "Alpha App"),
            "com.c": ("mid", [], "Mid App"),
        })
        self.assertEqual(
            {"icon_set": ["alpha", "mid", "zeta"], "icon_names": ["Alpha App", "Mid App", "Zeta App"]},
            self.names(res),
        )

    def test_nameComesFromTheFirstPackageUsingTheIcon(self):
        res = self.build({
            "com.b": ("play_store", [], "Second"),
            "com.a": ("play_store", [], "First"),
        })
        self.assertEqual(["First"], self.names(res)["icon_names"])

    def test_namesAreEscapedForAndroid(self):
        res = self.build({"com.a": ("play_store", [], "Tom & Jerry's <TV> \"x\"")})
        self.assertEqual(["Tom & Jerry\\'s <TV> \\\"x\\\""], self.names(res)["icon_names"])

    def test_onlyIconNamesIsWrittenInValues(self):
        res = self.build({"com.a": ("play_store", [])})
        self.assertEqual(["icon_names.xml"], sorted(p.name for p in (res / "values").iterdir()))

    def test_realPackHasNoWarnings(self):
        err = io.StringIO()
        with tempfile.TemporaryDirectory() as tmp, contextlib.redirect_stderr(err):
            main(ROOT / "svg", ROOT / "packages.json", Path(tmp) / "res")
        self.assertEqual("", err.getvalue())

    def assertNameRejected(self, entry):
        tmp = Path(self.enterContext(tempfile.TemporaryDirectory()))
        (tmp / "svg").mkdir()
        (tmp / "svg/play_store.svg").write_text(svg(SQUARE), encoding="utf-8")
        (tmp / "packages.json").write_text(json.dumps({"com.a": entry}), encoding="utf-8")
        with self.assertRaises(SystemExit) as ctx:
            main(tmp / "svg", tmp / "packages.json", tmp / "res")
        self.assertNotEqual(0, ctx.exception.code)
        self.assertIn("name", str(ctx.exception.code))

    def test_nameIsRequired(self):
        self.assertNameRejected({"icon": "play_store", "components": []})
        self.assertNameRejected({"icon": "play_store", "name": "", "components": []})
        self.assertNameRejected({"icon": "play_store", "name": "   ", "components": []})
        self.assertNameRejected({"icon": "play_store", "name": 7, "components": []})
        self.assertNameRejected({"icon": "play_store", "name": "Two\nLines", "components": []})

    def test_unknownIconFails(self):
        with self.assertRaises(SystemExit) as ctx:
            self.build({"com.a": ("nope", [])})
        self.assertNotEqual(0, ctx.exception.code)

    def test_unusedSvgFails(self):
        with self.assertRaises(SystemExit) as ctx:
            self.build({"com.a": ("play_store", [])}, extra_svgs=["unused"])
        self.assertNotEqual(0, ctx.exception.code)

    def assertRejected(self, components):
        with self.assertRaises(SystemExit) as ctx:
            self.build({"com.a": ("play_store", components)})
        self.assertNotEqual(0, ctx.exception.code)

    def test_emptyComponentFails(self):
        self.assertRejected([""])

    def test_componentWithSlashFails(self):
        self.assertRejected(["com.a/com.a.One"])

    def test_componentWithBracesFails(self):
        self.assertRejected(["ComponentInfo{com.a.One"])
        self.assertRejected(["com.a.One}"])

    def test_componentWithWhitespaceFails(self):
        self.assertRejected(["com.a. One"])
        self.assertRejected(["com.a.One "])

    def test_relativeComponentFails(self):
        self.assertRejected([".One"])

    def test_componentWithoutDotFails(self):
        self.assertRejected(["One"])

    def test_componentWithBadSegmentFails(self):
        self.assertRejected(["com.a.1One"])
        self.assertRejected(["com.a."])
        self.assertRejected(["com..One"])
        self.assertRejected(["com.a-b.One"])

    def test_duplicateComponentFails(self):
        self.assertRejected(["com.a.One", "com.a.One"])

    def test_dollarAndUnderscoreAreValid(self):
        res = self.build({"com.a": ("play_store", ["com.a.Main$Inner", "com.a._x1.Y"])})
        self.assertEqual(2, len(self.items(res)))

    def test_realPackBuilds(self):
        with tempfile.TemporaryDirectory() as tmp:
            res = Path(tmp) / "res"
            main(ROOT / "svg", ROOT / "packages.json", res)
            self.assertEqual(len(list((ROOT / "svg").glob("*.svg"))), len(list((res / "drawable").glob("*.xml"))))
            self.assertGreaterEqual(len(self.items(res)), 17)

    def test_committedResourcesMatchAFreshBuild(self):
        committed = ROOT / "app/src/main/res"
        with tempfile.TemporaryDirectory() as tmp:
            res = Path(tmp) / "res"
            main(ROOT / "svg", ROOT / "packages.json", res)
            fresh = sorted(p.name for p in (res / "drawable").iterdir())
            self.assertEqual(fresh, sorted(p.name for p in (committed / "drawable").iterdir()))
            for name in fresh:
                self.assertEqual(
                    (res / "drawable" / name).read_bytes(),
                    (committed / "drawable" / name).read_bytes(),
                    f"drawable/{name} is stale: run tools/build_drawables.py",
                )
            self.assertEqual(
                (res / "xml/appfilter.xml").read_bytes(),
                (committed / "xml/appfilter.xml").read_bytes(),
                "xml/appfilter.xml is stale: run tools/build_drawables.py",
            )

    def test_committedNamesMatchAFreshBuild(self):
        with tempfile.TemporaryDirectory() as tmp:
            res = Path(tmp) / "res"
            main(ROOT / "svg", ROOT / "packages.json", res)
            self.assertEqual(
                (res / "values/icon_names.xml").read_bytes(),
                (ROOT / "app/src/main/res/values/icon_names.xml").read_bytes(),
                "values/icon_names.xml is stale: run tools/build_drawables.py",
            )


    def test_whiteCopyKeepsThePathsAndTheFillRule(self):
        svg = ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><title>x</title>'
               '<path d="M2 2 H22 V22 Z" fill="#000000" fill-rule="evenodd"/></svg>')
        root = ET.fromstring(svg_white(svg))
        paths = list(root.iter("{http://www.w3.org/2000/svg}path"))
        self.assertEqual(["M2 2 H22 V22 Z"], [p.get("d") for p in paths])
        self.assertEqual("#FFFFFF", paths[0].get("fill"))
        self.assertEqual("evenodd", paths[0].get("fill-rule"))
        self.assertEqual("0 0 24 24", root.get("viewBox"))

    def test_readmeGridShowsEachIconByNameInRowsOfSix(self):
        names = {f"i{n:02}": f"App {n:02}" for n in range(10)}
        grid = readme_grid(names)
        self.assertEqual(2, grid.count("<tr>"))
        self.assertEqual(6, grid.split("</tr>")[0].count("<td "))
        self.assertEqual(10, grid.count("<td "))
        self.assertIn('srcset="docs/icons/i00.svg"><img src="svg/i00.svg"', grid)
        self.assertLess(grid.index("App 00"), grid.index("App 09"))

    def test_readmeGridNeedsItsMarkers(self):
        with self.assertRaises(ValueError):
            with_grid("no markers here", "<table></table>")
        self.assertEqual("a<!-- icons:start -->\nG\n<!-- icons:end -->b",
                         with_grid("a<!-- icons:start -->old<!-- icons:end -->b", "G"))

    def test_committedWhiteCopiesAndReadmeGridMatchAFreshBuild(self):
        with tempfile.TemporaryDirectory() as tmp:
            tmp = Path(tmp)
            readme = tmp / "README.md"
            readme.write_bytes((ROOT / "README.md").read_bytes())
            main(ROOT / "svg", ROOT / "packages.json", tmp / "res", tmp / "icons", readme)
            fresh = sorted(p.name for p in (tmp / "icons").iterdir())
            self.assertEqual(fresh, sorted(p.name for p in (ROOT / "docs/icons").iterdir()))
            for name in fresh:
                self.assertEqual((tmp / "icons" / name).read_bytes(), (ROOT / "docs/icons" / name).read_bytes(),
                                 f"docs/icons/{name} is stale: run tools/build_drawables.py")
            self.assertEqual(readme.read_bytes(), (ROOT / "README.md").read_bytes(),
                             "README.md's icon grid is stale: run tools/build_drawables.py")

if __name__ == "__main__":
    unittest.main()
