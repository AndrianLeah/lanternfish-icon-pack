"""Checks of the GitHub workflows, read as text (CI's Python has no YAML library): run with
`python -I -m unittest discover -s tools` from the repository's root."""
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def step_blocks(name: str) -> list:
    """The workflow's steps, each as the text from its `- ` line to the next step."""
    text = (ROOT / ".github/workflows" / name).read_text(encoding="utf-8")
    body = text[text.index("    steps:"):]
    return [block for block in re.split(r"\n(?=      - )", body)[1:]]


class ReleaseWorkflow(unittest.TestCase):
    def test_checkout_leaves_no_write_token_for_the_build(self):
        checkout = next(b for b in step_blocks("release.yml") if "uses: actions/checkout@" in b)
        self.assertRegex(checkout, r"persist-credentials: false")

    def test_key_is_deleted_right_after_the_build(self):
        blocks = step_blocks("release.yml")
        names = [re.search(r"name: (.+)", b).group(1).strip() if re.search(r"^      - name: ", b) else None for b in blocks]
        forget = names.index("Forget the key")
        self.assertEqual(names.index("Build") + 1, forget)
        self.assertRegex(blocks[forget], r"if: always\(\)")

    def test_a_release_has_one_apk_and_the_mapping_of_its_build(self):
        blocks = {re.search(r"name: (.+)", b).group(1).strip(): b for b in step_blocks("release.yml") if "- name: " in b}
        self.assertIn("mapping/release/mapping.txt > lanternfish-icon-pack-mapping.txt.gz", blocks["Build"])
        published = re.search(r'gh release create "\$GITHUB_REF_NAME" (.+?) (?:--|\\)', blocks["Publish"]).group(1).split()
        self.assertEqual(["lanternfish-icon-pack.apk", "lanternfish-icon-pack-mapping.txt.gz"], published)


class Tests(unittest.TestCase):
    def test_reading_a_report_is_tested_once_the_build_has_brought_r8(self):
        steps = "".join(step_blocks("ci.yml")).split("./gradlew test assembleRelease")
        self.assertIn('-p "test_read_report.py"', steps[-1])


class SiteTests(unittest.TestCase):
    def test_the_pages_are_tested_before_they_go_out(self):
        for name in ("ci.yml", "pages.yml"):
            self.assertTrue(any('node --test "site/tests/*.test.mjs"' in b for b in step_blocks(name)), name)


if __name__ == "__main__":
    unittest.main()
