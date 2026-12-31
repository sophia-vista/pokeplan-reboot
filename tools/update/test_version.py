import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

import version


class VersionTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.seed_tmp = tempfile.TemporaryDirectory()
        cls.seed = Path(cls.seed_tmp.name)
        cls.run_git(cls.seed, "init", "-q")
        (cls.seed / "VERSION").write_text("0.429.0\n")
        cls.run_git(cls.seed, "add", "VERSION")
        cls.run_git(cls.seed, "commit", "-qm", "VERSION")
        cls.run_git(cls.seed, "tag", "v0.429.0")

    @classmethod
    def tearDownClass(cls):
        cls.seed_tmp.cleanup()

    @staticmethod
    def run_git(root, *args):
        subprocess.run(["git", "-C", str(root), "-c", "user.name=t", "-c", "user.email=t@t", "-c", "commit.gpgsign=false", *args], check=True, capture_output=True)

    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)
        shutil.copytree(self.seed, self.root, dirs_exist_ok=True)

    def tearDown(self):
        self.tmp.cleanup()

    def git(self, *args):
        self.run_git(self.root, *args)

    def commit(self, name, content):
        path = self.root / name
        path.parent.mkdir(exist_ok=True)
        path.write_text(content)
        self.git("add", name)
        self.git("commit", "-qm", name)

    def test_a_tagged_head_keeps_its_version(self):
        self.assertEqual("0.429.0", version.next_version(self.root))

    def test_a_change_without_a_fragment_is_a_patch(self):
        self.commit("a.txt", "a")
        self.assertEqual("0.429.1", version.next_version(self.root))

    def test_a_feature_fragment_bumps_the_minor(self):
        self.commit("changes/a.md", "fix\n- a\n")
        self.commit("changes/b.md", "feature\n- b\n")
        self.assertEqual("0.430.0", version.next_version(self.root))

    def test_published_fragments_do_not_count_again(self):
        self.commit("changes/b.md", "feature\n- b\n")
        self.git("tag", "v0.430.0")
        self.commit("changes/c.md", "fix\n- c\n")
        self.assertEqual("0.430.1", version.next_version(self.root))

    def test_a_hand_bumped_version_file_wins(self):
        self.commit("VERSION", "1.0.0\n")
        self.assertEqual("1.0.0", version.next_version(self.root))

    def test_tags_are_compared_as_numbers(self):
        self.git("tag", "v0.99.0")
        self.commit("a.txt", "a")
        self.assertEqual("0.429.1", version.next_version(self.root))

    def test_a_commit_after_the_newest_version_may_be_published(self):
        version.require_newest(self.root)
        self.commit("a.txt", "a")
        version.require_newest(self.root)

    def test_a_rerun_of_the_newest_version_may_be_published(self):
        self.commit("a.txt", "a")
        self.git("tag", "v0.429.1")
        version.require_newest(self.root)

    def test_a_rerun_of_an_older_commit_is_refused(self):
        self.commit("a.txt", "a")
        self.commit("b.txt", "b")
        self.git("tag", "v0.429.1")
        self.git("checkout", "-q", "HEAD~1")
        with self.assertRaisesRegex(SystemExit, "v0.429.1 is already published"):
            version.require_newest(self.root)

    def test_a_first_release_may_be_published(self):
        self.git("tag", "-d", "v0.429.0")
        version.require_newest(self.root)

    def test_the_next_merge_after_a_blocked_release_carries_both(self):
        self.commit("CHANGELOG.md", "# Changelog\n")
        self.commit("changes/a.md", "feature\n- a\n")
        self.commit("changes/b.md", "fix\n- b\n")
        version.require_newest(self.root)
        self.assertEqual("## 0.430.0\n\n- a\n- b\n\n", version.notes(self.root, 1))

    def test_a_fragment_first_added_by_a_merge_keeps_its_published_version(self):
        self.commit("CHANGELOG.md", "# Changelog\n\n## 0.429.0\n\n- old\n")
        self.git("checkout", "-qb", "side")
        self.commit("a.txt", "a")
        self.git("checkout", "-q", "-")
        self.commit("b.txt", "b")
        self.git("merge", "--no-commit", "--no-ff", "side")
        self.commit("changes/m.md", "fix\n- m\n")
        self.git("tag", "v0.429.1")
        self.commit("changes/n.md", "fix\n- n\n")
        self.assertEqual("## 0.429.2\n\n- n\n\n## 0.429.1\n\n- m\n\n", version.notes(self.root, 2))

    def test_notes_cover_published_and_upcoming_versions_newest_first(self):
        self.commit("CHANGELOG.md", "# Changelog\n\n## 0.429.0\n\n- old\n")
        self.commit("changes/a.md", "fix\n- a\n")
        self.git("tag", "v0.429.1")
        self.commit("changes/b.md", "feature\n- b\n")
        self.assertEqual("## 0.430.0\n\n- b\n\n## 0.429.1\n\n- a\n\n", version.notes(self.root, 2))
        self.assertTrue((self.root / "changes" / "a.md").exists())

    def test_collect_groups_fragments_by_the_version_that_shipped_them(self):
        self.commit("CHANGELOG.md", "# Changelog\n\n## 0.429.0\n\n- old\n")
        self.commit("changes/a.md", "fix\n- a\n")
        self.git("tag", "v0.429.1")
        self.commit("changes/b.md", "feature\n- b\n")
        self.git("tag", "v0.430.0")
        self.commit("changes/c.md", "fix\n- not yet published\n")
        version.collect(self.root, True)
        self.assertEqual("# Changelog\n\n## 0.430.0\n\n- b\n\n## 0.429.1\n\n- a\n\n## 0.429.0\n\n- old\n", (self.root / "CHANGELOG.md").read_text())
        self.assertEqual(["c.md"], [p.name for p in version.fragments(self.root)])


class RepositoryTest(unittest.TestCase):
    def test_every_fragment_here_can_be_released(self):
        found = version.fragments(Path(__file__).resolve().parents[2])
        for path in found:
            with self.subTest(path.name):
                self.assertIn(version.kind(path), ("feature", "fix"))
                self.assertTrue(path.read_text(encoding="utf-8").partition("\n")[2].strip(), "no changelog text under the first line")


if __name__ == "__main__":
    unittest.main()
