#!/usr/bin/env python3
import io
import re
import subprocess
import sys
import tokenize

BASELINE = "config/comment-baseline.txt"
SKIPPED = ()
EXTENSIONS = (".kt", ".kts", ".java", ".py", ".sh", ".sq", ".sqm", ".yml", ".yaml", ".xml")
ALLOWED = re.compile(r"copy-ok|noinspection|language=|shellcheck|type: ignore|noqa|^#!|^# -\*-")


def c_like(text, nested):
    spans, stack, i, n, depth = [], [], 0, len(text), 0
    mode = "code"
    while i < n:
        two, three = text[i:i + 2], text[i:i + 3]
        if mode == "code":
            if two == "//":
                end = text.find("\n", i)
                end = n if end < 0 else end
                spans.append((i, end))
                i = end
            elif two == "/*":
                j, level = i + 2, 1
                while j < n and level:
                    if nested and text[j:j + 2] == "/*":
                        level, j = level + 1, j + 2
                    elif text[j:j + 2] == "*/":
                        level, j = level - 1, j + 2
                    else:
                        j += 1
                spans.append((i, j))
                i = j
            elif three == '"""':
                mode, i = "raw", i + 3
            elif text[i] == '"':
                mode, i = "string", i + 1
            elif text[i] == "'":
                j = i + 1
                while j < n and text[j] not in "'\n":
                    j += 2 if text[j] == "\\" else 1
                i = j + 1
            elif text[i] == "`":
                j = text.find("`", i + 1)
                i = n if j < 0 else j + 1
            else:
                if stack and text[i] == "{":
                    depth += 1
                elif stack and text[i] == "}":
                    if depth == 0:
                        mode, depth = stack.pop()
                    else:
                        depth -= 1
                i += 1
        elif nested and two == "${":
            stack.append((mode, depth))
            mode, depth, i = "code", 0, i + 2
        elif mode == "string":
            if text[i] == "\\":
                i += 2
            else:
                if text[i] in '"\n':
                    mode = "code"
                i += 1
        elif three == '"""':
            i += 3
            while i < n and text[i] == '"':
                i += 1
            mode = "code"
        else:
            i += 1
    return spans


def hashes(text, marker):
    spans, offset, quote = [], 0, ""
    for line in text.split("\n"):
        i = 0
        while i < len(line):
            ch = line[i]
            if quote:
                if ch == "\\" and quote == '"':
                    i += 1
                elif ch == quote:
                    quote = ""
            elif ch in "\"'" and (marker == "--" or i == 0 or line[i - 1] in " \t=([{:,$"):
                quote = ch
            elif line.startswith(marker, i) and (marker == "--" or i == 0 or line[i - 1] in " \t;"):
                spans.append((offset + i, offset + len(line)))
                break
            elif ch == "\\":
                i += 1
            i += 1
        offset += len(line) + 1
    return spans


def python_spans(text):
    starts = [0]
    for line in text.split("\n"):
        starts.append(starts[-1] + len(line) + 1)
    return [
        (starts[t.start[0] - 1] + t.start[1], starts[t.end[0] - 1] + t.end[1])
        for t in tokenize.generate_tokens(io.StringIO(text).readline)
        if t.type == tokenize.COMMENT
    ]


def spans_of(path, text):
    if path.endswith((".kt", ".kts")):
        found = c_like(text, True)
    elif path.endswith(".java"):
        found = c_like(text, False)
    elif path.endswith(".py"):
        found = python_spans(text)
    elif path.endswith((".sq", ".sqm")):
        found = hashes(text, "--")
    elif path.endswith(".xml"):
        found = [m.span() for m in re.finditer(r"<!--.*?-->", text, re.S)]
    else:
        found = hashes(text, "#")
    return [(a, b) for a, b in found if not ALLOWED.search(text[a:b])]


def lines_of(path, text):
    lines = set()
    for a, b in spans_of(path, text):
        first = text.count("\n", 0, a) + 1
        lines.update(range(first, first + text[a:b].rstrip("\n").count("\n") + 1))
    return sorted(lines)


def code_only(path, text):
    for a, b in reversed(spans_of(path, text)):
        text = text[:a] + " " + text[b:]
    return "\n".join(line.rstrip() for line in text.split("\n") if line.strip() not in ("", "{}"))


def stripped(path, text):
    marks = "\0"
    for a, b in reversed(spans_of(path, text)):
        text = text[:a] + marks + "\n" * text[a:b].count("\n") + marks + text[b:]
    out, dropped = [], False
    for line in text.split("\n"):
        if marks in line:
            line = re.sub("\0(\\s*\0)*", "", line).rstrip()
            if not line:
                dropped = True
                continue
        if dropped and not line.strip() and (not out or not out[-1].strip() or out[-1].rstrip().endswith(("{", "("))):
            continue
        if dropped and out and not out[-1].strip() and line.strip().startswith(("}", ")")):
            out.pop()
        dropped = False
        out.append(line)
    return "\n".join(out)


def strip(paths):
    for path in paths:
        text = read(path)
        after = stripped(path, text)
        if after != text:
            with open(path, "w", encoding="utf-8") as f:
                f.write(after)
    return 0


def git(*args):
    return subprocess.check_output(["git", *args], text=True, encoding="utf-8", errors="replace")


def sources():
    listed = git("ls-files", "--cached", "--others", "--exclude-standard").split("\n")
    return [p for p in listed if p.endswith(EXTENSIONS) and not p.startswith(SKIPPED)]


def read(path):
    try:
        with open(path, encoding="utf-8") as f:
            return f.read()
    except FileNotFoundError:
        return None


def counts():
    result = {}
    for path in sources():
        text = read(path)
        if text is not None:
            found = len(lines_of(path, text))
            if found:
                result[path] = found
    return result


def baseline():
    text = read(BASELINE)
    if text is None:
        return None
    return {path: int(count) for count, path in (line.split(" ", 1) for line in text.split("\n") if line)}


def write(values):
    with open(BASELINE, "w", encoding="utf-8") as f:
        f.writelines(f"{values[path]} {path}\n" for path in sorted(values))


def check():
    allowed = baseline() or {}
    found = counts()
    over = {p: c for p, c in found.items() if c > allowed.get(p, 0)}
    for path, count in sorted(over.items()):
        print(f"{path}: {count} comment lines, {allowed.get(path, 0)} allowed", file=sys.stderr)
    if over:
        print("No new code comments. Record a reason in docs/decisions/ instead (/delete-comment).", file=sys.stderr)
    stale = {p: found.get(p, 0) for p in allowed if found.get(p, 0) < allowed[p]}
    for path, count in sorted(stale.items()):
        print(f"{path}: {count} comment lines, but {allowed[path]} allowed", file=sys.stderr)
    if stale:
        print("Comments were removed: lower the limits with python3 tools/comments/comments.py update.", file=sys.stderr)
    if not sources():
        print("No source files found, so nothing was checked.", file=sys.stderr)
        return 1
    return 1 if over or stale else 0


def update():
    now, old = counts(), baseline()
    write(now if old is None else {p: min(c, old[p]) for p, c in now.items() if p in old})
    print(f"{sum(now.values())} comment lines in {len(now)} files")
    return 0


def show(paths):
    for path in paths:
        text = read(path)
        numbers = lines_of(path, text)
        if not numbers:
            continue
        lines = text.split("\n")
        print(f"=== {path}")
        previous = None
        for number in numbers:
            if previous is not None and number != previous + 1:
                print("--")
            print(f"{number}: {lines[number - 1].strip()}")
            previous = number
    return 0


def verify(base):
    changed = git("diff", "--name-only", "--diff-filter=M", base).split("\n")
    bad = []
    for path in changed:
        if path.endswith(EXTENSIONS) and not path.startswith(SKIPPED):
            before, after = git("show", f"{base}:{path}"), read(path)
            if code_only(path, before) != code_only(path, after):
                bad.append(path)
    for path in bad:
        print(f"code changed: {path}")
    print(f"{len(bad)} files with code changes")
    return 1 if bad else 0


if __name__ == "__main__":
    command, rest = sys.argv[1] if len(sys.argv) > 1 else "check", sys.argv[2:]
    if command == "check":
        sys.exit(check())
    if command == "update":
        sys.exit(update())
    if command == "show":
        sys.exit(show(rest or sorted(counts())))
    if command == "strip":
        if not rest:
            sys.exit("strip needs the files to clean")
        sys.exit(strip(rest))
    if command == "verify":
        sys.exit(verify(rest[0] if rest else "origin/main"))
    if command == "count":
        values = counts()
        print(f"{sum(values.values())} comment lines in {len(values)} files")
        sys.exit(0)
    sys.exit("usage: comments.py check | update | show [files] | strip files | verify [base] | count")
