"""Tests for build_site.py: run with `python -I -m unittest discover -s tools` from the repository's root."""
import json
import re
import tempfile
import unittest
from html.parser import HTMLParser
from pathlib import Path

import build_site

ROOT = Path(__file__).resolve().parent.parent
VOID = {"meta", "link", "input", "br", "img", "path", "use", "base", "hr"}


class Balance(HTMLParser):
    """Fails on a closing tag that doesn't close the innermost open one."""

    def __init__(self):
        super().__init__()
        self.stack = []

    def handle_starttag(self, tag, attrs):
        if tag not in VOID:
            self.stack.append(tag)

    def handle_endtag(self, tag):
        if tag in VOID:
            return
        if not self.stack or self.stack[-1] != tag:
            raise AssertionError(f"</{tag}> closes <{self.stack[-1] if self.stack else 'nothing'}>")
        self.stack.pop()


class LoadIcons(unittest.TestCase):
    def test_every_icon_has_one_known_category(self):
        icons = build_site.load_icons(ROOT / "svg", ROOT / "packages.json")
        self.assertEqual(len(list((ROOT / "svg").glob("*.svg"))), len(icons))
        self.assertTrue(all(i["category"] in build_site.CATEGORIES for i in icons))
        self.assertEqual(len(icons), sum(len(build_site.by_category(icons)[c]) for c in build_site.CATEGORIES))

    def test_icons_keep_all_their_packages(self):
        icons = {i["icon"]: i for i in build_site.load_icons(ROOT / "svg", ROOT / "packages.json")}
        packages = json.loads((ROOT / "packages.json").read_text(encoding="utf-8"))
        for pkg, entry in packages.items():
            self.assertIn(pkg, icons[entry["icon"]]["packages"])

    def write_pack(self, tmp, packages):
        svg = Path(tmp, "svg")
        svg.mkdir()
        for name in {e["icon"] for e in packages.values()}:
            (svg / f"{name}.svg").write_text('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><path d="M2 2 L22 2 L22 22 Z"/></svg>', encoding="utf-8")
        Path(tmp, "packages.json").write_text(json.dumps(packages), encoding="utf-8")
        return svg, Path(tmp, "packages.json")

    def test_unknown_category_is_refused(self):
        with tempfile.TemporaryDirectory() as tmp:
            svg, pj = self.write_pack(tmp, {"a.b": {"icon": "a", "name": "A", "category": "Podcasts", "components": []}})
            with self.assertRaises(SystemExit) as e:
                build_site.load_icons(svg, pj)
            self.assertIn("Podcasts", str(e.exception))

    def test_missing_category_is_refused(self):
        with tempfile.TemporaryDirectory() as tmp:
            svg, pj = self.write_pack(tmp, {"a.b": {"icon": "a", "name": "A", "components": []}})
            with self.assertRaises(SystemExit):
                build_site.load_icons(svg, pj)

    def test_one_icon_cannot_sit_in_two_categories(self):
        with tempfile.TemporaryDirectory() as tmp:
            svg, pj = self.write_pack(tmp, {"a.b": {"icon": "a", "name": "A", "category": "Video", "components": []},
                                            "a.c": {"icon": "a", "name": "A", "category": "Music", "components": []}})
            with self.assertRaises(SystemExit):
                build_site.load_icons(svg, pj)


class Build(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.TemporaryDirectory()
        cls.out = Path(cls.tmp.name, "site")
        build_site.build(cls.out)
        cls.html = (cls.out / "index.html").read_text(encoding="utf-8")
        cls.icons = build_site.load_icons(ROOT / "svg", ROOT / "packages.json")

    @classmethod
    def tearDownClass(cls):
        cls.tmp.cleanup()

    def test_page_shows_every_icon_once_with_its_symbol(self):
        self.assertEqual(len(self.icons), self.html.count('<li class="tile"'))
        self.assertEqual(len(self.icons), len(re.findall(r'<symbol id="i-', self.html)))
        for i in self.icons:
            self.assertIn(f'<use href="#i-{i["icon"]}"/>', self.html)

    def test_chips_count_each_category(self):
        groups = build_site.by_category(self.icons)
        self.assertIn(f'<span class="label">All</span> <span class="count">{len(self.icons)}</span>', self.html)
        for c in build_site.CATEGORIES:
            self.assertIn(f'<span class="label">{c}</span> <span class="count">{len(groups[c])}</span>', self.html)

    def test_search_text_holds_name_and_packages(self):
        tile = re.search(r'<li class="tile"[^>]*data-search="([^"]*)"[^>]*>(?:(?!</li>).)*>RaiPlay<', self.html).group(1)
        self.assertIn("raiplay", tile)
        self.assertIn("it.rainet", tile)

    def test_every_placeholder_is_filled(self):
        self.assertNotRegex(self.html, r"\$\w")
        css = next(self.out.glob("style.*.css")).read_text(encoding="utf-8")
        self.assertNotIn("$", css)
        self.assertIn('clip-path: path("M', css)

    def test_assets_are_hashed_relative_and_present(self):
        for pattern in ("style.*.css", "app.*.js"):
            asset = next(self.out.glob(pattern))
            self.assertRegex(asset.name, r"^\w+\.[0-9a-f]{10}\.\w+$")
            self.assertIn(f'"{asset.name}"', self.html)
        for name in ("favicon.svg", "social-preview.webp", f"fonts/{build_site.FONT}", "fonts/OFL.txt"):
            self.assertTrue((self.out / name).is_file(), name)
        self.assertNotRegex(self.html, r'(?:href|src)="/')

    def test_html_is_balanced(self):
        checker = Balance()
        checker.feed(self.html)
        self.assertEqual([], checker.stack)

    def test_request_link_fits_the_issue_form(self):
        form = (ROOT / ".github/ISSUE_TEMPLATE/icon-request.yml").read_text(encoding="utf-8")
        self.assertIn('title: "Icon: "', form)
        self.assertIn("id: apps", form)
        self.assertIn(f'href="{build_site.REQUEST}"', self.html)
        self.assertTrue(build_site.REQUEST.endswith("?template=icon-request.yml"))
        js = next(self.out.glob("app.*.js")).read_text(encoding="utf-8")
        self.assertIn("filledIn(request.dataset.base, { title: `Icon: ${raw}`, apps: raw })", js)

    def test_scripts_import_each_other_by_their_hashed_names(self):
        scripts = [p for p in self.out.rglob("*.js")]
        self.assertEqual({"app", "issue", "report", "message", "unpack"}, {p.name.split(".")[0] for p in scripts})
        imported = {p: re.findall(r'from "([^"]+)"', p.read_text(encoding="utf-8")) for p in scripts}
        self.assertEqual(4, sum(len(names) for names in imported.values()))
        for script, names in imported.items():
            for name in names:
                self.assertRegex(name, r"^\.\.?/")
                self.assertTrue((script.parent / name).is_file(), f"{script.name} imports {name}")

    def test_every_page_finds_what_it_names(self):
        for page in ("index.html", "report/index.html", "404.html"):
            text = (self.out / page).read_text(encoding="utf-8")
            self.assertNotRegex(text, r"\$\{?\w", page)
            checker = Balance()
            checker.feed(text)
            self.assertEqual([], checker.stack, page)
            for name in re.findall(r'(?:href|src)="([^"#]+)"', text):
                if name.startswith(("https://", "/")):
                    continue
                self.assertTrue((self.out / page).parent.joinpath(name).exists(), f"{page} names {name}")

    def test_the_report_has_the_words_that_its_links_need(self):
        text = (self.out / "report/index.html").read_text(encoding="utf-8")
        words = sorted((ROOT / "site/report/words").glob("words-*.txt"))
        self.assertTrue(words)
        for path in words:
            self.assertEqual(path.read_bytes(), (self.out / "report/words" / path.name).read_bytes())
            self.assertIn(f'href="words/{path.name}" as="fetch" crossorigin data-words="{path.stem.removeprefix("words-")}"', text)

    def test_an_address_that_is_not_there_finds_its_files_from_any_depth_and_sends_a_report_on(self):
        text = (self.out / "404.html").read_text(encoding="utf-8")
        self.assertIn('<base href="/lanternfish-icon-pack/">', text)
        self.assertIn(r"/^(\/lanternfish-icon-pack\/report\/)%23(\d+)/", text)

    def test_download_button_gets_the_latest_apk(self):
        self.assertIn('href="https://github.com/AndrianLeah/lanternfish-icon-pack/releases/latest/download/lanternfish-icon-pack.apk"', self.html)

    def test_mosaic_uses_pack_icons(self):
        names = {i["icon"] for i in self.icons}
        self.assertEqual(9, len(build_site.MOSAIC))
        self.assertTrue(all(name in names for name, _, _ in build_site.MOSAIC))


if __name__ == "__main__":
    unittest.main()
