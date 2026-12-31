import importlib.util
import tempfile
import unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location("affected", Path(__file__).with_name("affected.py"))
affected = importlib.util.module_from_spec(spec)
spec.loader.exec_module(affected)


class AffectedTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        (self.root / "settings.gradle.kts").write_text('\n'.join([
            'include(":kit-core")',
            'include(":world-core")',
            'include(":app-core")',
            'include(":composeApp")',
            'include(":data")',
            'include(":androidApp")',
        ]))
        deps = {
            "kit-core": [],
            "world-core": [":kit-core"],
            "app-core": [":kit-core", ":world-core"],
            "composeApp": [":app-core"],
            "data": [":app-core"],
            "androidApp": [":composeApp", ":data"],
        }
        for name, used in deps.items():
            folder = self.root / name
            folder.mkdir()
            lines = ['plugins { }'] + [f'implementation(project("{dependency}"))' for dependency in used]
            (folder / "build.gradle.kts").write_text("\n".join(lines))
        self.modules, self.dependents = affected.graph(self.root)

    def tasks(self, *changed):
        return affected.affected_tasks(self.root, list(changed), self.modules, self.dependents)

    def test_docs_only_run_no_module_tests(self):
        self.assertEqual([], self.tasks("docs/design.md", "changes/foo.md", "README.md"))

    def test_a_rule_change_runs_the_module_and_its_dependents(self):
        self.assertEqual([
            ":androidApp:testDebugUnitTest", ":app-core:jvmTest", ":composeApp:jvmTest", ":data:jvmTest", ":world-core:jvmTest",
        ], self.tasks("world-core/src/commonMain/kotlin/World.kt"))

    def test_a_test_change_runs_only_its_own_module(self):
        self.assertEqual([":composeApp:jvmTest"], self.tasks("composeApp/src/jvmTest/kotlin/PageTest.kt"))

    def test_android_changes_run_android_tests(self):
        self.assertEqual([":androidApp:testDebugUnitTest"], self.tasks("androidApp/src/main/kotlin/MainActivity.kt"))

    def test_shared_build_changes_run_every_module(self):
        tasks = self.tasks("build.gradle.kts", "gradle/libs.versions.toml")
        for name in self.modules:
            self.assertIn(affected.module_tasks(self.modules)[name], tasks)
        self.assertIn(":toolGate", tasks)

    def test_tool_changes_run_only_their_tests(self):
        self.assertEqual([":commentRatchet", ":commentToolTest"], self.tasks("tools/comments/comments.py"))
        self.assertEqual([":releaseWorkflowTest", ":versionToolTest"], self.tasks("tools/update/version.py"))
        self.assertEqual([":releaseWorkflowTest"], self.tasks(".github/workflows/release-apk.yml"))
        self.assertEqual([":affectedToolTest"], self.tasks("tools/testing/affected.py"))

    def test_no_changes_runs_every_test(self):
        self.assertEqual(sorted(set(affected.module_tasks(self.modules).values()) | {":toolGate"}), self.tasks())


if __name__ == "__main__":
    unittest.main()
