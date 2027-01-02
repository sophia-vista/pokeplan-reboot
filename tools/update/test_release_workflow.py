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
        self.assertEqual({"tests", "build", "publish"}, set(self.jobs))
        self.assertEqual("[tests, build]", self.jobs["publish"]["needs"])
        for name in ("build", "publish"):
            self.assertEqual("github.ref == 'refs/heads/main'", self.jobs[name]["if"])
        self.assertNotIn("if", self.jobs["tests"])
        for name in ("tests", "build"):
            self.assertNotIn("needs", self.jobs[name])
        self.assertNotIn("continue-on-error", self.text)

    def test_release_is_fresh_and_branch_dispatch_also_runs_full(self):
        commands = [line.strip() for line in self.jobs["tests"]["steps"].splitlines() if "./gradlew" in line]
        self.assertEqual([
            './gradlew "${ARGS[@]}" -PtestTier=release -PfreshTests --continue --no-daemon',
            "run: ./gradlew jvmTest :androidApp:testDebugUnitTest -PtestTier=full -PfreshTests --continue --no-daemon",
        ], commands)
        steps = self.jobs["tests"]["steps"]
        self.assertIn('TESTS="$(python3 tools/testing/affected.py --base HEAD^1 --gradle-args)"', steps)
        self.assertIn('mapfile -t ARGS <<< "$TESTS"', steps)
        self.assertNotIn("grep -vx ':toolGate'", steps)
        self.assertNotIn(":toolGate", commands[0])
        self.assertIn("fetch-depth: 2", steps)
        self.assertIn("github.ref != 'refs/heads/main'", steps)
        self.assertNotIn("if:", steps.split(commands[0])[0])

    def test_release_patches_previous_versions_in_parallel(self):
        publish = self.jobs["publish"]["steps"]
        self.assertIn('for previous in $PREV; do patch_from "$previous" & done', publish)
        self.assertIn("wait", publish)
        self.assertLess(publish.index("for previous in $PREV; do patch_from"), publish.index("gh release create \"$TAG\""))

    def test_only_the_publishing_job_can_write(self):
        self.assertEqual("contents: read", self.top["permissions"].strip())
        self.assertEqual("contents: write", self.jobs["publish"]["permissions"].strip())
        for name in ("tests", "build"):
            self.assertNotIn("permissions", self.jobs[name])
            self.assertNotIn("gh release", self.jobs[name]["steps"])

    def test_the_published_apk_is_the_one_this_run_built(self):
        build, publish = self.jobs["build"], self.jobs["publish"]
        self.assertIn("steps.version.outputs.name", build["outputs"])
        self.assertIn('echo "key=apk-$GITHUB_RUN_ID-$GITHUB_RUN_ATTEMPT" >> "$GITHUB_OUTPUT"', build["steps"])
        self.assertIn("key: ${{ needs.build.outputs.key }}", publish["steps"])
        self.assertIn("fail-on-cache-miss: true", publish["steps"])
        self.assertIn("SHA256: ${{ needs.build.outputs.sha256 }}", publish["steps"])
        self.assertNotIn("./gradlew", publish["steps"])
        order = [publish["steps"].index(part) for part in ("sha256sum --check --strict", "version.py newest", "gh release")]
        self.assertEqual(sorted(order), order)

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
        for name, parts in (
            ("build", ("version.py newest", "version.py next", "assembleDebug")),
            ("publish", ('gh release create "$TAG"', "gh release delete latest", "gh release create latest")),
        ):
            order = [self.jobs[name]["steps"].index(part) for part in parts]
            self.assertEqual(sorted(order), order)

    def test_the_rolling_release_is_tried_again_after_an_error(self):
        step = self.jobs["publish"]["steps"].split("- name: Publish as the latest release")[1].split("- name:")[0]
        order = [step.index(part) for part in ("for attempt in", "gh release delete latest", "if gh release create latest", "exit 0", "sleep", "done", "exit 1")]
        self.assertEqual(sorted(order), order)


if __name__ == "__main__":
    unittest.main()
