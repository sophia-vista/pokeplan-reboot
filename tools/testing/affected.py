import argparse
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

IGNORED_PREFIXES = ("docs/", "changes/", ".claude/", ".agents/", ".idea/", ".vscode/")
IGNORED_FILES = {"AGENTS.md", "CLAUDE.md", "README.md", "CHANGELOG.md", "VERSION", ".gitignore", "local.properties", "gradlew", "gradlew.bat"}
BUILD_FILES = {"build.gradle.kts", "settings.gradle.kts", "gradle.properties"}
TEST_SOURCE = re.compile(r"/src/(?:[^/]*Test|test)/")


def git(root, *args):
    result = subprocess.run(["git", *args], cwd=root, capture_output=True, text=True)
    return result.stdout.splitlines() if result.returncode == 0 else None


def changed_files(root, base=None):
    if base is None:
        base = "origin/main" if git(root, "rev-parse", "--verify", "--quiet", "origin/main") is not None else "HEAD"
    merge_base = git(root, "merge-base", "HEAD", base)
    if merge_base is None:
        return None
    files = git(root, "diff", "--name-only", merge_base[0])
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


def affected_tasks(root, changed, modules, dependents):
    if not changed:
        return sorted(module_tasks(modules).values())
    tasks = set()
    all_modules = False
    for path in changed:
        path = path.replace("\\", "/")
        if path in IGNORED_FILES or (path.startswith(IGNORED_PREFIXES)) or ("/" not in path and path.endswith(".md")):
            continue
        if path in BUILD_FILES or path.startswith("gradle/"):
            all_modules = True
            tasks.update({":commentRatchet", ":versionToolTest", ":releaseWorkflowTest", ":commentToolTest", ":affectedToolTest"})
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
            elif path.startswith("tools/testing/"):
                tasks.add(":affectedToolTest")
            elif path.startswith(("tools/assets/", "tools/sprites/")):
                for name in closure({"composeApp"}, dependents):
                    tasks.add(module_tasks(modules)[name])
            else:
                all_modules = True
                tasks.update({":versionToolTest", ":releaseWorkflowTest", ":commentToolTest", ":affectedToolTest", ":commentRatchet"})
            continue
        if path == "assets-manifest.tsv" or path.startswith(("assets/", "rip/")):
            for name in closure({"composeApp"}, dependents):
                tasks.add(module_tasks(modules)[name])
            continue
        matched = next((name for name in modules if path.startswith(name + "/")), None)
        if matched is None:
            all_modules = True
            tasks.update({":versionToolTest", ":releaseWorkflowTest", ":commentToolTest", ":affectedToolTest", ":commentRatchet"})
            continue
        if TEST_SOURCE.search(path):
            tasks.add(module_tasks(modules)[matched])
        else:
            for name in closure({matched}, dependents):
                tasks.add(module_tasks(modules)[name])
    if all_modules:
        tasks.update(module_tasks(modules).values())
    return sorted(tasks)


def closure(start, dependents):
    seen = set(start)
    queue = list(start)
    while queue:
        name = queue.pop()
        for dependent in dependents.get(name, ()):
            if dependent not in seen:
                seen.add(dependent)
                queue.append(dependent)
    return seen


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base")
    args = parser.parse_args()
    changed = changed_files(ROOT, args.base)
    modules, dependents = graph(ROOT)
    tasks = affected_tasks(ROOT, changed, modules, dependents) if changed is not None else sorted(module_tasks(modules).values())
    for task in tasks:
        print(task)


if __name__ == "__main__":
    main()
