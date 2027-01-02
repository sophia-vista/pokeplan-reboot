"""The quick checks before a push: changelog fragments, captions, comments and the asset list.

    python3 tools/checks/prepush.py
"""
import hashlib
import importlib.util
import subprocess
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


def packaged_paths():
    return {path.relative_to(ROOT).as_posix() for _, path in load("tools/assets/manifest.py").packaged()}


def main():
    changed = load("tools/testing/affected.py").changed_files(ROOT)
    if changed is None:
        print("Could not compare with origin/main, so the asset list was not checked.", file=sys.stderr)
    problems = fragment_problems(ROOT) + asset_problems(ROOT, changed or [], packaged_paths)
    print("\n".join(problems), file=sys.stderr, end="\n" if problems else "")
    failed = bool(problems)
    for script in ("tools/checks/captions.py", "tools/comments/comments.py"):
        failed |= subprocess.run([sys.executable, script, "check"], cwd=ROOT).returncode != 0
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
