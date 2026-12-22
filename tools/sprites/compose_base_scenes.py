"""BASE's page scenes (REP-194): crops of Mystery Dungeon places already in assets/rescue-maps and assets/sky-maps.

No pixel is drawn here. Each crop keeps open ground at its bottom middle, where the lead stands.
Writes assets/scenes/base-*.png.
"""
import pathlib
from PIL import Image

ASSETS = pathlib.Path(__file__).resolve().parents[2] / 'assets'
WIDTH = 360
HEIGHT = 128


def crop(path, left, top):
    return Image.open(ASSETS / path).convert('RGBA').crop((left, top, left + WIDTH, top + HEIGHT))


SCENES = {
    'base-chores': crop('rescue-maps/TEAM_BASE_INSIDE_PIKACHU_FINAL.png', 60, 170),
    'base-stock': crop('rescue-maps/POKEMON_SQUARE.png', 155, 412),
    'base-shopping': crop('rescue-maps/POKEMON_SQUARE.png', 120, 196),
}


def dining_hall():
    image = Image.open(ASSETS / 'sky-maps' / 'G01P06A.png').convert('RGBA')
    # The long table sits a little below the middle of the room.
    left, top = (image.width - WIDTH) // 2, image.height // 2 - 40
    return image.crop((left, top, left + WIDTH, top + HEIGHT))


SCENES['base-recipes'] = dining_hall()
for name, image in SCENES.items():
    image.save(ASSETS / 'scenes' / f'{name}.png', optimize=True)
