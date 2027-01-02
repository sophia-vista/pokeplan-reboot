import argparse
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

IGNORED_PREFIXES = ("docs/", ".githooks/", ".claude/", ".agents/", ".idea/", ".vscode/")
IGNORED_FILES = {"AGENTS.md", "CLAUDE.md", "README.md", "CHANGELOG.md", "VERSION", ".gitignore", "local.properties", "gradlew", "gradlew.bat"}
BUILD_FILES = {"build.gradle.kts", "settings.gradle.kts", "gradle.properties"}
TEST_SOURCE = re.compile(r"/src/(?:[^/]*Test|test)/")
TEST_CLASS_PATH = re.compile(r"^(?P<module>[^/]+)/src/(?:[^/]*Test|test)/kotlin/(?P<path>.+)\.kt$")
PACKAGE = re.compile(r"^\s*package\s+([\w.]+)", re.M)
FILTER_MODULES = {"composeApp", "androidApp"}


def git(root, *args):
    result = subprocess.run(["git", *args], cwd=root, capture_output=True, text=True)
    return result.stdout.splitlines() if result.returncode == 0 else None


def changed_files(root, base=None):
    if base is None:
        base = "origin/main" if git(root, "rev-parse", "--verify", "--quiet", "origin/main") is not None else "HEAD"
    merge_base = git(root, "merge-base", "HEAD", base)
    if merge_base is None:
        return None
    files = git(root, "diff", "--no-renames", "--name-only", merge_base[0])
    untracked = git(root, "ls-files", "--others", "--exclude-standard")
    if files is None or untracked is None:
        return None
    return sorted(set(files) | set(untracked))


def graph(root):
    settings = (root / "settings.gradle.kts").read_text(encoding="utf-8")
    modules = re.findall(r'include\(":([\w-]+)"\)', settings)
    deps = {
        name: set(re.findall(r'project\(":([\w-]+)"\)', (root / name / "build.gradle.kts").read_text(encoding="utf-8")))
        for name in modules
    }
    dependents = {name: set() for name in modules}
    for name, used in deps.items():
        for dependency in used:
            if dependency in dependents:
                dependents[dependency].add(name)
    return modules, dependents


def module_tasks(modules):
    return {name: (":androidApp:testDebugUnitTest" if name == "androidApp" else f":{name}:jvmTest") for name in modules}


def test_class(root, path):
    match = TEST_CLASS_PATH.match(path)
    if not match:
        return None
    source = root / path
    if not source.is_file():
        return None
    stem = Path(match["path"]).name
    if not stem.endswith("Test"):
        return None
    text = source.read_text(encoding="utf-8")
    package = PACKAGE.search(text)
    if package is None or re.findall(r"\bclass\s+(\w+)", text) != [stem]:
        return None
    return f"{package.group(1)}.{stem}"


def affected_selection(root, changed, modules, dependents):
    all_tasks = set(module_tasks(modules).values()) | {":toolGate"}
    if not changed:
        return sorted(all_tasks), {}
    tasks = set()
    main_modules = set()
    test_modules = set()
    all_modules = False
    for path in changed:
        path = path.replace("\\", "/")
        if path.startswith("changes/"):
            tasks.add(":versionToolTest")
            continue
        if path in IGNORED_FILES or path.startswith(IGNORED_PREFIXES) or ("/" not in path and path.endswith(".md")):
            continue
        if path in BUILD_FILES or path.startswith("gradle/"):
            all_modules = True
            tasks.add(":toolGate")
            continue
        if path.startswith("config/comment-baseline.txt"):
            tasks.add(":commentRatchet")
            continue
        if path.startswith(".github/workflows/"):
            tasks.add(":releaseWorkflowTest")
            continue
        if path.startswith("tools/"):
            if path.startswith("tools/update/"):
                tasks.update({":versionToolTest", ":releaseWorkflowTest"})
            elif path.startswith("tools/comments/"):
                tasks.update({":commentRatchet", ":commentToolTest"})
            elif path.startswith("tools/checks/"):
                tasks.update({":captionCheck", ":checksToolTest"})
            elif path.startswith("tools/testing/"):
                tasks.add(":affectedToolTest")
            elif path.startswith(("tools/assets/", "tools/sprites/")):
                for name in closure({"composeApp"}, dependents):
                    main_modules.add(name)
            else:
                all_modules = True
                tasks.add(":toolGate")
            continue
        if path == "assets-manifest.tsv" or path.startswith(("assets/", "rip/")):
            for name in closure({"composeApp"}, dependents):
                main_modules.add(name)
            continue
        matched = next((name for name in modules if path.startswith(name + "/")), None)
        if matched is None:
            all_modules = True
            tasks.add(":toolGate")
            continue
        if TEST_SOURCE.search(path):
            test_modules.add(matched)
        else:
            for name in closure({matched}, dependents):
                main_modules.add(name)
    for name in main_modules | test_modules:
        tasks.add(module_tasks(modules)[name])
    filters = {}
    for name in test_modules - main_modules:
        if name not in FILTER_MODULES:
            continue
        classes = [test_class(root, path.replace("\\", "/")) for path in changed if path.replace("\\", "/").startswith(name + "/")]
        if classes and all(classes):
            filters[name] = sorted(set(classes))
    if all_modules:
        tasks.update(all_tasks)
        filters = {}
    return sorted(tasks), filters


def affected_tasks(root, changed, modules, dependents):
    return affected_selection(root, changed, modules, dependents)[0]


def closure(start, dependents):
    seen = set(start)
    queue = list(start)
    while queue:
        name = queue.pop(0)
        for dependent in dependents.get(name, ()):
            if dependent not in seen:
                seen.add(dependent)
                queue.append(dependent)
    return seen


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base")
    parser.add_argument("--gradle-args", action="store_true")
    args = parser.parse_args()
    changed = changed_files(ROOT, args.base)
    modules, dependents = graph(ROOT)
    if changed is None:
        tasks, filters = sorted(set(module_tasks(modules).values()) | {":toolGate"}), {}
    else:
        tasks, filters = affected_selection(ROOT, changed, modules, dependents)
    for task in tasks:
        print(task)
    for name, classes in sorted(filters.items()):
        if args.gradle_args:
            print(f"-PtestFilter.{name}={','.join(classes)}")
        else:
            print(f"@filter:{name}={','.join(classes)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
