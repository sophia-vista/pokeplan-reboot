"""LINK's four scenes (REP-191): crops of Rescue Team places already in assets/rescue-maps.

No pixel is drawn here. Each crop keeps open ground at its bottom middle, where the lead stands. The summit sunset is
narrower than a phone, so its two edge strips are mirrored outward. Writes assets/scenes/link-*.png.
"""
import pathlib
from PIL import Image, ImageOps

ASSETS = pathlib.Path(__file__).resolve().parents[2] / 'assets'
WIDTH = 360


def crop(name, left, top, height, width=WIDTH):
    return Image.open(ASSETS / 'rescue-maps' / f'{name}.png').convert('RGBA').crop((left, top, left + width, top + height))


def widen(image):
    pad = (WIDTH - image.width) // 2
    out = Image.new('RGBA', (WIDTH, image.height))
    out.paste(ImageOps.mirror(image.crop((0, 0, pad, image.height))), (0, 0))
    out.paste(image, (pad, 0))
    out.paste(ImageOps.mirror(image.crop((image.width - pad, 0, image.width, image.height))), (pad + image.width, 0))
    return out


SCENES = {
    'link-today': crop('FRIEND_AREA_BEAU_PLAINS', 60, 0, 208),
    'link-people': crop('POKEMON_SQUARE', 340, 226, 128),
    'link-memories': widen(crop('SUMMIT_SUNSET', 0, 186, 128, width=312)),
    'link-reminders': crop('PELIPPER_POST_OFFICE', 215, 196, 128),
}
for name, image in SCENES.items():
    image.save(ASSETS / 'scenes' / f'{name}.png', optimize=True)
