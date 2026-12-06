#!/usr/bin/env python3
"""The game's ground emotes, copied from the ripped effect animations (`rip/sky/effects`) into `assets/status/`.

The names are the ones the game's cutscene scripts give `SetEffect` (`EFFECT_JOYOUS` and so on); each name's number indexes
`EFFECT_ANIMATION_INFO` in overlay 10 (28-byte rows: kind, file, ?, animation, sound, ?), which says which animation of
`EFFECT/effect.bin` plays. All of these are rows of effect file 1, the emote file, except hearts (file 51). `emotes.tsv` keeps each
one's frame size, anchor and frame lengths in 1/60 s, so the launcher floats the strip where the game does: the anchor sits on the
Pokémon's head point.

    python3 -I tools/sprites/cut_sky_emotes.py

Run `tools/sprites/extract_sky_effects.py` first (it needs the owner's ROM, which is never committed).
"""
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RIP = ROOT / "rip" / "sky" / "effects"
OUT = ROOT / "assets" / "status"

# name: (script constant, effect file, animation)
EMOTES = {
    "joyous": ("EFFECT_JOYOUS", 1, 2),
    "shocked": ("EFFECT_SHOCKED", 1, 3),
    "sweat-drop": ("EFFECT_SWEAT_DROP", 1, 4),
    "laughing": ("EFFECT_LAUGHING", 1, 5),
    "angry": ("EFFECT_ANGRY", 1, 6),
    "sweat-sides": ("EFFECT_SWEAT_DROPS_FROM_BOTH_SIDES_MEDIUM", 1, 7),
    "eating": ("EFFECT_EATING", 1, 21),
    "hearts": ("EFFECT_HEARTS", 51, 0),
}


def main():
    table = {}
    for line in (RIP / "effects.tsv").read_text(encoding="utf-8").splitlines()[1:]:
        r = line.split("\t")
        table[(int(r[0]), int(r[1]))] = r
    rows = []
    for name, (const, file, anim) in EMOTES.items():
        r = table[(file, anim)]
        shutil.copyfile(RIP / f"fx-{file:03d}-{anim:02d}.png", OUT / f"sky-{name}.png")
        rows.append("\t".join([name, const, str(file), str(anim), r[2], r[3], r[4], r[5], r[6], r[7]]))
    header = "name\tconstant\tfile\tanimation\tframes\twidth\theight\torigin_x\torigin_y\tticks\n"
    (OUT / "emotes.tsv").write_text(header + "\n".join(rows) + "\n", encoding="utf-8")
    print(len(rows), "emotes")


if __name__ == "__main__":
    main()
