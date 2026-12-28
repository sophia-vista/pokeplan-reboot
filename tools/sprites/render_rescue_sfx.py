#!/usr/bin/env python3
"""Red Rescue Team's sound effects, played from a pret/pmd-red checkout by the rules of the game's sound engine.

    python3 tools/sprites/render_rescue_sfx.py CHECKOUT
    python3 tools/sprites/render_rescue_sfx.py CHECKOUT FOLDER [ID ...]

The first form writes every clip in SOUNDS and TRAPS into assets/sfx, the lines of SOUNDS in provenance.tsv (those of TRAPS say where the game's code plays each) and the sound of a finished timer for Android. The second writes FOLDER/ID.ogg for each id, or for every effect, to listen to. An id is the number the game passes to its sound functions; names() gives the game's own name for it.
Checked with pret/pmd-red b75098a5.
"""
import re
import sys
from pathlib import Path

import numpy as np

from render_emerald_sfx import SFX, play, write

SOUNDS = {
    "level-up": (200, "a Pokémon grows a level"),
    "hit": (609, "a normal hit"),
    "hit-strong": (610, "a super effective hit"),
    "hit-weak": (608, "a hit that is not very effective"),
    "treasure": (330, "an item is picked up"),
    "job-done": (203, "a job pays its reward"),
    "news": (213, "the Pelipper Post brings the news"),
    "research": (212, "an important item is received"),
    "next-stage": (340, "the stairs up are taken"),
    "caught": (204, "a Pokémon joins the team"),
    "evolved": (211, "a Pokémon evolves in a dungeon"),
    "battle-won": (52, "a dungeon is cleared"),
    "battle-lost": (51, "a dungeon run fails"),
    "focus-end": (202, "a Pokémon says goodbye"),
    "music-box": (214, "a Music Box plays"),
    "card": (333, "an item is put down"),
    "voltorb": (409, "a mine trap goes off"),
    "dig": (922, "a stone breaks"),
    "wave": (482, "a nasty shock in the story"),
    "gate-hit": (345, "something breaks"),
}
TRAPS = {
    "trap-spring": 348,
    "blown-away": 419,
    "trap-gust": 896,
    "trap-spin": 897,
    "trap-slumber": 898,
    "trap-poison": 899,
    "trap-slow": 852,
    "fell-asleep": 636,
    "sleep-status": 407,
    "poison-status": 846,
    "speed-down": 901,
    "warp-rise": 884,
}
TIMER = 648
RAW = SFX.parents[1] / "androidApp/src/main/res/raw"
FIRST_EFFECT = 200
LONGEST = 1200
KINDS = {0: "voice_directsound", 8: "voice_directsound_no_resample", 1: "voice_square_1", 2: "voice_square_2", 3: "voice_programmable_wave", 4: "voice_noise"}
CONTROLS = {0xBE: 7, 0xBF: 10, 0xC0: 256, 0xC1: 20, 0xC2: 21, 0xC3: 26, 0xC4: 1, 0xC5: 22, 0xC8: 24}
CLOCK = [*range(25), 28, 30, 32, 36, 40, 42, 44, 48, 52, 54, 56, 60, 64, 66, 68, 72, 76, 78, 80, 84, 88, 90, 92, 96]


def names(root):
    songs = sorted(set(re.findall(r"song seq_(\d+)", (Path(root) / "sound/song_table.inc").read_text())))
    return dict(zip(map(int, songs), re.findall(r'\{"([^"]*)", *\d+\}', (Path(root) / "src/sound_names.c").read_text())))


class Rescue:
    pcm, frames, master = 304, 5, 15

    def __init__(self, root):
        self.root = Path(root) / "sound"
        self.symbols, self.waves, self.labels = {}, {}, {}
        for name in ("MPlayDef.s", "VoiceDef.s"):
            for key, value in re.findall(r"^\s*\.equ\s+(\w+)\s*,\s*([^@\n]+)", (Path(root) / name).read_text(), re.M):
                self.symbols[key] = self.value(value)
        self.groups, self.splits = {}, {}
        for path in sorted((self.root / "voicegroups").glob("*.s")):
            data = self.assemble(path.read_text())[0]
            if path.stem.startswith("map_"):
                self.splits[path.stem] = data + data[-1:] * (128 - len(data))
            else:
                at, rows = 0, self.groups.setdefault(path.stem, {})
                while at < len(data):
                    size = 6 if data[at] & 0x40 else 9
                    rows[len(rows)] = self.voice(data[at:at + size])
                    at += size

    def value(self, text, more=()):
        text = re.sub(r"[A-Za-z_]\w*", lambda m: str(dict(more).get(m[0], self.symbols.get(m[0], m[0]))), text.strip())
        text = re.sub(r"\b0+(\d)", r"\1", text)
        return eval(text.replace("/", "//"), {"__builtins__": {}}) if re.fullmatch(r"[\dxa-fA-F+*/() -]+", text) else text

    def assemble(self, text):
        data, labels, local = [], {}, {}
        for line in text.splitlines():
            line = line.split("@")[0].strip()
            if m := re.match(r"(\w+):", line):
                labels[m[1]] = len(data)
            elif m := re.match(r"\.equ\s+(\w+)\s*,\s*(.+)", line):
                local[m[1]] = self.value(m[2], local)
            elif line.startswith(".byte"):
                data += [self.value(v, local) for v in line[5:].split(",")]
            elif line.startswith(".word"):
                data.append(self.value(line[5:], local))
        return data, labels

    def voice(self, row):
        kind, key, _, extra, what, *envelope = row
        if kind & 0x40:
            return "voice_keysplit", [what, envelope[0]]
        if kind & 0x80:
            return "voice_keysplit_all", [what]
        side = [extra & 127] if kind in (0, 8) and extra & 128 else [0]
        sweep = [extra] if kind & 7 == 1 else []
        return KINDS[kind if kind == 8 else kind & 7], [key, *side, *sweep, what, *envelope]

    def sample(self, name):
        if name not in self.waves:
            text = (self.root / "wave" / f"{name}.s").read_text()
            words = [int(w, 0) for w in re.findall(r"^\s*\.word\s+(\w+)", text, re.M)]
            pcm = np.array([int(v, 16) for row in re.findall(r"^\s*\.byte\s+([^@\n]+)", text, re.M) for v in row.split(",")], np.uint8).astype(np.int8).astype(float)
            self.waves[name] = words[0] / 1024.0, pcm[:words[2]], words[1] if "0x4000" in text.split(".word")[0] else None
        return self.waves[name]

    def wave(self, name):
        raw = self.assemble((self.root / "wave" / f"{name}.s").read_text())[0][:16]
        return np.array([n for b in raw for n in (b >> 4, b & 15)]) / 7.5 - 1

    def song(self, number):
        name = f"seq_{int(number):03d}"
        data, labels = self.assemble((self.root / "songs" / f"{name}.s").read_text())
        count, _, _, reverb, group, *starts = data[labels[name]:]
        tempos, tracks = [], []
        for start in starts[:count]:
            tracks.append(self.track(data, self.offsets(data), labels[start], labels, tempos))
        return tracks, sorted(tempos), self.groups[group], 127, reverb & 127

    @staticmethod
    def offsets(data):
        at, out = 0, {}
        for i, v in enumerate(data):
            out[at] = i
            at += 4 if isinstance(v, str) else 1
        return out

    def track(self, data, offsets, start, labels, tempos):
        byte = {i: at for at, i in offsets.items()}

        def target(text):
            label, _, more = text.partition("+")
            return offsets[byte[labels[label.strip()]] + (int(more, 0) if more else 0)]

        events, at, tick, running, key, velocity, stack, tied = [], start, 0, 0, 60, 127, [], {}
        while tick < LONGEST:
            v = data[at]
            if v >= 0x80:
                at += 1
                if v >= 0xBD:
                    running = v
            else:
                v = running
            if 0x80 <= v <= 0xB0:
                tick += CLOCK[v - 0x80]
            elif v in (0xB1, 0xB2):
                break
            elif v == 0xB3:
                stack.append(at + 1)
                at = target(data[at])
            elif v == 0xB4:
                at = stack.pop() if stack else at
            elif v in (0xBA, 0xBC):
                at += 1
            elif v == 0xBB:
                tempos.append((tick, data[at] * 2))
                at += 1
            elif v == 0xBD:
                events.append((tick, 0, "voice", data[at], 0, 0))
                at += 1
            elif v in CONTROLS:
                events.append((tick, 0, "control", CONTROLS[v], data[at], 0))
                at += 1
            elif v == 0xCE:
                if data[at] < 0x80:
                    key = data[at]
                    at += 1
                if key in tied:
                    i = tied.pop(key)
                    events[i] = (*events[i][:5], max(1, tick - events[i][0]))
            elif v >= 0xCF:
                gate = CLOCK[v - 0xCF] if v > 0xCF else 10 ** 6
                read = []
                while len(read) < 3 and data[at] < 0x80:
                    read.append(data[at])
                    at += 1
                key, velocity = (read + [key, velocity][len(read):])[:2] if len(read) < 2 else read[:2]
                if v == 0xCF:
                    tied[key] = len(events)
                events.append((tick, 0, "note", key, velocity, gate + (read[2] if len(read) > 2 else 0)))
            else:
                raise ValueError(f"command {v:#x}")
        return events


def main():
    root, *rest = sys.argv[1:]
    if not rest:
        data = Rescue(root)
        for name, (number, _) in SOUNDS.items():
            write(play(data, number), SFX / f"{name}.ogg")
        for name, number in TRAPS.items():
            write(play(data, number), SFX / f"{name}.ogg")
        write(play(data, TIMER), RAW / "pokelife_timer.ogg")
        table = SFX / "provenance.tsv"
        rows = [r for r in table.read_text(encoding="utf-8").splitlines() if r.split("\t")[0] not in SOUNDS]
        rows += [f"{name}\t{number}\towner-picked (Red Rescue Team: {moment}, pret/pmd-red)" for name, (number, moment) in SOUNDS.items()]
        table.write_text("\n".join(rows) + "\n", encoding="utf-8")
        return
    folder, *wanted = rest
    data, folder, known = Rescue(root), Path(folder), names(root)
    folder.mkdir(parents=True, exist_ok=True)
    for number in map(int, wanted) if wanted else [n for n in known if n >= FIRST_EFFECT]:
        write(play(data, number), folder / f"{number}.ogg")


if __name__ == "__main__":
    main()
