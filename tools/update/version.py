#!/usr/bin/env python3
"""Version numbers and changelog fragments.

`next` prints the version the release workflow publishes for HEAD. `newest` fails when a version is already published
from a commit HEAD does not contain. `collect` turns the fragments in `changes/` into
`CHANGELOG.md` sections, one per published version, and deletes them. `notes` prints the newest versions from both, the
one being built included, for the app's "What's new".

A fragment is `changes/<name>.md`: a first line `feature` or `fix`, then the changelog bullets.
"""
from __future__ import annotations

import argparse
import re
import subprocess
import sys
from pathlib import Path

TAG = re.compile(r"^v(\d+)\.(\d+)\.(\d+)$")
PLAIN = re.compile(r"^(\d+)\.(\d+)\.(\d+)$")


def git(root: Path, *args: str) -> str:
    return subprocess.run(["git", "-C", str(root), *args], check=True, capture_output=True, text=True).stdout


def versions(tags: str) -> list[tuple[int, int, int]]:
    return sorted(tuple(map(int, m.groups())) for m in map(TAG.match, tags.split()) if m)


def text(version: tuple[int, int, int]) -> str:
    return ".".join(map(str, version))


def fragments(root: Path) -> list[Path]:
    return sorted(p for p in (root / "changes").glob("*.md") if p.name != "README.md")


def kind(path: Path) -> str:
    first = path.read_text(encoding="utf-8").split("\n", 1)[0].strip()
    if first not in ("feature", "fix"):
        sys.exit(f"{path}: the first line must be 'feature' or 'fix', got '{first}'")
    return first


def published_in(root: Path, path: Path) -> list[tuple[int, int, int]]:
    added = git(root, "log", "--first-parent", "--diff-merges=first-parent", "--diff-filter=A", "--no-patch", "--format=%H", "--", str(path.relative_to(root))).split()
    return versions(git(root, "tag", "--contains", added[-1])) if added else []


def next_version(root: Path) -> str:
    here = versions(git(root, "tag", "--points-at", "HEAD"))
    if here:
        return text(here[-1])
    floor_match = PLAIN.match((root / "VERSION").read_text(encoding="utf-8").strip())
    if floor_match is None:
        sys.exit("VERSION must be MAJOR.MINOR.PATCH")
    floor = tuple(map(int, floor_match.groups()))
    published = versions(git(root, "tag", "--list", "v*"))
    if not published or floor > published[-1]:
        return text(floor)
    major, minor, patch = published[-1]
    added = git(root, "diff", "--name-only", "--diff-filter=A", f"v{text(published[-1])}", "HEAD", "--", "changes").split()
    new = [root / name for name in added]
    if any(kind(p) == "feature" for p in new if p.is_file() and p.name != "README.md"):
        return text((major, minor + 1, 0))
    return text((major, minor, patch + 1))


def require_newest(root: Path) -> None:
    published = versions(git(root, "tag", "--list", "v*"))
    if not published:
        return
    tag = f"v{text(published[-1])}"
    found = subprocess.run(["git", "-C", str(root), "merge-base", "--is-ancestor", tag, "HEAD"], capture_output=True, text=True)
    if found.returncode == 1:
        sys.exit(f"{tag} is already published from a commit this one does not contain. Run the workflow on the newest main instead.")
    found.check_returncode()


def notes(root: Path, limit: int) -> str:
    sections: dict[tuple[int, int, int], list[str]] = {}
    for part in re.split(r"(?m)^(?=## )", (root / "CHANGELOG.md").read_text(encoding="utf-8")):
        head, _, body = part.partition("\n")
        match = PLAIN.match(head.removeprefix("## ").strip())
        if head.startswith("## ") and match:
            sections[tuple(map(int, match.groups()))] = [body.strip()]
    upcoming = tuple(map(int, next_version(root).split(".")))
    for path in fragments(root):
        kind(path)
        published = published_in(root, path)
        body = path.read_text(encoding="utf-8").split("\n", 1)[1].strip()
        sections.setdefault(published[0] if published else upcoming, []).append(body)
    return "".join(f"## {text(v)}\n\n" + "\n".join(sections[v]) + "\n\n" for v in sorted(sections, reverse=True)[:limit])


def collect(root: Path, write: bool) -> str:
    sections: dict[tuple[int, int, int], list[str]] = {}
    used = []
    for path in fragments(root):
        kind(path)
        published = published_in(root, path)
        if not published:
            continue
        body = path.read_text(encoding="utf-8").split("\n", 1)[1].strip()
        sections.setdefault(published[0], []).append(body)
        used.append(path)
    out = "".join(f"## {text(v)}\n\n" + "\n".join(sections[v]) + "\n\n" for v in sorted(sections, reverse=True))
    if write and used:
        changelog = root / "CHANGELOG.md"
        old = changelog.read_text(encoding="utf-8")
        at = old.index("\n## ") + 1
        changelog.write_text(old[:at] + out + old[at:], encoding="utf-8")
        for path in used:
            path.unlink()
    return out


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("command", choices=["next", "newest", "collect", "notes"])
    parser.add_argument("--write", action="store_true", help="collect: update CHANGELOG.md and delete the fragments")
    parser.add_argument("--limit", default=10, type=int, help="notes: how many versions")
    parser.add_argument("--root", default=Path(__file__).resolve().parents[2], type=Path)
    args = parser.parse_args()
    if args.command == "next":
        print(next_version(args.root))
    elif args.command == "newest":
        require_newest(args.root)
    else:
        print(notes(args.root, args.limit) if args.command == "notes" else collect(args.root, args.write), end="")
    return 0


if __name__ == "__main__":
    sys.exit(main())
