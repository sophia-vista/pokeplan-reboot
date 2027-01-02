import hashlib
import importlib.util
import os
import tempfile
import unittest
from pathlib import Path


def load(name):
    spec = importlib.util.spec_from_file_location(name, Path(__file__).with_name(f"{name}.py"))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


captions, prepush = load("captions"), load("prepush")
LONG = 'Text("This caption has far too many words in it")'


class ChecksTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name)

    def put(self, path, text):
        target = self.root / path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(text.encode("utf-8"))

    def test_the_rule_catches_a_long_caption_and_nothing_else(self):
        self.assertEqual(1, len(captions.long_captions([LONG])))
        fine = [
            'Text("This caption has only seven words here")',
            'model.say("This answer may have as many words as it needs")',
            'Text("This one was read and allowed by the owner") // copy-ok',
            "// " + LONG,
            "/* a block", LONG, "*/",
        ]
        self.assertEqual([], captions.long_captions(fine))

    def test_the_caption_budget_fails_both_ways_and_only_falls(self):
        self.put(f"{captions.SOURCES}/A.kt", LONG)
        self.put(captions.BUDGET, "")
        self.assertIn("1 captions", captions.run(self.root, at_least=0)[0])
        self.assertTrue(captions.run(self.root, "update", at_least=0))
        self.put(captions.BUDGET, "2 A.kt\n")
        self.assertIn("but 2 allowed", captions.run(self.root, at_least=0)[0])
        self.assertEqual([], captions.run(self.root, "update", at_least=0))
        self.assertEqual("1 A.kt\n", (self.root / captions.BUDGET).read_text(encoding="utf-8"))

    def test_a_moved_source_folder_fails(self):
        self.assertIn("nothing was checked", captions.run(self.root)[0])

    def test_a_wrong_fragment_type_fails(self):
        self.put("changes/good.md", "fix\n- a\n")
        self.assertEqual([], prepush.fragment_problems(self.root))
        self.put("changes/bad.md", "change\n- b\n")
        self.assertEqual(1, len(prepush.fragment_problems(self.root)))

    def test_a_new_comment_in_a_changed_file_fails(self):
        self.addCleanup(os.chdir, os.getcwd())
        os.chdir(self.root)
        self.put("config/comment-baseline.txt", "1 Old.kt\n")
        self.put("Old.kt", "// kept\nval a = 1\n")
        self.put("New.kt", "// added\nval b = 1\n")
        self.assertEqual(["New.kt"], [line.split(":")[0] for line in prepush.comment_problems(["Old.kt", "New.kt", "Gone.kt", "notes.md"])])

    def test_changed_new_and_dropped_assets_must_match_the_list(self):
        def row(path, text):
            return "\t".join(["asset", path, "-", "-", "-", "-", "-", path, hashlib.sha256(text.encode()).hexdigest(), "1"])

        for name in ("same", "changed", "new", "spare"):
            self.put(f"assets/{name}.png", name)
        self.put("assets-manifest.tsv", "\n".join([row("assets/same.png", "same"), row("assets/changed.png", "old"), row("assets/gone.png", "gone")]))
        shipped = {"assets/same.png", "assets/changed.png", "assets/new.png"}
        changed = [f"assets/{name}.png" for name in ("same", "changed", "new", "gone", "spare")]
        found = prepush.asset_problems(self.root, changed, lambda: shipped)
        self.assertEqual(["changed", "new", "gone"], [line.split("/")[1].split(".")[0] for line in found[:-1]])
        self.assertEqual([], prepush.asset_problems(self.root, ["README.md"], lambda: self.fail("not needed")))


if __name__ == "__main__":
    unittest.main()
