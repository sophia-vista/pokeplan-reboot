#!/usr/bin/env python3
"""The sounds the owner picked from Emerald: played from a pret/pokeemerald checkout by the rules of the game's sound engine, into assets/sfx.

    python3 -I tools/sprites/render_emerald_sfx.py CHECKOUT
    python3 -I tools/sprites/render_emerald_sfx.py CHECKOUT FOLDER se_success mus_level_up ...

The first form writes every clip in SOUNDS and its line in assets/sfx/provenance.tsv. The second plays any song of the game into FOLDER, to listen to.
Checked with pret/pokeemerald d2e25d26. Every pick and its moment in the game: docs/pokelife/MODULES/CONTESTS.md and docs/decisions/tools.md.
"""
import re
import struct
import subprocess
import sys
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parents[2]
SFX = ROOT / "assets" / "sfx"
SOUNDS = {
    "focus-start": ("se_ball_open", "a Poké Ball opens"),
    "focus-lock": ("se_pin", "someone notices you"),
    "egg-get": ("se_egg_hatch", "the shell cracks open"),
    "calm-start": ("se_m_heal_bell", "Heal Bell"),
    "long-press": ("se_win_open", "the Start menu opens"),
    "pin": ("se_ball_bounce_1", "a ball or berry drops"),
    "move-app": ("se_rg_card_flip", "the Trainer Card turns over"),
    "uninstall-warn": ("se_pc_off", "the Pokédex closes"),
    "to-pc": ("se_pc_on", "the PC switches on"),
    "good-mark": ("se_success", "a good hit in the Berry Blender, a combo in a Contest"),
    "applause": ("se_m_encore2", "the Contest crowd goes wild"),
    "star": ("se_exp_max", "a star in a Contest"),
    "contest-lost": ("mus_too_bad", "the Contest crowd is bored"),
    "goal": ("mus_slots_win", "a win at the slots"),
    "logged": ("se_use_item", "an item is used"),
    "bought": ("se_shop", "buying at the Poké Mart"),
    "berries": ("mus_obtain_berry", "Berries are picked"),
    "caught": ("se_rg_ball_click", "the ball clicks shut"),
    "egg-shake": ("se_ball", "the Egg cracks"),
    "evolved": ("mus_evolved", "the evolution is done"),
    "shiny": ("se_shiny", "a shiny Pokémon sparkles"),
    "region-open": ("se_unlock", "a Gym's barrier opens"),
    "hit": ("se_effective", "a normal hit"),
    "hit-strong": ("se_super_effective", "a super effective hit"),
    "hit-weak": ("se_not_effective", "a hit that is not very effective"),
    "faint": ("se_faint", "a Pokémon faints"),
    "battle-won": ("mus_victory_trainer", "a Trainer is beaten"),
    "battle-lost": ("se_arena_timeup2", "time runs out in the Battle Arena"),
}
HZ = 59.7275
SR = 262144
OUT = 32000
QUIET = 1.0 / 512
LONG = 4.5
FADE = 1.1
SCALE = [2147483648, 2275179671, 2410468894, 2553802834, 2705659852, 2866546760, 3037000500, 3217589947, 3408917802, 3611622603, 3826380858, 4053909305]
CGB = [-2004, -1891, -1785, -1685, -1591, -1501, -1417, -1337, -1262, -1192, -1125, -1062]
NOISE = [s << 4 | r for s in range(13, 0, -1) for r in (7, 6, 5, 4)] + [7, 6, 5, 4, 3, 2, 1, 0]
WAVE_LEVEL = [0, 0] + [0.25] * 4 + [0.5] * 4 + [0.75] * 4 + [1, 1]
DUTY = [np.array([int(c) for c in d]) * 2.0 - 1 for d in ("00000001", "10000001", "10000111", "01111110")]


def lfsr(bits):
    state, tap, out = (1 << bits) - 1, bits - 2, []
    for _ in range((1 << bits) - 1):
        out.append(1.0 if state & 1 else -1.0)
        bit = (state ^ state >> 1) & 1
        state = state >> 1 | bit << bits - 1
    return np.array(out), tap


NOISES = {0: lfsr(15)[0], 1: lfsr(7)[0]}


class Data:
    pcm, frames, master = 224, 7, 13

    def __init__(self, root):
        self.root = Path(root)
        sound = self.root / "sound"
        paths = lambda name: dict(re.findall(r'(\w+)::[^\n]*\s+\.incbin "([^"]+)"', (sound / name).read_text()))
        self.sample_paths, self.wave_paths = paths("direct_sound_data.inc"), paths("programmable_wave_data.inc")
        self.samples, self.groups, self.splits = {}, {}, {}
        for f in sorted((sound / "voicegroups").rglob("*.inc")):
            self.read_groups(f.read_text())
        for block in re.split(r"^keysplit ", (sound / "keysplit_tables.inc").read_text(), flags=re.M)[1:]:
            head, *rows = [r.strip() for r in block.splitlines() if r.strip() and not r.strip().startswith("@")]
            name, _, start = head.partition(",")
            table, last = {}, int(start or 0)
            for row in rows:
                index, end = map(int, re.findall(r"\d+", row))
                table.update({k: index for k in range(last, end)})
                last = end
            self.splits["keysplit_" + name.strip()] = table
        self.config = {}
        for line in (sound / "songs" / "midi" / "midi.cfg").read_text().splitlines():
            if ":" in line:
                name, flags = line.split(":", 1)
                self.config[name.removesuffix(".mid").strip()] = flags.split()

    def read_groups(self, text):
        current = None
        for line in text.splitlines():
            line = line.split("@")[0].strip()
            if line.startswith("voice_group"):
                name, _, start = line[len("voice_group"):].partition(",")
                current = ({}, [int(start or 0)])
                self.groups["voicegroup_" + name.strip()] = current[0]
            elif line.startswith(("voice_", "cry")) and current:
                kind, _, rest = line.partition(" ")
                current[0][current[1][0]] = (kind, [a.strip() for a in rest.split(",")])
                current[1][0] += 1

    def sample(self, name):
        if name not in self.samples:
            raw = (self.root / self.sample_paths[name].replace(".bin", ".wav")).read_bytes()
            chunks, at = {}, 12
            while at + 8 <= len(raw):
                kind, size = struct.unpack_from("<4sI", raw, at)
                chunks[kind] = raw[at + 8:at + 8 + size]
                at += 8 + size + (size & 1)
            rate = struct.unpack_from("<I", chunks[b"fmt "], 4)[0]
            pitch = struct.unpack("<I", chunks[b"agbp"])[0] if b"agbp" in chunks else rate * 1024
            pcm = np.frombuffer(chunks[b"data"], np.uint8).astype(float) - 128
            smpl, loop = chunks.get(b"smpl", b""), None
            if len(smpl) >= 60 and struct.unpack_from("<I", smpl, 28)[0]:
                loop = struct.unpack_from("<I", smpl, 44)[0]
            if b"agbl" in chunks:
                pcm = pcm[:struct.unpack("<I", chunks[b"agbl"])[0]]
            self.samples[name] = pitch / 1024.0, pcm, loop
        return self.samples[name]

    def wave(self, name):
        raw = (self.root / self.wave_paths[name]).read_bytes()[:16]
        return np.array([n for b in raw for n in (b >> 4, b & 15)]) / 7.5 - 1

    def song(self, name):
        flags = self.config[name]
        value = lambda letter, default: next((f[2:] for f in flags if f.startswith("-" + letter)), default)
        raw = (self.root / "sound" / "songs" / "midi" / f"{name}.mid").read_bytes()
        volume, per_beat = int(value("V", 127)), 48 if "-X" in flags else 24
        tracks, tempos = read_midi(raw, volume, per_beat)
        return tracks, [(t, v * per_beat // 24 // 2 * 2) for t, v in tempos], self.groups["voicegroup" + value("G", "_dummy")], volume, int(value("R", 0))


def read_midi(raw, volume, per_beat):
    division = struct.unpack_from(">H", raw, 12)[0]
    at, tracks, tempos = 14, [], []
    while at + 8 <= len(raw):
        size = struct.unpack_from(">I", raw, at + 4)[0]
        end, at, now, status = at + 8 + size, at + 8, 0, 0
        channels = {}

        def number():
            nonlocal at
            v = 0
            while True:
                b = raw[at]
                at += 1
                v = v << 7 | b & 127
                if b < 128:
                    return v
        while at < end:
            now += number()
            if raw[at] >= 128:
                status = raw[at]
                at += 1
            tick = per_beat * now // division
            if status == 255:
                kind = raw[at]
                at += 1
                size = number()
                if kind == 0x51:
                    tempos.append((tick, round(60000000 / int.from_bytes(raw[at:at + size], "big"))))
                at += size
                continue
            if status in (0xF0, 0xF7):
                at += number()
                continue
            kind, a = status >> 4, raw[at]
            b = raw[at + 1] if kind not in (12, 13) else 0
            at += 1 if kind in (12, 13) else 2
            events, held = channels.setdefault(status & 15, ([], {}))
            if kind == 9 and b:
                held.setdefault(a, []).append((now, b))
            elif kind in (8, 9):
                if held.get(a):
                    start, velocity = held[a].pop(0)
                    velocity = min(127, (velocity + 3) // 4 * 4)
                    gate = max(1, per_beat * (now - start) // division)
                    events.append((per_beat * start // division, 5, "note", a, velocity, gate))
            elif kind == 11:
                events.append((tick, 3, "control", a, b, 0))
            elif kind == 12:
                events.append((tick, 2, "voice", a, 0, 0))
            elif kind == 14:
                events.append((tick, 4, "control", 256, b, 0))
        at = end
        for _, (events, _) in sorted(channels.items()):
            if any(e[2] == "note" for e in events):
                events.sort(key=lambda e: (e[0], e[1], e[3] if e[1] == 5 else 0))
                tracks.append(events)
    return tracks, sorted(tempos)


class Track:
    def __init__(self, events, index, volume):
        self.events, self.index, self.master, self.at = events, index, volume, 0
        self.vol, self.pan, self.bend, self.range, self.tune, self.voice = volume, 0, 0, 2, 0, None
        self.mod, self.speed, self.kind, self.delay, self.wait, self.phase, self.wobble = 0, 22, 0, 0, 0, 0, 0
        self.command, self.echo, self.echo_length = 0, 0, 0

    def control(self, number, value):
        if number == 1:
            self.mod = value
            self.wobble = self.wobble if value else 0
        elif number == 7:
            self.vol = value * self.master // 127
        elif number == 10:
            self.pan = value - 64
        elif number == 20:
            self.range = value
        elif number == 21:
            self.speed = value
            self.wobble = self.wobble if value else 0
        elif number == 22:
            self.kind = value
        elif number == 24:
            self.tune = value - 64
        elif number == 26:
            self.delay = value
        elif number == 30:
            self.command = value
        elif number in (29, 31) and self.command in (8, 9):
            setattr(self, "echo" if self.command == 8 else "echo_length", value)
        elif number == 256:
            self.bend = value - 64

    def sway(self):
        if not self.speed or not self.mod:
            return
        if self.wait:
            self.wait -= 1
            return
        self.phase = self.phase + self.speed & 255
        swing = self.phase if self.phase < 64 else self.phase - 256 if self.phase >= 192 else 128 - self.phase
        self.wobble = self.mod * swing >> 6

    def volumes(self):
        x = self.vol * 64 >> 5
        if self.kind == 1:
            x = x * (self.wobble + 128) >> 7
        y = max(-128, min(127, 2 * self.pan + (self.wobble if self.kind == 2 else 0)))
        return (127 - y) * x >> 8, (y + 128) * x >> 8

    def pitch(self):
        return (self.tune + self.bend * self.range) * 4 + (16 * self.wobble if self.kind == 0 else 0)


class Note:
    def __init__(self, data, track, key, velocity, gate, group):
        self.track, self.velocity, self.gate, self.side = track, velocity, gate, 0
        self.size, self.master = data.pcm, data.master
        kind, args = group[track.voice]
        if kind.startswith("voice_keysplit"):
            whole = kind == "voice_keysplit_all"
            sub = data.groups[args[0]]
            kind, args = sub[key if whole else data.splits[args[1]][key]]
            if whole:
                key = int(args[0])
                self.side = int(args[1]) * 2 - 128 if int(args[1]) else 0
        self.key, self.kind, self.args = key, kind, args
        self.attack, self.decay, self.sustain, self.release = map(int, args[-4:])
        self.pcm = kind.startswith("voice_directsound")
        self.channel = None if self.pcm else 0 if "square_1" in kind else 1 if "square_2" in kind else 2 if "wave" in kind else 3
        self.stage, self.level, self.stopped, self.dead, self.fresh = "attack", 0, False, False, True
        self.position, self.count, self.goal, self.hold, self.shadow = 0.0, 0, 0, 0, None
        self.echo, self.echo_length = track.echo, track.echo_length
        if self.pcm:
            self.rate, self.wave, self.loop = data.sample(args[2])
        elif self.channel == 2:
            self.wave = data.wave(args[2])
        else:
            self.duty, self.sweep = int(args[-5]), int(args[2]) if self.channel == 0 else 0

    def loudness(self):
        left, right = self.track.volumes()
        return min(255, self.velocity * (127 - self.side) * left >> 14), min(255, self.velocity * (128 + self.side) * right >> 14)

    def pitched(self):
        x = self.track.pitch()
        return max(0, self.key + (x >> 8)), x & 255

    def step_pcm(self):
        if self.fresh:
            self.fresh = False
            if self.stopped:
                self.dead = True
                return
            self.level = 0
        elif self.stage == "echo":
            self.echo_length -= 1
            if self.echo_length <= 0:
                self.dead = True
            return
        elif self.stopped:
            self.level = self.level * self.release >> 8
            if self.level <= self.echo:
                self.fade()
            return
        elif self.stage == "decay":
            self.level = self.level * self.decay >> 8
            if self.level <= self.sustain:
                self.level = self.sustain
                self.stage = "sustain"
                if not self.sustain:
                    self.fade()
            return
        if self.stage == "attack":
            self.level += self.attack
            if self.level >= 255:
                self.level, self.stage = 255, "decay"

    def fade(self):
        self.level = self.echo
        if self.echo:
            self.stage = "echo"
        else:
            self.dead = True

    def step_cgb(self, twice):
        left, right = self.loudness()
        self.goal = min(15, (left + right) // 16)
        self.floor = self.goal * self.sustain + 15 >> 4
        if self.fresh:
            self.fresh = False
            if self.stopped:
                self.dead = True
                return
            if self.attack:
                self.level, self.count = 0, self.attack
            else:
                self.peak()
            if self.stage == "echo" or self.dead:
                return
        elif self.stage == "echo":
            self.echo_length -= 1
            self.dead = self.echo_length <= 0
            return
        elif self.stopped and self.stage != "release":
            if not self.release:
                self.quiet()
                return
            self.stage, self.count = "release", self.release
        elif self.count == 0:
            self.turn()
        self.count -= 1
        if twice and not self.dead and self.stage != "echo":
            if self.count == 0:
                self.turn()
            self.count -= 1

    def turn(self):
        if self.stage == "release":
            self.level -= 1
            if self.level <= 0:
                self.quiet()
            else:
                self.count = self.release
        elif self.stage == "sustain":
            self.level, self.count = self.floor, 7
        elif self.stage == "decay":
            self.level -= 1
            if self.level <= self.floor:
                self.settle()
            else:
                self.count = self.decay
        else:
            self.level += 1
            if self.level >= self.goal:
                self.peak()
            else:
                self.count = self.attack

    def peak(self):
        self.stage, self.count = "decay", self.decay
        if self.decay:
            self.level = self.goal
        else:
            self.settle()

    def settle(self):
        if not self.sustain:
            self.quiet()
        else:
            self.stage, self.level, self.count = "sustain", self.floor, 7

    def quiet(self):
        self.level = self.goal * self.echo + 255 >> 8
        if self.level:
            self.stage = "echo"
        else:
            self.dead = True

    def pcm_frame(self):
        if self.kind == "voice_directsound_no_resample":
            step = 1.0
        else:
            key, fine = self.pitched()
            step = self.rate * 2 ** ((key + fine / 256 - 60) / 12) / (self.size * HZ)
        at, size = self.position + np.arange(self.size) * step, len(self.wave)
        self.position += self.size * step
        if self.loop is not None:
            span = size - self.loop
            at = np.where(at >= size, self.loop + (at - self.loop) % span, at)
            alive, following = np.ones(self.size), lambda i: np.where(i + 1 >= size, self.loop, np.minimum(i + 1, size - 1))
        else:
            alive, following = (at < size) * 1.0, lambda i: np.minimum(i + 1, size - 1)
            self.dead = self.dead or self.position >= size
        i = np.minimum(at.astype(int), size - 1)
        f = at - at.astype(int)
        sound = (self.wave[i] * (1 - f) + self.wave[following(i)] * f) * alive
        level = self.master * self.level >> 4
        left, right = self.loudness()
        return sound * (left * level >> 8) / 256, sound * (right * level >> 8) / 256

    def cgb_frame(self, n):
        key, fine = self.pitched()
        if self.channel == 3:
            code = NOISE[max(0, min(59, key - 21))]
            rate = 524288 / ((code & 7) or 0.5) / 2 ** ((code >> 4) + 1)
            table = NOISES[self.duty & 1]
        else:
            if key <= 35:
                key, fine = 0, 0
            else:
                key = min(130, key - 36)
            reg = lambda k: CGB[k % 12] >> k // 12
            x = reg(key) + (fine * (reg(key + 1) - reg(key)) >> 8) + 2048
            if self.channel == 0 and self.sweep & 7 and self.sweep >> 4 & 7:
                return self.swept(n, x)
            rate = (2097152 if self.channel == 2 else 1048576) / (2048 - x)
            table = self.wave if self.channel == 2 else DUTY[self.duty & 3]
        at = self.position + np.arange(n) * rate / SR
        self.position = (self.position + n * rate / SR) % len(table)
        return table[at.astype(int) % len(table)] * self.gain()

    def swept(self, n, x):
        if self.shadow is None:
            self.shadow, self.since = x, 0
        every, out = (self.sweep >> 4 & 7) * SR // 128, np.zeros(n)
        table, at = DUTY[self.duty & 3], 0
        while at < n and self.shadow < 2048:
            run = min(n - at, every - self.since)
            rate = 1048576 / (2048 - self.shadow)
            out[at:at + run] = table[(self.position + np.arange(run) * rate / SR).astype(int) % 8]
            self.position = (self.position + run * rate / SR) % 8
            at, self.since = at + run, self.since + run
            if self.since >= every:
                self.since = 0
                change = self.shadow >> (self.sweep & 7)
                self.shadow = max(0, self.shadow - change) if self.sweep & 8 else self.shadow + change
        return out * self.gain()

    def gain(self):
        return WAVE_LEVEL[min(15, self.level)] if self.channel == 2 else self.level / 15


def play(data, name, seconds=8.0):
    events, tempos, group, volume, reverb = data.song(name)
    tracks = [Track(e, i, volume) for i, e in enumerate(events)]
    size, frames = data.pcm, data.frames
    notes, cgb = [], [None] * 4
    counter, tick, tempo, c15 = 0, 0, 150, 0
    mixed, echo = [], np.zeros((frames, 2, size))
    edges = np.round(np.arange(int(seconds * HZ) + 2) * SR / HZ).astype(int)
    for frame in range(int(seconds * HZ)):
        counter += tempo
        while counter >= 150:
            counter -= 150
            for value in [v for t, v in tempos if t == tick]:
                tempo = value
            for track in tracks:
                for note in notes:
                    if note.track is track and not note.dead and note.gate:
                        note.gate -= 1
                        note.stopped = note.stopped or not note.gate
                while track.at < len(track.events) and track.events[track.at][0] <= tick:
                    _, _, kind, a, b, c = track.events[track.at]
                    track.at += 1
                    if kind == "voice":
                        track.voice = a
                    elif kind == "control":
                        track.control(a, b)
                    elif track.voice in group:
                        note = Note(data, track, a, b, c, group)
                        if note.channel is not None:
                            old = cgb[note.channel]
                            if old and not old.dead:
                                if not old.stopped and old.track.index < track.index:
                                    continue
                                old.dead = True
                            cgb[note.channel] = note
                        if track.delay:
                            track.wobble = 0
                        track.wait = track.delay
                        notes.append(note)
                track.sway()
            tick += 1
        c15 = c15 - 1 if c15 else 14
        n = edges[frame + 1] - edges[frame]
        slot, after = frame % frames, (frame + 1) % frames
        pcm = np.tile((echo[slot].sum(0) + echo[after].sum(0)) * reverb / 512, (2, 1))
        out = np.zeros((2, n))
        for note in notes:
            if note.dead:
                continue
            if note.pcm:
                note.step_pcm()
                if not note.dead:
                    pcm += np.array(note.pcm_frame())
            else:
                note.step_cgb(c15 == 0)
                if not note.dead:
                    left, right = note.loudness()
                    sound = note.cgb_frame(n) / 4
                    hard = right // 2 >= left or left // 2 >= right
                    out[0] += sound * (not hard or left > right)
                    out[1] += sound * (not hard or right > left)
        echo[slot] = pcm
        out += pcm[:, np.arange(n) * size // n] / 128
        mixed.append(out)
        notes = [x for x in notes if not x.dead]
        if not notes and all(t.at >= len(t.events) for t in tracks) and np.abs(echo).max() < 1:
            break
    return np.concatenate(mixed, axis=1).mean(axis=0)


def write(sound, path, peak=0.7, codec=("-c:a", "libvorbis", "-q:a", "3")):
    loud = np.nonzero(np.abs(sound) > QUIET)[0]
    sound = sound[:loud[-1] + 1] if len(loud) else sound
    if len(sound) >= LONG * SR:
        sound = sound[:int((LONG + 0.1) * SR)].copy()
        sound[-int(FADE * SR):] *= np.linspace(1, 0, int(FADE * SR))
    filters = f"highpass=f=20,lowpass=f=14000,aresample={OUT}"
    run = lambda extra, data: subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ac", "1", "-ar", str(SR), "-i", "-", "-af", filters, *extra], input=data, capture_output=True, check=True).stdout
    raw = sound.astype("<f4").tobytes()
    top = float(np.abs(np.frombuffer(run(["-f", "f32le", "-"], raw), "<f4")).max()) or 1.0
    filters += f",volume={peak / top:.4f}"
    run([*codec, str(path)], raw)


def main():
    data = Data(sys.argv[1])
    if len(sys.argv) > 2:
        folder = Path(sys.argv[2])
        folder.mkdir(parents=True, exist_ok=True)
        for name in sys.argv[3:]:
            write(play(data, name), folder / f"{name}.ogg")
        return
    for name, (song, _) in SOUNDS.items():
        write(play(data, song), SFX / f"{name}.ogg")
    table = SFX / "provenance.tsv"
    rows = [r for r in table.read_text(encoding="utf-8").splitlines() if r.split("\t")[0] not in SOUNDS]
    rows += [f"{name}\t{song}\towner-picked (Emerald: {moment}, pret/pokeemerald)" for name, (song, moment) in SOUNDS.items()]
    table.write_text("\n".join(rows) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
