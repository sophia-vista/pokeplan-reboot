import importlib.util
import subprocess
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
        self.assertEqual([], self.tasks("docs/design.md", "README.md"))

    def test_a_changelog_fragment_runs_the_version_check(self):
        self.assertEqual([":versionToolTest"], self.tasks("changes/foo.md"))

    def test_a_check_script_runs_its_own_tests(self):
        self.assertEqual([":captionCheck", ":checksToolTest"], self.tasks("tools/checks/captions.py"))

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

    def test_test_only_change_selects_its_class(self):
        path = "composeApp/src/jvmTest/kotlin/app/PageTest.kt"
        source = self.root / path
        source.parent.mkdir(parents=True)
        source.write_text("package app\n\nclass PageTest\n", encoding="utf-8")
        tasks, filters = affected.affected_selection(self.root, [path], self.modules, self.dependents)
        self.assertEqual([":composeApp:jvmTest"], tasks)
        self.assertEqual({"composeApp": ["app.PageTest"]}, filters)

    def test_other_modules_keep_the_whole_task(self):
        path = "world-core/src/commonTest/kotlin/app/RegionTest.kt"
        source = self.root / path
        source.parent.mkdir(parents=True)
        source.write_text("package app\n\nclass RegionTest\n", encoding="utf-8")
        tasks, filters = affected.affected_selection(self.root, [path], self.modules, self.dependents)
        self.assertEqual([":world-core:jvmTest"], tasks)
        self.assertEqual({}, filters)

    def test_a_move_keeps_the_source_module_in_scope(self):
        def git(*args):
            subprocess.run(["git", *args], cwd=self.root, check=True, capture_output=True)

        git("init")
        source = self.root / "world-core/Rules.kt"
        source.write_text("class Rules")
        git("add", ".")
        git("-c", "user.name=Test", "-c", "user.email=test@example.org", "commit", "-m", "base")
        git("mv", "world-core/Rules.kt", "composeApp/Rules.kt")
        self.assertIn(":world-core:jvmTest", self.tasks(*affected.changed_files(self.root, "HEAD")))

    def test_two_test_classes_in_one_file_run_the_whole_module(self):
        path = "composeApp/src/jvmTest/kotlin/app/CardDaysTest.kt"
        source = self.root / path
        source.parent.mkdir(parents=True)
        source.write_text("package app\nclass CardDaysTest\nclass PercentTest\n")
        tasks, filters = affected.affected_selection(self.root, [path], self.modules, self.dependents)
        self.assertEqual([":composeApp:jvmTest"], tasks)
        self.assertEqual({}, filters)

    def test_shared_test_helper_runs_the_whole_module(self):
        path = "composeApp/src/jvmTest/kotlin/app/ScenePump.kt"
        source = self.root / path
        source.parent.mkdir(parents=True)
        source.write_text("package app\n\nclass ScenePump\n", encoding="utf-8")
        tasks, filters = affected.affected_selection(self.root, [path], self.modules, self.dependents)
        self.assertEqual([":composeApp:jvmTest"], tasks)
        self.assertEqual({}, filters)

    def test_production_change_does_not_narrow_a_test_change(self):
        path = "composeApp/src/jvmTest/kotlin/app/PageTest.kt"
        source = self.root / path
        source.parent.mkdir(parents=True)
        source.write_text("package app\n\nclass PageTest\n", encoding="utf-8")
        tasks, filters = affected.affected_selection(
            self.root, [path, "composeApp/src/commonMain/kotlin/app/Main.kt"], self.modules, self.dependents
        )
        self.assertIn(":composeApp:jvmTest", tasks)
        self.assertEqual({}, filters)


if __name__ == "__main__":
    unittest.main()
