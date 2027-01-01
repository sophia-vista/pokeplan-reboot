#!/usr/bin/env python3
"""Writes assets-manifest.tsv: every packaged asset with its source, creators, licence, rights status and checksum.

    python3 -I tools/assets/manifest.py

PACKAGED mirrors prepareComposeAssets in composeApp/build.gradle.kts; AssetManifestTest fails when the two differ.
"""
import collections
import fnmatch
import hashlib
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'assets'
OUT = ROOT / 'assets-manifest.tsv'
RES = 'androidApp/src/main/res'
VERSION = 1


def read(path):
    return (ROOT / path).read_text(encoding='utf-8')


def first_column(path):
    return {line.split('\t')[0] for line in read(path).splitlines() if line.strip() and not line.startswith('#')}


def script_keys(path, start):
    block = read(path).split(start, 1)[1].split('}', 1)[0]
    return set(re.findall(r"""^\s*['"]([a-z0-9-]+)['"]\s*:|[{,]\s*['"]([a-z0-9-]+)['"]\s*:""", block, re.M))


def names(path, start):
    return {a or b for a, b in script_keys(path, start)}


def gradle_list(start, end):
    text = read('composeApp/build.gradle.kts')
    return re.findall(r'"([^"]+)"', text.split(start, 1)[1].split(end, 1)[0])


PINS = {
    'pokeapi-sprites': '7a7d66b1620e646f69afd48dc1273da9033ede9c',
    'pokeapi-cries': 'b3a9044bb839b5e3152aaa536c7b463a0fcf0140',
}

GAME = 'Nintendo, Game Freak, Creatures'
MYSTERY = 'Chunsoft, Nintendo'
PRIVATE = ('private use only', 'private-use')
UNKNOWN = ('unknown', 'unknown')

SOURCES = {
    'spritecollab': ('https://github.com/PMDCollab/SpriteCollab @ cf6c95f, 709f2e3, 6ecdf17', 'CC BY-NC 4.0', 'non-commercial'),
    'spritecollab-keeper': ('https://github.com/PMDCollab/SpriteCollab sprite/0352/0001 (master, 24 December 2026, not pinned)', 'CC BY-NC 4.0', 'non-commercial'),
    'spritecollab-derived-shiny': ('SpriteCollab sheets recoloured by tools/sprites/derive_shiny.py from PokeAPI stills', 'CC BY-NC 4.0', 'non-commercial'),
    'pokeapi-sprites': (f'https://github.com/PokeAPI/sprites @ {PINS["pokeapi-sprites"]}', *PRIVATE),
    'pokeapi-cries': (f'https://github.com/PokeAPI/cries @ {PINS["pokeapi-cries"]}', *PRIVATE),
    'showdown-sprites': ('https://play.pokemonshowdown.com/sprites/gen5 (live site, not pinned)', *PRIVATE),
    'showdown-backdrops': ('https://github.com/smogon/pokemon-showdown-client @ ab4b77b', *UNKNOWN),
    'emerald': ('https://github.com/pret/pokeemerald @ 9103e52', *PRIVATE),
    'map-kanto': ('https://github.com/pret/pokefirered @ ce6406d', *PRIVATE),
    'map-johto': ('https://github.com/pret/pokecrystal @ 3c813b0', *PRIVATE),
    'map-hoenn': ('https://github.com/pret/pokeemerald @ 731ad5b', *PRIVATE),
    'map-sinnoh': ('https://github.com/pret/pokeplatinum @ c668969', *PRIVATE),
    'join-avenue': ('https://github.com/fuddlesworth/pokebw2 @ 0d9be10', *PRIVATE),
    'poke-pelago': ('https://archives.bulbagarden.net File:Isle_*.png and Pelago bean icon (27 December 2026, not pinned), game marks painted out', *PRIVATE),
    'galar-league': ('https://archives.bulbagarden.net File:Turffield_Stadium_SwSh.png, Hammerlocke_Stadium_battlefield.png and the Galar badge images (27 December 2026, not pinned)', *PRIVATE),
    'hisui-village': ('https://archives.bulbagarden.net File:Jubilife_Village_Map.png (27 December 2026, not pinned), cropped to the south road', *PRIVATE),
    'battle-maison': ('https://github.com/pret/pokeemerald @ d2e25d2', *PRIVATE),
    'showdown-sim': ('https://www.npmjs.com/package/@pkmn/sim 0.11.3, bundled by tools/paldea', 'MIT', 'open-licence'),
    'paldea-pictures': ('https://archives.bulbagarden.net Scarlet and Violet pictures (27 December 2026, not pinned), cropped', *PRIVATE),
    'platinum-mining': ('https://github.com/pret/pokeplatinum @ fe02bc64', *PRIVATE),
    'heartgold-athlon': ('https://github.com/pret/pokeheartgold @ 8b64f1e', *PRIVATE),
    'pmd-red': ('https://github.com/pret/pmd-red @ 013475a', *PRIVATE),
    'rescue-rom': ('Red Rescue Team (USA), owner\'s ROM', *PRIVATE),
    'sky-rom': ('Explorers of Sky (USA), owner\'s ROM', *PRIVATE),
    'rescue-sound-dump': ('Red Rescue Team sound dump, not in the repository', *PRIVATE),
    'pokemon-assets': ('https://github.com/hexparrot/pokemon-assets @ 2386d43 (MIT covers the package, not the game art)', *PRIVATE),
    'pkhex': ('https://github.com/kwsch/PKHeX @ bfe89c7 (GPL-3 covers the package, not the game art)', *PRIVATE),
    'pokesprite': ('https://github.com/msikma/pokesprite misc/ribbon (master, 23 December 2026, not pinned)', *PRIVATE),
    'pixelarticons': ('https://github.com/halfmage/pixelarticons @ c9ecc2d', 'MIT', 'open-licence'),
    'cooking-library': ('PokéLife original cooking library, authored in this repository', 'private use only', 'private-use'),
    'fusion-pixel': ('@fontsource package of Fusion Pixel Font 12px Proportional SC', 'SIL OFL 1.1', 'open-licence'),
    'dialogue-font': ('Rip of the game\'s dialogue font', *PRIVATE),
    'owner-rips': ('Owner\'s rips from Explorers of Sky and Rescue Team', *PRIVATE),
    'spriters-effects': ('The Spriters Resource, Explorers of Sky attack effects', *PRIVATE),
    'spriters-tiles': ('The Spriters Resource, Explorers of Sky tileset sheets (tools/tiles/cut_tiles.py)', *PRIVATE),
    'item-sheet': ('Owner\'s item sheet', *PRIVATE),
    'weather-sheets': ('Owner\'s Rescue Team sheets in assets/weather/source', *PRIVATE),
    'status-sheets': ('Owner\'s sheet.png and sheet2.png (tools/sprites/cut_status.py); origin not recorded', *UNKNOWN),
    'app-icon': ('Android launcher icon; origin not recorded', *UNKNOWN),
    'unrecorded': ('not recorded', *UNKNOWN),
}


def top(folder, *patterns):
    return sorted(p for p in (ASSETS / folder).iterdir() if p.is_file() and any(fnmatch.fnmatchcase(p.name, x) for x in patterns))


def packaged():
    items = {p.name for p in top('items', '*.png')}
    for path in top('items', '*.png'):
        name = path.name
        if not name.endswith('-berry.png') and (not name.endswith('-mail.png') or name.removesuffix('-mail.png') in ('grass', 'bloom', 'wave', 'tropic', 'air', 'snow', 'flame', 'space')):
            yield f'files/items/{name}', path
    for stem in gradle_list('from(rootProject.file("assets/items-all")) { include(listOf(', ').map'):
        if f'{stem}.png' not in items:
            yield f'files/items/{stem}.png', ASSETS / 'items-all' / f'{stem}.png'

    plain = [
        ('sprites', ['*.png'], 'files/sprites'),
        ('cosmetic', ['*.png', 'manifest.tsv'], 'files/cosmetic'),
        ('backgrounds', ['*.png'], 'files/backgrounds'),
        ('npc', ['*.png'], 'files/npc'),
        ('athlon', ['*.png'], 'files/athlon'),
        ('types', ['*.png'], 'files/types'),
        ('ribbons', ['*.png'], 'files/ribbons'),
        ('badges', [f'{n}.png' for n in range(1, 41)], 'files/badges'),
        ('hoenn/plots', ['*.png'], 'files/hoenn/plots'),
        ('pixelarticons', ['*.png'], 'files/pixelarticons'),
        ('scenes', ['*.png'], 'files/scenes'),
        ('showdown', ['*.png'], 'files/showdown'),
        ('world', ['*.png'], 'files/world'),
        ('world/fx', ['*.png', '*.tsv'], 'files/world/fx'),
        ('contest-fx', ['*.png', '*.tsv'], 'files/contest-fx'),
        ('move-fx', ['*.png', '*.tsv'], 'files/move-fx'),
        ('pmd-items', ['*.png'], 'files/pmditems'),
        ('tiles', ['*.png'], 'files/tiles'),
        ('underground', ['*.png'], 'files/underground'),
        ('safari', ['*.png'], 'files/safari'),
        ('avenue', ['*.png'], 'files/avenue'),
        ('maison', ['*.png'], 'files/maison'),
        ('paldea', ['*.png', '*.js'], 'files/paldea'),
        ('pelago', ['*.png'], 'files/pelago'),
        ('galar', ['*.png'], 'files/galar'),
        ('hisui', ['*.png'], 'files/hisui'),
        ('cries', ['*.ogg'], 'files/cries'),
        ('water', ['*.png'], 'files/water'),
        ('weather', ['*.png', 'ramps.tsv'], 'files/weather'),
        ('fonts', ['*.ttf'], 'font'),
        ('fonts', ['pmd-dialogue.*'], 'files/fonts'),
        ('cooking', ['*.json'], 'files/cooking'),
    ]
    for folder, patterns, into in plain:
        for path in top(folder, *patterns):
            yield f'{into}/{path.name}', path

    skipped = {'pokemon-center.ogg', 'drawer-open.ogg', 'drawer-close.ogg', 'reminder.ogg', 'timer-done.ogg'}
    for path in top('sfx', '*.ogg'):
        if path.name not in skipped:
            yield f'files/sfx/{path.name}', path
    for path in top('sky-sfx', 'jingle-mission-success.ogg', 'jingle-decent-sentry-duty.ogg', 'jingle-team-charm-jingle.ogg'):
        yield f'files/sfx/{path.name}', path
    for path in top('status', '*.png'):
        if path.name not in ('sheet.png', 'sheet2.png'):
            yield f'files/status/{path.name}', path

    pmd_forms = first_column('assets/pmd/pmd.tsv')
    for path in top('animated', '*.png', '*.tsv'):
        if path.suffix != '.png' or path.stem.removesuffix('-shiny') not in pmd_forms:
            yield f'files/animated/{path.name}', path
    for path in sorted((ASSETS / 'pmd').rglob('*')):
        if path.is_file() and path.suffix in ('.png', '.tsv'):
            yield f'files/pmd/{path.relative_to(ASSETS / "pmd").as_posix()}', path

    def renamed(name):
        return name.lower().replace('_', '-')

    for path in top('rescue-maps', 'FRIEND_AREA_*.png'):
        yield f'files/rescue-maps/{path.name}', path
    for path in top('rescue-maps', 'TEAM_BASE_*_BASIC.png', 'TEAM_BASE_*_CONSTRUCTION.png', 'TEAM_BASE_*_FINAL.png',
                    'POKEMON_SQUARE.png', 'SQUARE.png', 'MAKUHITA_DOJO.png', 'PELIPPER_POST_OFFICE.png'):
        yield f'files/world/{renamed(path.name)}', path
    for name in gradle_list('val storyRescueMaps = arrayOf(', ').map'):
        yield f'files/maps/{renamed(name + ".png")}', ASSETS / 'rescue-maps' / f'{name}.png'
    for name in gradle_list('val storySkyMaps = arrayOf(', ').map'):
        yield f'files/maps/sky-{name.lower()}.png', ASSETS / 'sky-maps' / f'{name}.png'
    yield 'files/maps-collision/pokemon-square.txt', ASSETS / 'rescue-maps/collision/POKEMON_SQUARE.txt'
    for name in ('T00P01', 'T01P01A', 'T01P02A'):
        yield f'files/maps-collision/sky-{name.lower()}.txt', ASSETS / f'sky-maps/collision/{name}.txt'

    for path in sorted((ROOT / RES).rglob('*')):
        if path.suffix in ('.png', '.ogg', '.webp', '.jpg', '.ttf'):
            yield f'android/{path.relative_to(ROOT / RES).as_posix()}', path


class Classifier:
    def __init__(self):
        self.sprite_credits = dict(l.split('\t', 1) for l in read('assets/pmd/credits.tsv').splitlines() if '\t' in l)
        self.portrait_credits = {f[0]: f[3] for f in (l.split('\t') for l in read('assets/pmd/portraits/portraits.tsv').splitlines()) if len(f) > 3}
        self.derived = {f[0]: f[1].split(',') for f in (l.split('\t') for l in read('assets/pmd/derived-shiny.tsv').splitlines()) if len(f) > 1}
        self.items = first_column('assets/items-all/all-items.tsv') | first_column('assets/items/manifest.tsv') | first_column('assets/items/berries-mail.tsv')
        self.item_hashes = {l.split('\t')[-1] for f in ('assets/items-all/all-items.tsv', 'assets/items/berries-mail.tsv') for l in read(f).splitlines()}
        self.badges = first_column('assets/badges/manifest.tsv')
        self.sprites = first_column('assets/sprites/manifest.tsv')
        self.cosmetic = first_column('assets/cosmetic/manifest.tsv')
        self.showdown = first_column('assets/showdown/manifest.tsv')
        self.mainline_sfx = names('tools/sprites/fetch_sfx.py', 'SOUNDS = {')
        self.rescue_sfx = names('tools/sprites/convert_pmd_sfx.py', 'SOUNDS = {')
        self.picked_sfx = names('tools/sprites/pick_pmd_sfx.py', 'PICKS = {')
        self.trap_sfx = names('tools/sprites/rescue_trap_sfx.py', 'SOUNDS = {')
        self.rescue_picks = names('tools/sprites/render_rescue_sfx.py', 'SOUNDS = {')
        self.emerald_sfx = names('tools/sprites/render_emerald_sfx.py', 'SOUNDS = {')
        self.story_sfx = names('tools/sprites/convert_story_sfx.py', 'SOUNDS = {')
        self.sheet_status = names('tools/sprites/cut_status.py', 'ROWS = {') | names('tools/sprites/cut_status.py', 'EXTRA = {') | {'duck'}

    def pmd(self, rel):
        parts = rel.split('/')
        name = pathlib.PurePosixPath(parts[-1])
        if name.suffix == '.tsv':
            return 'table', '-', 'spritecollab', 'SpriteCollab artists'
        action = parts[0] if len(parts) > 1 else 'idle'
        form = name.stem.removesuffix('-shiny')
        role = action + ('-shiny' if name.stem.endswith('-shiny') else '')
        credits = self.portrait_credits if action == 'portraits' else self.sprite_credits
        source = 'spritecollab'
        if name.stem.endswith('-shiny') and action in self.derived.get(form, []):
            source = 'spritecollab-derived-shiny'
        return role, form, source, credits.get(form, 'unknown')

    def numbered(self, stem, receipt, source, creators, role):
        form = stem.removesuffix('-shiny')
        role = 'shiny' if stem.endswith('-shiny') else role
        return (role, form, source, creators) if form in receipt else (role, form, 'unrecorded', 'unknown')

    def __call__(self, asset_id, path):
        if asset_id.startswith('android/'):
            if path.name == 'pokelife_notify.ogg':
                return 'notification-sound', '-', 'rescue-sound-dump', MYSTERY
            if path.name.startswith('ic_camera'):
                return 'camera-icon', '-', 'pokeapi-sprites', GAME
            return 'app-icon', '-', 'app-icon', 'unknown'
        rel = path.relative_to(ASSETS).as_posix()
        folder, inside = rel.split('/', 1)
        stem = path.stem
        if folder == 'cooking':
            return 'cooking-content', '-', 'cooking-library', 'PokéLife authors'
        if folder == 'pmd':
            return self.pmd(inside)
        if folder == 'sprites':
            creators = GAME if stem.removesuffix('-shiny').isdigit() and int(stem.removesuffix('-shiny')) <= 649 else 'not recorded per file'
            return self.numbered(stem, self.sprites, 'pokeapi-sprites', creators, 'front')
        if folder == 'cosmetic':
            if path.suffix == '.tsv':
                return 'table', '-', 'pokeapi-sprites', 'not recorded per file'
            return self.numbered(stem, self.cosmetic, 'pokeapi-sprites', 'not recorded per file', 'front')
        if folder == 'showdown':
            return self.numbered(stem, self.showdown, 'showdown-sprites', GAME, 'front')
        if folder == 'animated':
            if path.suffix == '.tsv':
                return 'table', '-', 'pokeapi-sprites', GAME
            return 'shiny' if stem.endswith('-shiny') else 'front', stem.removesuffix('-shiny'), 'pokeapi-sprites', GAME
        if folder == 'cries':
            return 'cry', stem, 'pokeapi-cries', GAME
        if folder in ('items', 'items-all'):
            return ('item', '-', 'pokeapi-sprites', GAME) if stem in self.items or hashlib.sha256(path.read_bytes()).hexdigest() in self.item_hashes else ('item', '-', 'unrecorded', 'unknown')
        if folder == 'badges':
            return ('badge', '-', 'pokeapi-sprites', GAME) if stem in self.badges else ('badge', '-', 'unrecorded', 'unknown')
        if folder == 'types':
            return 'type-plate', '-', 'pokeapi-sprites', GAME
        if folder == 'ribbons':
            return 'ribbon', '-', 'pokesprite', GAME
        if folder == 'backgrounds':
            return 'box-wallpaper', '-', 'pkhex', GAME
        if folder == 'hoenn':
            return 'berry-plot', '-', 'emerald', GAME
        if folder == 'pixelarticons':
            return 'control-glyph', '-', 'pixelarticons', 'halfmage'
        if folder == 'scenes':
            if stem == 'spring' or stem.startswith('contest-'):
                return 'scene', '-', 'emerald', GAME
            if stem.startswith('link-'):
                return 'scene', '-', 'pmd-red', MYSTERY
            if stem.startswith('base-'):
                return 'scene', '-', 'sky-rom' if stem == 'base-recipes' else 'pmd-red', MYSTERY
            return 'battle-backdrop', '-', 'showdown-backdrops', 'Pokemon Showdown artists (names not recorded)'
        if folder == 'world':
            if inside.startswith('fx/'):
                return 'attack-effect', '-', 'spriters-effects', MYSTERY
            if stem in ('map-kanto', 'map-johto', 'map-hoenn', 'map-sinnoh'):
                return 'region-map', '-', stem, GAME
            return 'picture', '-', 'owner-rips', f'{MYSTERY}; ripped by redblueyellow'
        if folder == 'move-fx':
            return 'attack-effect', '-', 'sky-rom', MYSTERY
        if folder == 'contest-fx':
            if stem in ('row', 'row-mine', 'message') or stem.startswith(('blender', 'pokeblock-', 'kind-')):
                return 'picture', '-', 'emerald', GAME
            return 'attack-effect', '-', 'sky-rom', MYSTERY
        if folder == 'pmd-items':
            return 'item', '-', 'item-sheet', f'{MYSTERY}; sheet by Null, ripped by redblueyellow'
        if folder == 'underground':
            return 'mining', '-', 'platinum-mining', GAME
        if folder == 'safari':
            return 'park', '-', 'map-kanto', GAME
        if folder == 'avenue':
            return 'avenue', '-', 'join-avenue', GAME
        if folder == 'galar':
            return 'stadium', '-', 'galar-league', GAME
        if folder == 'pelago':
            return 'pelago', '-', 'poke-pelago', GAME
        if folder == 'hisui':
            return 'village', '-', 'hisui-village', GAME
        if folder == 'paldea':
            if path.suffix == '.js':
                return 'engine', '-', 'showdown-sim', 'Guangcong Luo and Pokemon Showdown contributors'
            return 'tournament', '-', 'paldea-pictures', GAME
        if folder == 'maison':
            return 'maison', '-', 'battle-maison', GAME
        if folder == 'tiles':
            if re.match(r'rr-\d', stem):
                return 'tileset', '-', 'rescue-rom', MYSTERY
            if re.match(r'ex-\d', stem):
                return 'tileset', '-', 'sky-rom', MYSTERY
            if stem.startswith('floor-'):
                return 'floor', '-', 'sky-rom', MYSTERY
            if stem.startswith('trap-'):
                return 'trap-effect', '-', 'rescue-rom', MYSTERY
            return 'tileset', '-', 'spriters-tiles', f'{MYSTERY}; sheets by SilverDeoxys563'
        if folder == 'rescue-maps':
            return 'collision' if path.suffix == '.txt' else 'ground-map', '-', 'pmd-red', MYSTERY
        if folder == 'sky-maps':
            return 'collision' if path.suffix == '.txt' else 'ground-map', '-', 'sky-rom', MYSTERY
        if folder == 'water':
            return 'ripple', '-', 'sky-rom', MYSTERY
        if folder == 'weather':
            if path.suffix == '.tsv':
                return 'table', '-', 'pmd-red', MYSTERY
            return 'weather', '-', 'weather-sheets', MYSTERY
        if folder == 'athlon':
            return 'prop' if stem.startswith('prop-') else 'court', '-', 'heartgold-athlon', 'Game Freak (HeartGold and SoulSilver)'
        if folder == 'npc' and stem == 'kecleon-purple':
            return 'sprite', '0352', 'spritecollab-keeper', 'Chunsoft, Top_Kec'
        if folder == 'status':
            if stem.startswith('sky-'):
                return 'emote', '-', 'sky-rom', MYSTERY
            if stem == 'rr-poison':
                return 'status-icon', '-', 'rescue-rom', MYSTERY
            if stem in self.sheet_status:
                return 'status-icon', '-', 'status-sheets', 'unknown'
        if folder == 'fonts':
            if stem.startswith('pokemon_dp'):
                return 'font', '-', 'pokemon-assets', 'recreation of the games\' font (author not recorded)'
            if stem == 'fusion_pixel_12px':
                return 'font', '-', 'fusion-pixel', 'TakWolf'
            if stem == 'pmd-dialogue':
                return 'font', '-', 'dialogue-font', f'{MYSTERY}; ripped by John2k4'
        if folder == 'sky-sfx':
            return 'sound', '-', 'sky-rom', MYSTERY
        if folder == 'sfx':
            for known, source, creators in (
                (self.mainline_sfx, 'pokemon-assets', GAME),
                (self.rescue_sfx, 'rescue-sound-dump', MYSTERY),
                (self.picked_sfx | self.trap_sfx, 'rescue-rom', MYSTERY),
                (self.rescue_picks, 'pmd-red', MYSTERY),
                (self.emerald_sfx, 'emerald', GAME),
                (self.story_sfx, 'sky-rom', MYSTERY),
            ):
                if stem in known:
                    return 'sound', '-', source, creators
        return 'asset', '-', 'unrecorded', 'unknown'


def main():
    classify = Classifier()
    rows = []
    for asset_id, path in packaged():
        role, form, source, creators = classify(asset_id, path)
        data = path.read_bytes()
        family = 'android' if asset_id.startswith('android/') else path.relative_to(ASSETS).parts[0]
        rows.append((asset_id, family, role, form, source, creators.strip(), path.relative_to(ROOT).as_posix(),
                     hashlib.sha256(data).hexdigest(), str(len(data))))
    rows.sort()
    used = {r[4] for r in rows}
    lines = [f'# asset-manifest {VERSION}', '# source\tkey\torigin\tlicence\trights',
             '# asset\tid\tfamily\trole\tpokemon\tsource\tcreators\tpath\tsha256\tsize']
    lines += ['\t'.join(('source', key, *SOURCES[key])) for key in sorted(used)]
    lines += ['\t'.join(('asset', *row)) for row in rows]
    with OUT.open('w', encoding='utf-8', newline='\n') as out:
        out.write('\n'.join(lines) + '\n')

    rights = collections.Counter(SOURCES[r[4]][2] for r in rows)
    print(len(rows), 'assets;', dict(sorted(rights.items())))
    unknown = collections.Counter((r[1], r[4]) for r in rows if SOURCES[r[4]][2] == 'unknown')
    for (family, source), count in sorted(unknown.items()):
        print(f'unknown: {family} ({source}) {count}')
    print('no creator:', sum(1 for r in rows if r[5] == 'unknown'), 'not recorded per file:', sum(1 for r in rows if r[5] == 'not recorded per file'))


if __name__ == '__main__':
    main()
