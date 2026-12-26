import contextlib
import importlib.util
import io
import os
import pathlib
import subprocess
import tempfile
import unittest

spec = importlib.util.spec_from_file_location("comments", pathlib.Path(__file__).with_name("comments.py"))
comments = importlib.util.module_from_spec(spec)
spec.loader.exec_module(comments)


class CheckTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.addCleanup(os.chdir, os.getcwd())
        os.chdir(folder.name)
        subprocess.run(["git", "init", "-q"], check=True)
        os.mkdir("config")

    def put(self, path, text):
        with open(path, "w", encoding="utf-8", newline="") as f:
            f.write(text)

    def run_check(self):
        with contextlib.redirect_stderr(io.StringIO()) as err:
            return comments.check(), err.getvalue()

    def test_code_without_comments_passes(self):
        self.put("A.kt", 'val url = "https://example.org"\r\nval a = 1\r\n')
        self.put(comments.BASELINE, "")
        self.assertEqual(self.run_check(), (0, ""))

    def test_a_new_comment_fails(self):
        self.put("A.kt", "val a = 1 // why\r\n")
        self.put(comments.BASELINE, "")
        code, message = self.run_check()
        self.assertEqual(code, 1)
        self.assertIn("A.kt: 1 comment lines, 0 allowed", message)

    def test_a_limit_above_the_count_fails(self):
        self.put("A.kt", "val a = 1 // why\n")
        self.put(comments.BASELINE, "2 A.kt\n1 Gone.kt\n")
        code, message = self.run_check()
        self.assertEqual(code, 1)
        self.assertIn("A.kt: 1 comment lines, but 2 allowed", message)
        self.assertIn("Gone.kt: 0 comment lines, but 1 allowed", message)

    def test_no_sources_fails(self):
        self.put(comments.BASELINE, "")
        self.assertEqual(self.run_check()[0], 1)


if __name__ == "__main__":
    unittest.main()
