import tempfile
import unittest
from pathlib import Path

from preview import build_page, main

NS = 'xmlns="http://www.w3.org/2000/svg"'
ROOT = Path(__file__).resolve().parents[1]


def write_svg(folder, name, body='<path d="M3 3h18v18H3z"/>', attrs=""):
    (folder / f"{name}.svg").write_text(
        f'<svg {NS} viewBox="0 0 24 24" {attrs}><title>{name}</title><g>{body}</g></svg>', encoding="utf-8"
    )


class PreviewTest(unittest.TestCase):
    def folder(self, *names):
        path = Path(self.enterContext(tempfile.TemporaryDirectory()))
        for name in names:
            write_svg(path, name)
        return path

    def test_everyIconAppearsAtThreeSizesWithItsName(self):
        page = build_page([("svg", self.folder("alpha", "beta"))])
        for name in ("alpha", "beta"):
            self.assertIn(f">{name}<", page)
        for size in (30, 56, 104):
            self.assertEqual(2, page.count(f'width="{size}" height="{size}"'))

    def test_aSecondFolderGetsItsOwnSection(self):
        page = build_page([("svg", self.folder("alpha")), ("design/icons", self.folder("ui_plus"))])
        self.assertIn(">svg<", page)
        self.assertIn(">design/icons<", page)
        self.assertIn(">ui_plus<", page)

    def test_keylineOverlayCanBeToggled(self):
        page = build_page([("svg", self.folder("alpha"))])
        self.assertIn('type="checkbox" id="keyline"', page)
        self.assertIn('class="keyline" x="2" y="2" width="20" height="20"', page)

    def test_pageNeedsNoNetwork(self):
        page = build_page([("svg", self.folder("alpha"))])
        for needle in ("http", "src=", "<link", "url(", "@import"):
            self.assertNotIn(needle, page)

    def test_onlyPathDataIsCopied(self):
        folder = self.folder()
        write_svg(folder, "evil", body='<path d="M3 3h18v18H3z" onclick="alert(1)"/><script>alert(2)</script>')
        page = build_page([("svg", folder)])
        self.assertNotIn("alert", page)
        self.assertIn('d="M3 3h18v18H3z"', page)

    def test_evenOddFillIsKept(self):
        folder = self.folder()
        write_svg(folder, "ring", attrs='fill-rule="evenodd"')
        self.assertIn('fill-rule="evenodd"', build_page([("svg", folder)]))

    def test_unreadableSvgIsShownNotFatal(self):
        folder = self.folder("alpha")
        (folder / "broken.svg").write_text("<svg", encoding="utf-8")
        page = build_page([("svg", folder)])
        self.assertIn(">broken<", page)
        self.assertIn(">alpha<", page)

    def test_mainWritesThePageForThePackAndAnExtraFolder(self):
        out = Path(self.enterContext(tempfile.TemporaryDirectory())) / "preview.html"
        main(out, [self.folder("ui_plus")])
        page = out.read_text(encoding="utf-8")
        self.assertIn(">stremio<", page)
        self.assertIn(">ui_plus<", page)

    def test_missingExtraFolderFails(self):
        out = Path(self.enterContext(tempfile.TemporaryDirectory())) / "preview.html"
        with self.assertRaises(SystemExit):
            main(out, [ROOT / "no-such-folder"])


if __name__ == "__main__":
    unittest.main()
