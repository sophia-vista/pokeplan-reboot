import re
import unittest
from pathlib import Path

WORKFLOW = Path(__file__).resolve().parents[2] / ".github" / "workflows" / "release-apk.yml"


def blocks(text, indent):
    pad = " " * indent
    found = {}
    name = None
    for line in text.splitlines():
        head = re.match(rf"^{pad}([A-Za-z_-]+):(.*)$", line)
        if head:
            name = head[1]
            found[name] = [head[2].strip()]
        elif name and (not line.strip() or line.startswith(pad + " ")):
            found[name].append(line)
        elif line.strip():
            name = None
    return {key: "\n".join(lines).strip("\n") for key, lines in found.items()}


class ReleaseWorkflowTest(unittest.TestCase):
    def setUp(self):
        self.text = WORKFLOW.read_text(encoding="utf-8")
        self.top = blocks(self.text, 0)
        self.jobs = {name: blocks(body, 4) for name, body in blocks(self.top["jobs"], 2).items()}

    def test_nothing_is_published_before_every_test_passed(self):
        self.assertEqual({"tests", "apk"}, set(self.jobs))
        self.assertEqual("tests", self.jobs["apk"]["needs"])
        self.assertEqual("github.ref == 'refs/heads/main'", self.jobs["apk"]["if"])
        self.assertNotIn("if", self.jobs["tests"])
        self.assertNotIn("continue-on-error", self.text)

    def test_the_tests_are_the_whole_gate_run_fresh(self):
        commands = [line.strip() for line in self.jobs["tests"]["steps"].splitlines() if "./gradlew" in line]
        self.assertEqual(["./gradlew jvmTest :androidApp:testDebugUnitTest -PfreshTests --continue --no-daemon"], commands)
        self.assertTrue(self.jobs["tests"]["steps"].rstrip().endswith(commands[0]))

    def test_only_the_publishing_job_can_write(self):
        self.assertEqual("contents: read", self.top["permissions"].strip())
        self.assertNotIn("permissions", self.jobs["tests"])
        self.assertEqual("contents: write", self.jobs["apk"]["permissions"].strip())
        self.assertNotIn("gh release", self.jobs["tests"]["steps"])

    def test_a_run_on_a_branch_cannot_push_out_a_waiting_release(self):
        self.assertIn("group: latest-apk-${{ github.ref }}", self.top["concurrency"])
        self.assertIn("cancel-in-progress: false", self.top["concurrency"])

    def test_actions_and_downloads_are_pinned(self):
        actions = re.findall(r"uses:\s*(\S+)", self.text)
        self.assertTrue(actions)
        for action in actions:
            self.assertRegex(action, r"^[\w./-]+@[0-9a-f]{40}$")
        for line in self.text.splitlines():
            if "pip install" in line:
                self.assertIn("--require-hashes", line)

    def test_one_line_commands_are_valid_yaml(self):
        for command in re.findall(r"^\s*(?:- )?run: (?![|>])(.+)$", self.text, re.M):
            self.assertNotRegex(command, r":\s| #|:$")

    def test_the_versioned_release_comes_before_the_rolling_one(self):
        steps = self.jobs["apk"]["steps"]
        order = [steps.index(part) for part in ("version.py newest", "version.py next", "assembleDebug", 'gh release create "$TAG"', "gh release delete latest", "gh release create latest")]
        self.assertEqual(sorted(order), order)


if __name__ == "__main__":
    unittest.main()
