"""Fails when a screen gains a caption of eight or more words.

    python3 tools/checks/captions.py check | update
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SOURCES = "composeApp/src/commonMain/kotlin/app/pokeplan/ui"
BUDGET = "composeApp/src/jvmTest/resources/copy-budget.txt"
AT_LEAST = 250
LONG = 8

READING = {
    "screens/Help.kt", "WhatsNew.kt", "world/StoryPlayer.kt", "world/StoryCues.kt", "screens/Cutscenes.kt", "screens/Onboarding.kt",
    "world/SkyBarks.kt", "world/SafariVoice.kt", "screens/Credits.kt",
}
ANSWERS = (
    "contentDescription", "stateDescription", "onClickLabel", "onLongClickLabel", "say(", "Report(", "error", "takes =", "reject",
    "Confirm(", '"Delete', '"Erase', '"Remove', "throw ", "require(", "check(", "Log.", "println", "copy-ok",
)
LITERAL = re.compile(r'"((?:[^"\\]|\\.)*)"')
TEMPLATE = re.compile(r"\$\{[^}]*\}|\$[A-Za-z_][A-Za-z0-9_.]*")


def words(text):
    return sum(any(c.isalpha() for c in word) for word in TEMPLATE.sub("x", text).split())


def long_captions(lines):
    found, in_comment = [], False
    for number, raw in enumerate(lines, 1):
        line = raw.strip()
        if line.startswith("/*"):
            in_comment = True
        skip = in_comment or line.startswith(("//", "*"))
        if "*/" in line:
            in_comment = False
        if skip or any(answer in raw for answer in ANSWERS):
            continue
        caption = next((text for text in LITERAL.findall(raw) if words(text) >= LONG), None)
        if caption is not None:
            found.append((number, caption))
    return found


def read_budget(path):
    rows = (line.split(" ", 1) for line in path.read_text(encoding="utf-8").splitlines() if line.strip())
    return {name: int(count) for count, name in rows}


def run(root, command="check", at_least=AT_LEAST):
    source, budget_file = root / SOURCES, root / BUDGET
    files = {p.relative_to(source).as_posix(): p for p in source.rglob("*.kt")}
    if len(files) < at_least:
        return [f"Only {len(files)} Kotlin files under {SOURCES}, expected at least {at_least}: the folder moved, so nothing was checked"]
    gone = sorted(READING - files.keys()) if at_least else []
    if gone:
        return [f"These reading pages moved or are gone, correct READING: {', '.join(gone)}"]
    found = {name: long_captions(p.read_text(encoding="utf-8").splitlines()) for name, p in files.items() if name not in READING}
    budget = read_budget(budget_file)
    if command == "update":
        budget = {name: min(len(found.get(name, [])), allowed) for name, allowed in budget.items()}
        rows = [f"{count} {name}\n" for name, count in sorted(budget.items()) if count]
        budget_file.write_bytes("".join(rows).encode("utf-8"))
    problems = []
    for name in sorted(found.keys() | budget.keys()):
        captions, allowed = found.get(name, []), budget.get(name, 0)
        if len(captions) > allowed:
            problems.append(f"{name}: {len(captions)} captions of {LONG} or more words, {allowed} allowed. Cut them, or fix the layout that needs them")
            problems += [f'  {name}:{number}: "{caption}"' for number, caption in captions]
        elif len(captions) < allowed:
            problems.append(f"{name}: {len(captions)} long captions, but {allowed} allowed. Run python3 tools/checks/captions.py update")
    return problems


if __name__ == "__main__":
    command = sys.argv[1] if len(sys.argv) > 1 else "check"
    if command not in ("check", "update"):
        sys.exit("usage: captions.py check | update")
    result = run(ROOT, command)
    print("\n".join(result), file=sys.stderr, end="\n" if result else "")
    sys.exit(1 if result else 0)
