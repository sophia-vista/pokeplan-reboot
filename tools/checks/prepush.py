"""The quick checks before a push: changelog fragments, captions, comments and the asset list.

    python3 tools/checks/prepush.py
"""
import hashlib
import importlib.util
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSET_FOLDERS = ("assets/", "androidApp/src/main/res/")


def load(path):
    spec = importlib.util.spec_from_file_location(Path(path).stem, ROOT / path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def fragment_problems(root):
    version = load("tools/update/version.py")
    problems = []
    for path in version.fragments(root):
        try:
            version.kind(path)
        except SystemExit as stop:
            problems.append(str(stop))
    return problems


def asset_problems(root, changed, packaged):
    assets = [path for path in changed if path.startswith(ASSET_FOLDERS)]
    if not assets:
        return []
    rows = (line.split("\t") for line in (root / "assets-manifest.tsv").read_text(encoding="utf-8").splitlines())
    listed = {row[7]: row[8] for row in rows if row[0] == "asset"}
    shipped = packaged()
    problems = []
    for path in assets:
        if path not in shipped:
            if path in listed:
                problems.append(f"{path}: listed but no longer packaged")
        elif path not in listed:
            problems.append(f"{path}: packaged but not listed")
        elif hashlib.sha256((root / path).read_bytes()).hexdigest() != listed[path]:
            problems.append(f"{path}: changed since it was listed")
    return problems + (["Run python3 -I tools/assets/manifest.py"] if problems else [])


def comment_problems(changed):
    comments = load("tools/comments/comments.py")
    allowed = comments.baseline() or {}
    problems = []
    for path in changed:
        text = comments.read(path) if path.endswith(comments.EXTENSIONS) and not path.startswith(comments.SKIPPED) else None
        if text is None:
            continue
        found = len(comments.lines_of(path, text))
        if found > allowed.get(path, 0):
            problems.append(f"{path}: {found} comment lines, {allowed.get(path, 0)} allowed. Record a reason in docs/decisions/ instead")
    return problems


def packaged_paths():
    return {path.relative_to(ROOT).as_posix() for _, path in load("tools/assets/manifest.py").packaged()}


def main():
    changed = load("tools/testing/affected.py").changed_files(ROOT)
    if changed is None:
        print("Could not compare with origin/main, so comments and the asset list were not checked.", file=sys.stderr)
        changed = []
    problems = fragment_problems(ROOT) + load("tools/checks/captions.py").run(ROOT) + comment_problems(changed) + asset_problems(ROOT, changed, packaged_paths)
    print("\n".join(problems), file=sys.stderr, end="\n" if problems else "")
    return 1 if problems else 0


if __name__ == "__main__":
    os.chdir(ROOT)
    sys.exit(main())
