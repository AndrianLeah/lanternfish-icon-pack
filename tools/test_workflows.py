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


if __name__ == "__main__":
    unittest.main()
