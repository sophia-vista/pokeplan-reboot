#!/usr/bin/env python3
import argparse
import concurrent.futures
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import fetch_heads  # noqa: E402
import fetch_pmd as base  # noqa: E402
from fetch_pmd_new import read_table  # noqa: E402

COMMIT = '217155ddb9a3eff9afb00da7e1be12af01e3e2ed'
ROOT = base.ROOT
FIRST_VARIANT_ID = 30000
ANIMS = {'': ('Idle', 'Walk'), 'sleep': ('Sleep',), 'eat': ('Eat',), 'hop': ('Hop',),
         **{sub: ('Walk',) for sub in (*base.WALK, *base.DIAG)}, **base.EXTRA}
FEMALE = ('0000', '0000', '0002')

FORMS = {
    10001: ('0001',), 10002: ('0002',), 10003: ('0003',), 10004: ('0001',), 10005: ('0002',), 10006: ('0001',), 10007: ('0001',),
    10016: ('0001',), 10017: ('0001',), 10018: ('0001',), 10021: ('0001',), 10025: FEMALE, 10026: ('0001',),
    10027: ('0001',), 10028: ('0002',), 10029: ('0003',), 10032: ('0003',),
    10120: ('0002',), 10123: ('0001',), 10124: ('0002',), 10125: ('0003',), 10126: ('0001',), 10127: ('0001',),
    10136: ('0001',), 10137: ('0002',), 10138: ('0003',), 10139: ('0004',), 10140: ('0005',), 10141: ('0006',), 10142: ('0007',),
    10143: ('0001',), 10152: ('0002',), 10177: ('0002',), 10181: ('0001',), 10184: ('0001',), 10185: ('0001',), 10186: FEMALE,
    10188: ('0001',), 10189: ('0001',), 10191: ('0001',), 10247: ('0002',), 10248: FEMALE, 10249: ('0001',),
    10250: ('0001',), 10251: ('0002',), 10252: ('0003',), 10256: ('0001',), 10257: ('0001',), 10258: ('0002',), 10259: ('0001',),
}
SPECIES_OF = {
    10001: 386, 10002: 386, 10003: 386, 10004: 413, 10005: 413, 10006: 492, 10007: 487, 10016: 550, 10017: 555, 10018: 648,
    10021: 645, 10025: 678, 10026: 681, 10027: 710, 10028: 710, 10029: 710, 10032: 711, 10120: 718, 10123: 741, 10124: 741,
    10125: 741, 10126: 745, 10127: 746, 10136: 774, 10137: 774, 10138: 774, 10139: 774, 10140: 774, 10141: 774, 10142: 774,
    10143: 778, 10152: 745, 10177: 555, 10181: 718, 10184: 849, 10185: 875, 10186: 876, 10188: 888, 10189: 889, 10191: 892,
    10247: 550, 10248: 902, 10249: 905, 10250: 128, 10251: 128, 10252: 128, 10256: 964, 10257: 925, 10258: 978, 10259: 978,
}
STANDINS = {
    10093: 10092, 10116: 658, 10118: 10181, 10119: 718, 10121: 735, 10122: 738, 10128: 754, 10129: 758,
    10130: 774, 10131: 774, 10132: 774, 10133: 774, 10134: 774, 10135: 774,
    10144: 778, 10145: 10143, 10146: 784, 10149: 10115, 10150: 743, 10151: 744, 10153: 752, 10154: 777, 10158: 25, 10159: 133,
}
SAME_LOOK_VARIANTS = {'854-antique': 854, '855-antique': 855, '1012-artisan': 1012, '1013-masterpiece': 1013}
NAMES = {'172-spiky-eared': 'Spiky', '412-sandy': 'Sand', '493-unknown': 'Question_Mark', '666-savanna': 'Savannah'}
GENDER_LOOKS = ('female',)


def node_at(tracker, species, path):
    node = tracker.get(f'{species:04d}')
    for key in path:
        node = node and node.get('subgroups', {}).get(key)
    return node


def shiny_path(path):
    if len(path) == 3:
        return (path[0], '0001', path[2])
    return (path[0], '0001') if path else ('0000', '0001')


def cosmetic_paths(tracker):
    out = {}
    with open(os.path.join(ROOT, 'assets/cosmetic/manifest.tsv'), encoding='utf-8') as fh:
        keys = [line.split('\t')[0] for line in fh if '\t' in line]
    for key in keys:
        species, name = key.split('-', 1)
        if name in GENDER_LOOKS or key in SAME_LOOK_VARIANTS:
            continue
        wanted = [NAMES.get(key, name)]
        if species == '869' and name.startswith('vanilla-cream-'):
            wanted.append(name[len('vanilla-cream-'):])
        node = tracker.get(f'{int(species):04d}', {})
        for k, v in node.get('subgroups', {}).items():
            if k != '0000' and any(base.norm(v['name']) == base.norm(w) for w in wanted):
                out[key] = (int(species), (k,))
    return out


def fetch(job, tracker, names):
    fid, species, path = job
    node = node_at(tracker, species, path)
    if node is None:
        return fid, {}, None, None, None
    folder = '/'.join((f'{species:04d}', *path))
    shiny = node_at(tracker, species, shiny_path(path)) or {}
    shiny_folder = '/'.join((f'{species:04d}', *shiny_path(path)))
    sheets, artists, head = {}, None, None
    anims = base.anim_data(folder) if node.get('sprite_complete', 0) > 0 else None
    if anims is not None:
        shiny_anims = base.anim_data(shiny_folder) if shiny.get('sprite_complete', 0) > 0 else None
        for sub, wanted in ANIMS.items():
            row = base.front_row(folder, anims, wanted, base.ROWS.get(sub, 0))
            made = row and base.sheet(row[0])
            if not made:
                if sub == '':
                    break
                continue
            png, w, h, box = made
            base.save(png, sub, fid)
            shiny_row = shiny_anims and base.front_row(shiny_folder, shiny_anims, wanted, base.ROWS.get(sub, 0))
            same = shiny_row and len(shiny_row[0]) == len(row[0]) and shiny_row[0][0].size == row[0][0].size
            shiny_made = same and base.sheet(shiny_row[0], box)
            if shiny_made:
                base.save(shiny_made[0], sub, f'{fid}-shiny')
            sheets[sub] = (len(row[0]), w, h, row[1], bool(shiny_made))
        if sheets:
            artists = base.credit(node, names)
            head = fetch_heads.head_of((fid, folder, None))[1]
    face = None
    made = base.portrait_strip(folder, base.EMOTIONS) if node.get('portrait_complete', 0) > 0 else None
    if made:
        base.save(made[0], 'portraits', fid)
        shiny_made = base.portrait_strip(shiny_folder, base.EMOTIONS) if shiny.get('portrait_complete', 0) > 0 else None
        if shiny_made:
            base.save(shiny_made[0], 'portraits', f'{fid}-shiny')
        line = [str(fid), ','.join(made[1]), str(int(bool(shiny_made))), base.credit(node, names, 'portrait')]
        if shiny_made and shiny_made[1] != made[1]:
            line.append(','.join(shiny_made[1]))
        face = '\t'.join(line)
    return fid, sheets, artists, head, face


def lines(path):
    if not os.path.exists(path):
        return {}
    with open(path, encoding='utf-8') as fh:
        return {line.split('\t')[0]: line.rstrip('\n') for line in fh if line.strip()}


def write_lines(path, rows):
    with open(path, 'w', encoding='utf-8', newline='\n') as fh:
        for key in sorted(rows, key=lambda k: (int(k.split('-')[0]), k)):
            fh.write(rows[key] + '\n')


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--commit', default=COMMIT)
    args = p.parse_args()
    base.BASE = f'https://raw.githubusercontent.com/PMDCollab/SpriteCollab/{args.commit}/'
    tracker = json.loads(base.download(base.BASE + 'tracker.json'))
    names = {}
    for line in base.download(base.BASE + 'credit_names.txt').decode('utf-8').splitlines()[1:]:
        parts = line.split('\t')
        if len(parts) >= 2:
            names[parts[1]] = parts[0]

    variants_path = os.path.join(base.OUT, 'variants.tsv')
    variants = {k: int(line.split('\t')[1]) for k, line in lines(variants_path).items()}
    portraits_path = os.path.join(base.OUT, 'portraits', 'portraits.tsv')
    heads_path = os.path.join(base.OUT, 'heads.tsv')
    credits_path = os.path.join(base.OUT, 'credits.tsv')
    tables = {sub: read_table(sub) for sub in ANIMS}
    portraits, heads, credits = lines(portraits_path), lines(heads_path), lines(credits_path)

    jobs = [(fid, SPECIES_OF[fid], path) for fid, path in FORMS.items() if fid not in tables[''] and str(fid) not in portraits]
    looks = cosmetic_paths(tracker)
    next_id = max([FIRST_VARIANT_ID - 1, *(v for v in variants.values())]) + 1
    keys_of = {}
    for key, (species, path) in looks.items():
        if key in variants:
            continue
        node = node_at(tracker, species, path)
        if node.get('sprite_complete', 0) <= 0 and node.get('portrait_complete', 0) <= 0:
            continue
        keys_of[next_id] = key
        jobs.append((next_id, species, path))
        next_id += 1

    for sub in [*ANIMS, 'portraits']:
        os.makedirs(os.path.join(base.OUT, sub), exist_ok=True)
    added = 0
    with concurrent.futures.ThreadPoolExecutor(8) as pool:
        for n, (fid, sheets, artists, head, face) in enumerate(pool.map(lambda j: fetch(j, tracker, names), jobs), 1):
            if sheets or face:
                added += 1
                if fid in keys_of:
                    variants[keys_of[fid]] = fid
            for sub, info in sheets.items():
                tables[sub][fid] = info
            if artists:
                credits[str(fid)] = f'{fid}\t{artists}'
            if head:
                cells = [f'{h[0]}\t{h[1]}' if h and fid in tables[sub] else '-\t-' for h, sub in zip(head, ('', 'idle-side', 'idle-up'))]
                heads[str(fid)] = f'{fid}\t' + '\t'.join(cells)
            if face:
                portraits[str(fid)] = face
            if n % 25 == 0:
                print(f'{n}/{len(jobs)}', file=sys.stderr)
    variants.update(SAME_LOOK_VARIANTS)
    for sub, rows in tables.items():
        base.write_table(sub, rows)
    write_lines(portraits_path, portraits)
    write_lines(heads_path, heads)
    write_lines(credits_path, credits)
    write_lines(variants_path, {k: f'{k}\t{v}' for k, v in variants.items()})
    write_lines(os.path.join(base.OUT, 'standins.tsv'), {str(k): f'{k}\t{v}' for k, v in STANDINS.items()})
    print(f'{added} of {len(jobs)} looks added at SpriteCollab {args.commit[:7]}')
    print('now run tools/sprites/fetch_ground.py, then tools/assets/manifest.py', file=sys.stderr)


if __name__ == '__main__':
    main()
