import pathlib
from PIL import Image

ASSETS = pathlib.Path(__file__).resolve().parents[2] / 'assets'
WIDTH = 360
HEIGHT = 128


def crop(path, left, top):
    return Image.open(ASSETS / path).convert('RGBA').crop((left, top, left + WIDTH, top + HEIGHT))


SCENES = {
    'base-today': Image.open(ASSETS / 'rescue-maps' / 'TEAM_BASE_EEVEE_CONSTRUCTION.png').convert('RGBA').crop((96, 92, 456, 300)),
    'base-chores': crop('rescue-maps/TEAM_BASE_INSIDE_PIKACHU_FINAL.png', 60, 170),
    'base-stock': crop('rescue-maps/POKEMON_SQUARE.png', 155, 412),
    'base-shopping': crop('rescue-maps/POKEMON_SQUARE.png', 120, 196),
}


def dining_hall():
    image = Image.open(ASSETS / 'sky-maps' / 'G01P06A.png').convert('RGBA')
    left, top = (image.width - WIDTH) // 2, image.height // 2 - 40
    return image.crop((left, top, left + WIDTH, top + HEIGHT))


SCENES['base-recipes'] = dining_hall()
for name, image in SCENES.items():
    image.save(ASSETS / 'scenes' / f'{name}.png', optimize=True)
