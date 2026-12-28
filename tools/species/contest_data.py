#!/usr/bin/env python3
import json
import re
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DEX = ROOT / 'pokemon-core' / 'src' / 'commonMain' / 'resources' / 'dex'
CACHE = Path(__file__).resolve().parent / 'cache-contest'
EMERALD = 'https://raw.githubusercontent.com/pret/pokeemerald/9103e529c2fbdd7add4a1ff3350c6c1f92112c42/'
EXPANSION = 'https://raw.githubusercontent.com/rh-hideout/pokeemerald-expansion/expansion/1.13.0/'
KINDS = ['COOL', 'BEAUTY', 'CUTE', 'SMART', 'TOUGH']
RANKS = ['NORMAL', 'SUPER', 'HYPER', 'MASTER']
BY_TYPE = {
    'fire': 'COOL', 'electric': 'COOL', 'dragon': 'COOL', 'flying': 'COOL', 'dark': 'COOL',
    'water': 'BEAUTY', 'ice': 'BEAUTY', 'grass': 'BEAUTY',
    'normal': 'CUTE', 'fairy': 'CUTE',
    'psychic': 'SMART', 'ghost': 'SMART', 'poison': 'SMART', 'bug': 'SMART',
    'fighting': 'TOUGH', 'rock': 'TOUGH', 'ground': 'TOUGH', 'steel': 'TOUGH',
}
NAMES = {
    'FAINT_ATTACK': 'feint-attack', 'HI_JUMP_KICK': 'high-jump-kick', 'SMELLING_SALT': 'smelling-salts', 'SMELLING_SALTS': 'smelling-salts',
    'VISE_GRIP': 'vice-grip',
}
SPECIES = {'NIDORAN_F': 'nidoran-f', 'NIDORAN_M': 'nidoran-m'}


def get(base, rel):
    path = CACHE / (base.split('/')[4] + '__' + rel.replace('/', '__'))
    if not path.exists():
        CACHE.mkdir(parents=True, exist_ok=True)
        path.write_bytes(urllib.request.urlopen(base + rel, timeout=60).read())
    return path.read_text(encoding='utf-8')


def table(name):
    return json.loads((DEX / f'{name}.json').read_text(encoding='utf-8'))


def field(block, name):
    found = re.search(r'\.' + name + r'\s*=\s*(\{[^}]*\}|[^,\n]+(?:,(?=\s*\n)|,)?)', block)
    return found.group(1).rstrip(',').strip() if found else None


def newest(value):
    while True:
        found = re.fullmatch(r'C_UPDATED_MOVE_\w+ >= GEN_\w+ \? (.+?) : (.+)', value)
        if not found:
            return value
        value = found.group(1)


def slug(move):
    return NAMES.get(move) or move.lower().replace('_', '-')


def blocks(text, prefix):
    parts = re.split(r'\[' + prefix + r'(\w+)\]\s*=', text)
    return list(zip(parts[1::2], parts[2::2]))


def moves(text, keys):
    kind, effect, starter, combos = keys
    out = {}
    for name, block in blocks(text, 'MOVE_'):
        category = field(block, kind)
        if category is None:
            continue
        what = field(block, effect)
        first = field(block, starter) or '0'
        out[slug(name)] = (
            newest(category).replace('CONTEST_CATEGORY_', ''),
            newest(what).replace('CONTEST_EFFECT_', '') if what else 'HIGHLY_APPEALING',
            '' if first == '0' else first.replace('COMBO_STARTER_', ''),
            re.findall(r'COMBO_STARTER_(\w+)', field(block, combos) or ''),
        )
    return out


def by_rule(move):
    _, _, _, kind, category, power, _, _, priority, _ = move
    if category == 'STATUS':
        effect = 'IMPROVE_CONDITION_PREVENT_NERVOUSNESS'
    elif priority > 0:
        effect = 'NEXT_APPEAL_EARLIER'
    elif power is not None and power >= 100:
        effect = 'USER_MORE_EASILY_STARTLED'
    else:
        effect = 'HIGHLY_APPEALING'
    return BY_TYPE[kind], effect, '', []


def write(name, rows):
    with open(DEX / f'{name}.json', 'w', encoding='utf-8', newline='\n') as fh:
        fh.write('[\n' + ',\n'.join(json.dumps(r, ensure_ascii=False, separators=(',', ':')) for r in rows) + '\n]\n')


def rivals(text, known, species):
    text = text[text.index('gContestOpponents[]'):text.index('gPostgameContestOpponentFilter')]
    stats = [k.lower() for k in KINDS]
    rows = []
    for number, (name, block) in enumerate(blocks(text, 'CONTEST_OPPONENT_')):
        shown = lambda key: re.search(r'_\("([^"]+)"\)', field(block, key)).group(1).title()
        animal = field(block, 'species').replace('SPECIES_', '')
        picks = [slug(m) for m in re.findall(r'MOVE_(\w+)', field(block, 'moves'))]
        assert len(picks) == 4 and all(p in known for p in picks), (name, picks)
        pools = [i for i, k in enumerate(KINDS) if field(block, 'aiPool_' + k.title()) == 'TRUE']
        values, sheen = [int(field(block, s)) for s in stats], int(field(block, 'sheen'))
        opening = [values[i] + (values[i - 1] + values[(i + 1) % 5] + sheen) // 2 for i in range(5)]
        rows.append([number, shown('trainerName'), shown('nickname'), species[SPECIES.get(animal) or animal.lower().replace('_', '-')],
                     RANKS.index(field(block, 'whichRank').replace('CONTEST_RANK_', '')), pools, picks, opening])
    return rows


def main():
    known = {m[1]: m for m in table('moves')}
    species = {s[1]: s[0] for s in table('species')}
    emerald = moves(get(EMERALD, 'src/data/contest_moves.h'), ('contestCategory', 'effect', 'comboStarterId', 'comboMoves'))
    later = moves(get(EXPANSION, 'src/data/moves_info.h'), ('contestCategory', 'contestEffect', 'contestComboStarterId', 'contestComboMoves'))
    print('unmatched Emerald names:', sorted(set(emerald) - set(known)))
    print('unmatched later names:', sorted(set(later) - set(known)))
    rows, count = [], {'E': 0, 'L': 0, 'R': 0}
    for identifier, move in known.items():
        source = 'E' if identifier in emerald else 'L' if identifier in later else 'R'
        kind, effect, starter, combos = emerald.get(identifier) or later.get(identifier) or by_rule(move)
        count[source] += 1
        rows.append([move[0], source, kind, effect, starter or None, combos])
    write('contest-moves', rows)
    cast = rivals(get(EMERALD, 'src/data/contest_opponents.h'), known, species)
    write('contest-rivals', cast)
    print(count, len(cast), 'rivals')
    print('by rule:', [i for i in known if i not in emerald and i not in later])


if __name__ == '__main__':
    main()
