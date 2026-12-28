"""Tests for read_report.py: run with `python -I -m unittest discover -s tools` from the repository's root."""
import gzip
import io
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path
from unittest import mock

import read_report

MAPPING = """\
# compiler: R8
# {"id":"com.android.tools.r8.mapping","version":"2.2"}
io.github.andrianleah.lanternfish.iconpack.data.NoAnswer -> a1.c:
io.github.andrianleah.lanternfish.iconpack.ui.SectionToDrawKt -> g3.b0:
# {"id":"sourceFile","fileName":"SectionToDraw.kt"}
    1:3:void row(int):40:42 -> a
    4:4:void line(java.lang.String):12:12 -> a
    4:4:void row(int):43 -> a
"""
SHRUNK = """\
I had pressed Request.

Lanternfish Icon Pack 1.2.0
Section: To draw, 13 s after the start

a1.c
at g3.b0.a:2
at g3.b0.a:4
at android.os.MessageQueue.nativePollOnce:native
… 7 more lines
wrapped in a1.c
at java.lang.Thread.run:1012
at libc.so abort+164
"""
PACK = "io.github.andrianleah.lanternfish.iconpack"
SOURCE = f"""\
I had pressed Request.

Lanternfish Icon Pack 1.2.0
Section: To draw, 13 s after the start

{PACK}.data.NoAnswer
at {PACK}.ui.SectionToDrawKt.row(SectionToDraw.kt:41)
at {PACK}.ui.SectionToDrawKt.line(SectionToDraw.kt:12)
at {PACK}.ui.SectionToDrawKt.row(SectionToDraw.kt:43)
at android.os.MessageQueue.nativePollOnce(Native Method)
… 7 more lines
wrapped in {PACK}.data.NoAnswer
at java.lang.Thread.run(SourceFile:1012)
at libc.so abort+164
"""


class ReadReport(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.folder = Path(folder.name)
        self.mapping = self.folder / "mapping.txt"
        self.mapping.write_text(MAPPING, encoding="utf-8")

    @unittest.skipUnless(read_report.r8(), "no R8 in Gradle's cache: build the pack once")
    def test_a_report_has_its_places_back(self):
        self.assertEqual(SOURCE, read_report.read(SHRUNK, self.mapping))

    @unittest.skipUnless(read_report.r8(), "no R8 in Gradle's cache: build the pack once")
    def test_from_a_file_with_a_packed_mapping_too(self):
        packed = self.folder / "mapping.txt.gz"
        packed.write_bytes(gzip.compress(self.mapping.read_bytes()))
        report = self.folder / "report.txt"
        report.write_bytes(SHRUNK.replace("\n", "\r\n").encode("utf-8"))
        with redirect_stdout(io.StringIO()) as said:
            read_report.main([str(report), "--mapping", str(packed)])
        self.assertEqual(SOURCE, said.getvalue())

    def refusal(self, *arguments, text):
        with mock.patch("sys.stdin", io.StringIO(text)), self.assertRaises(SystemExit) as refused:
            read_report.main(list(arguments))
        return str(refused.exception)

    def test_another_text_is_refused(self):
        for text in ("Hello", "", "Xtra TV 0.10.0", "Lanternfish Icon Pack 1.2.0 or so"):
            self.assertIn("not a report", self.refusal("--mapping", str(self.mapping), text=text))

    def test_a_version_that_is_a_path_is_no_version(self):
        self.assertIn("not a report", self.refusal(text="Lanternfish Icon Pack ../../secret"))

    def test_a_mapping_that_is_not_here_says_how_to_get_it(self):
        said = self.refusal(text="Lanternfish Icon Pack 99.0.0")
        self.assertIn("gh release download v99.0.0 --repo AndrianLeah/lanternfish-icon-pack --pattern lanternfish-icon-pack-mapping.txt.gz", said)
        self.assertIn("99.0.0.txt.gz", said)


if __name__ == "__main__":
    unittest.main()
