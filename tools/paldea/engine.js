import {Battle, Dex} from '@pkmn/sim';

const toID = (text) => String(text).toLowerCase().replace(/[^a-z0-9]+/g, '');
let live = null;

function species(mon) {
  const parts = mon.form.replace(/^meowstic-female$/, 'meowstic-f').split('-');
  for (let n = parts.length; n > 0; n--) {
    const found = Dex.species.get(toID(parts.slice(0, n).join('')));
    if (found.exists && found.num === mon.num) return found;
  }
  return Dex.species.all().find((s) => s.num === mon.num);
}

function set(mon) {
  const found = species(mon);
  const ability = Dex.abilities.get(mon.ability || '');
  const moves = mon.moves.map((m) => Dex.moves.get(toID(m))).filter((m) => m.exists).map((m) => m.name);
  const megaID = toID((mon.mega || '').replace('meowstic-male-', 'meowstic-m-').replace('meowstic-female-', 'meowstic-f-'));
  const stone = Dex.items.get(Dex.species.get(megaID).requiredItem || '');
  const target = stone.megaStone?.[found.name];
  const out = {
    name: mon.name,
    species: found.name,
    aceBand: !!mon.band,
    ability: ability.exists ? ability.name : found.abilities['0'],
    moves: moves.length ? moves : ['Tackle'],
    nature: mon.nature || 'Serious',
    level: mon.level,
    item: target && toID(target) === megaID ? stone.name : '',
    ivs: mon.ivs,
    evs: mon.evs,
  };
  const tera = Dex.types.get(mon.tera || '');
  out.teraType = tera.exists ? tera.name : found.types[0];
  return out;
}

function roll(seed, n) {
  let x = (Math.imul(seed + 1, 0x9e3779b1) ^ Math.imul(n + 7, 0x85ebca6b)) >>> 0;
  x = Math.imul(x ^ (x >>> 16), 0x45d9f3b) >>> 0;
  return (x ^ (x >>> 16)) >>> 0;
}

function effect(battle, type, target) {
  const types = target.getTypes();
  if (!battle.dex.getImmunity(type, types)) return 0;
  return Math.pow(2, battle.dex.getEffectiveness(type, types));
}

function worth(battle, user, target, id) {
  const move = battle.dex.moves.get(id);
  if (move.category === 'Status') return 1;
  const physical = move.category === 'Physical';
  const attack = user.getStat(physical ? 'atk' : 'spa', false, true);
  const defense = target.getStat(physical ? 'def' : 'spd', false, true);
  const stab = user.hasType(move.type) ? 1.5 : 1;
  const accuracy = move.accuracy === true ? 1 : move.accuracy / 100;
  return ((move.basePower || 60) * attack / defense) * stab * effect(battle, move.type, target) * accuracy;
}

function matchup(battle, mine, theirs) {
  const offence = Math.max(...mine.moveSlots.map((m) => worth(battle, mine, theirs, m.id)));
  const danger = Math.max(...theirs.getTypes().map((t) => effect(battle, t, mine)));
  return (offence * mine.hp / mine.maxhp) / (0.5 + danger);
}

function think(game) {
  const battle = game.battle;
  const side = battle.p2;
  const request = side.activeRequest;
  const target = battle.p1.active[0];
  const n = roll(game.seed, game.steps++);
  if (request.forceSwitch || request.teamPreview) {
    let best = 0;
    let score = -1;
    side.pokemon.forEach((p, i) => {
      if (i === 0 || p.fainted) return;
      const value = matchup(battle, p, target);
      if (value > score) { score = value; best = i; }
    });
    return 'switch ' + (best + 1);
  }
  const user = side.active[0];
  const open = request.active[0].moves.map((m, i) => ({i, id: m.id, off: m.disabled || m.pp === 0})).filter((m) => !m.off);
  if (!open.length) return 'move 1';
  if (n % 100 < game.slips) return 'move ' + (open[(n >>> 8) % open.length].i + 1);
  let pick = open[0];
  let top = -1;
  for (const m of open) {
    const value = worth(battle, user, target, m.id);
    if (value > top) { top = value; pick = m; }
  }
  return 'move ' + (pick.i + 1);
}

function advance(game) {
  const battle = game.battle;
  for (let guard = 0; guard < 20 && !battle.ended; guard++) {
    const mine = battle.p1.activeRequest;
    const theirs = battle.p2.activeRequest;
    if (!mine || !mine.wait) return;
    if (!theirs || theirs.wait) return;
    if (!battle.choose('p2', think(game))) battle.choose('p2', 'default');
  }
}

function create(input) {
  const seed = input.seed >>> 0;
  const battle = new Battle({formatid: 'gen9customgame', seed: [seed & 0xffff, seed >>> 16, roll(seed, 1) & 0xffff, roll(seed, 2) & 0xffff].join(',')});
  const seen = new Map();
  const addMove = battle.addMove;
  battle.addMove = function (kind, pokemon, move, ...rest) {
    if (kind === 'move' && pokemon.side === battle.p2) {
      if (!seen.has(pokemon)) seen.set(pokemon, new Set());
      seen.get(pokemon).add(move);
    }
    return addMove.call(this, kind, pokemon, move, ...rest);
  };
  battle.setPlayer('p1', {name: 'You', team: input.mine.map(set)});
  battle.setPlayer('p2', {name: 'Foe', team: input.foe.map(set)});
  for (const side of [battle.p1, battle.p2]) side.pokemon.forEach((p, i) => { p.slot = i; });
  const side = battle.p1;
  for (const pokemon of side.pokemon) {
    if (input.mine[pokemon.slot].mega === 'rayquaza-mega' && pokemon.species.id === 'rayquaza' && pokemon.baseMoves.includes('dragonascent')) {
      pokemon.canMegaEvo = 'Rayquaza-Mega';
      pokemon.canTerastallize = null;
    }
  }
  side.dynamaxUsed = false;
  side.canDynamaxNow = () => !side.dynamaxUsed && !!input.mine[side.active[0]?.slot]?.band;
  if (battle.requestState === 'teampreview') {
    battle.choose('p1', 'default');
    battle.choose('p2', 'default');
  }
  if (battle.requestState === 'move') battle.makeRequest('move');
  return {key: input.key, seed, slips: input.slips, battle, seen, done: [], steps: 3, from: 0};
}

function choose(game, choice) {
  const battle = game.battle;
  if (battle.ended) return false;
  if (!/^(move [1-4]( (mega|dynamax|terastallize))?|switch [1-3])$/.test(choice)) return false;
  const power = / (mega|dynamax|terastallize)$/.exec(choice)?.[1];
  if (power && (game.used || !powers(battle)[power])) return false;
  const from = battle.log.length;
  const theirs = battle.p2.activeRequest;
  const reply = theirs && !theirs.wait ? think(game) : null;
  if (!battle.choose('p1', choice)) return false;
  if (reply && !battle.choose('p2', reply)) battle.choose('p2', 'default');
  advance(game);
  if (power) game.used = true;
  game.from = from;
  game.done.push(choice);
  return true;
}

const STATS = {atk: 'Attack', def: 'Defense', spa: 'Sp. Atk', spd: 'Sp. Def', spe: 'Speed', accuracy: 'accuracy', evasion: 'evasiveness'};
const STATUS = {brn: 'was burned', par: 'was paralyzed', slp: 'fell asleep', frz: 'was frozen', psn: 'was poisoned', tox: 'was badly poisoned'};
const CANT = {par: 'is paralyzed and could not move', slp: 'is fast asleep', frz: 'is frozen', flinch: 'flinched', recharge: 'must recharge'};

function tell(battle, from, history = false) {
  const out = [];
  const health = {};
  const name = (who) => {
    const at = who.indexOf(': ');
    const text = who.slice(at + 2);
    return who.startsWith('p2') ? 'Foe ' + text : text;
  };
  for (let i = from; i < battle.log.length; i++) {
    let line = battle.log[i];
    if (line.startsWith('|split|')) { line = battle.log[i + 2]; i += 2; }
    if (!line) continue;
    const p = line.split('|');
    const key = p[2]?.split(': ')[0];
    if (p.includes('[silent]')) {
      if (p[1] === '-heal' || p[1] === '-damage') health[key] = parseInt(p[3], 10);
      continue;
    }
    switch (p[1]) {
      case 'turn': if (history) out.push('Turn ' + p[2]); break;
      case '-activate': if (p[3].startsWith('ability: ')) out.push(name(p[2]) + ' activated ' + p[3].slice(9) + '.'); break;
      case '-ability': out.push(name(p[2]) + ' activated ' + p[3] + '.'); break;
      case '-start': case '-end': {
        const source = p.find(v => v.startsWith('[from] ability: '));
        const prefix = source ? source.slice('[from] ability: '.length) + ': ' : '';
        const effect = p[3] === 'typechange' ? 'became ' + p[4] + ' type' :
          (p[1] === '-start' ? 'gained ' : 'lost ') + p[3];
        out.push(prefix + name(p[2]) + ' ' + effect + '.');
        break;
      }
      case '-mega': out.push(name(p[2]) + ' Mega Evolved!'); break;
      case '-damage': case '-heal': {
        const hp = parseInt(p[3], 10);
        const delta = hp - health[key];
        health[key] = hp;
        const source = p.find(v => v.startsWith('[from] '))?.slice(7);
        if (history) {
          const amount = delta ? (delta > 0 ? '+' : '') + delta + ' HP, ' : '';
          out.push(name(p[2]) + ', ' + amount + p[3].split(' ')[0] + ' HP' + (source ? ' from ' + source : ''));
        } else if (p[1] === '-heal' && !source?.includes('Dynamax')) {
          out.push(name(p[2]) + ' got HP back.');
        }
        break;
      }
      case '-weather': if (!p.includes('[upkeep]')) out.push('Weather, ' + p[2]); break;
      case '-fieldstart': case '-fieldend': out.push(p[2] + (p[1] === '-fieldstart' ? ' began.' : ' ended.')); break;
      case 'move': out.push(name(p[2]) + ' used ' + p[3] + '.'); break;
      case 'switch': case 'drag': health[key] = parseInt(p[4], 10); out.push(name(p[2]) + ' came out.'); break;
      case 'faint': out.push(name(p[2]) + ' fainted.'); break;
      case '-supereffective': out.push("It's super effective!"); break;
      case '-resisted': out.push("It's not very effective."); break;
      case '-immune': out.push("It doesn't affect " + name(p[2]) + '.'); break;
      case '-crit': out.push('A critical hit!'); break;
      case '-miss': out.push('It missed.'); break;
      case '-fail': out.push('It failed.'); break;
      case '-status': out.push(name(p[2]) + ' ' + (STATUS[p[3]] || 'has a status') + '.'); break;
      case '-boost': out.push(name(p[2]) + "'s " + STATS[p[3]] + ' rose.'); break;
      case '-unboost': out.push(name(p[2]) + "'s " + STATS[p[3]] + ' fell.'); break;
      case '-terastallize': out.push(name(p[2]) + ' Terastallized into ' + p[3] + '!'); break;
      case 'cant': out.push(name(p[2]) + ' ' + (CANT[p[3]] || 'could not move') + '.'); break;
      default: break;
    }
  }
  return out;
}

function powers(battle) {
  const active = battle.p1.activeRequest?.active?.[0];
  return {
    mega: !!active?.canMegaEvo,
    dynamax: !!active?.canDynamax,
    terastallize: !!active?.canTerastallize,
  };
}

function conditions(battle, states) {
  return Object.values(states).map(state => {
    const name = (battle.dex.conditions.get(state.id).name || state.id).replace(/([a-z])([A-Z])/g, '$1 $2');
    const count = state.layers > 1 ? ' ×' + state.layers : '';
    const left = state.duration > 0 ? ' (' + state.duration + 't)' : '';
    return name + count + left;
  });
}

function changes(pokemon) {
  const boosts = Object.entries(pokemon.boosts).filter(([, value]) => value).map(([stat, value]) =>
    STATS[stat] + ' ' + (value > 0 ? '+' : '') + value);
  const shown = ['confusion', 'substitute', 'leechseed', 'taunt', 'encore', 'disable', 'dynamax', 'yawn', 'perishsong', 'focusenergy'];
  for (const id of shown) {
    const state = pokemon.volatiles[id];
    if (!state) continue;
    if (id === 'dynamax') boosts.push('Dynamax (' + state.turns + 't)');
    else boosts.push(pokemon.battle.dex.conditions.get(id).name || id);
  }
  return boosts.join(', ');
}

function scout(game, pokemon) {
  const battle = game.battle;
  if (pokemon.side === battle.p1) {
    const stats = ['atk', 'def', 'spa', 'spd', 'spe'].map(id => STATS[id] + ' ' + pokemon.storedStats[id]).join(', ');
    const equipment = pokemon.getItem().name || (pokemon.set.aceBand ? 'Dynamax Band' : '');
    const moves = pokemon.moveSlots.map(m => m.move + ' ' + m.pp + '/' + m.maxpp).join(', ');
    return [[pokemon.getAbility().name, equipment, 'Tera ' + pokemon.teraType].filter(Boolean).join(', '), stats, moves];
  }
  const seen = game.seen.get(pokemon) || new Set();
  return seen.size ? ['Seen moves, ' + [...seen].join(', ')] : [];
}

function moveInfo(battle, move) {
  const target = battle.p2.active[0];
  const category = move.category;
  const fixed = move.damage || move.damageCallback || move.ohko;
  const check = target && category !== 'Status' && !fixed && !move.ignoreImmunity;
  const mult = check ? effect(battle, move.type, target) : 1;
  const summary = [move.type, category];
  if (category !== 'Status') summary.push(move.basePower ? move.basePower + ' power' : fixed ? 'Special damage' : 'Variable power');
  summary.push(move.accuracy === true ? 'Always hits' : move.accuracy + '% accuracy');
  if (move.priority) summary.push('Priority ' + (move.priority > 0 ? '+' : '') + move.priority);
  return {
    type: move.type,
    match: mult === 1 ? '' : '×' + mult,
    summary: summary.join(', '),
    description: battle.dex.moves.get(move.id).shortDesc || '',
  };
}

function view(game) {
  const battle = game.battle;
  const request = battle.ended ? null : battle.p1.activeRequest;
  const team = (side) => side.pokemon.map((p) => ({
    slot: p.slot, hp: p.fainted ? 0 : p.hp, maxhp: p.maxhp, fainted: !!p.fainted, active: !!p.isActive, status: p.fainted ? '' : p.status,
    changes: changes(p), details: scout(game, p),
    types: p.getTypes().join(' / '), mega: p.species.forme.includes('Mega'), maxed: !!p.volatiles.dynamax,
    order: side.pokemon.indexOf(p) + 1, tera: p.terastallized || '', teraType: p.teraType,
  })).sort((a, b) => a.slot - b.slot);
  const active = request && request.active ? request.active[0] : null;
  const available = game.used || !active ? {} : powers(battle);
  return {
    turn: battle.turn,
    field: [
      ...conditions(battle, [battle.field.weatherState, battle.field.terrainState].filter(state => state?.id)),
      ...conditions(battle, battle.field.pseudoWeather),
      ...conditions(battle, battle.p1.sideConditions).map(v => 'You, ' + v),
      ...conditions(battle, battle.p2.sideConditions).map(v => 'Foe, ' + v),
    ],
    history: tell(battle, 0, true),
    told: tell(battle, game.from),
    mine: team(battle.p1),
    foe: team(battle.p2),
    moves: active ? active.moves.map((m, index) => {
      const slot = battle.p1.active[0].moveSlots.find((s) => s.id === m.id);
      const max = active.maxMoves?.maxMoves[index];
      const base = battle.dex.moves.get(m.id);
      const maxMove = max && (base.maxMove?.basePower || base.category === 'Status') ? battle.actions.getActiveMaxMove(base.id, battle.p1.active[0]) : null;
      return {info: moveInfo(battle, base), maxInfo: maxMove ? moveInfo(battle, maxMove) : null,
        maxName: max ? battle.dex.moves.get(max.move).name : '', maxDisabled: !!max?.disabled,
        name: m.move, pp: m.pp === undefined ? (slot ? slot.pp : 1) : m.pp, maxpp: m.maxpp === undefined ? (slot ? slot.maxpp : 1) : m.maxpp, disabled: !!m.disabled};
    }) : [],
    canTera: !!available.terastallize,
    canMega: !!available.mega,
    canMax: !!available.dynamax,
    trapped: !!(active && (active.trapped || active.maybeTrapped)),
    mustSwitch: !!(request && request.forceSwitch),
    over: !!battle.ended,
    won: battle.ended && battle.winner === 'You',
  };
}

globalThis.paldea = (text) => {
  try {
    const input = JSON.parse(text);
    input.key = JSON.stringify([input.key, input.seed, input.mine, input.foe, input.slips]);
    const same = live && live.key === input.key && live.done.length <= input.choices.length && live.done.every((c, i) => c === input.choices[i]);
    if (!same) live = create(input);
    let accepted = true;
    while (live.done.length < input.choices.length) {
      if (!choose(live, input.choices[live.done.length])) { accepted = false; break; }
    }
    const out = view(live);
    out.accepted = accepted;
    if (!accepted) live = null;
    return JSON.stringify(out);
  } catch (error) {
    live = null;
    return JSON.stringify({error: String(error && error.stack || error)});
  }
};
