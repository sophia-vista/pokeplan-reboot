import {Battle, Dex} from '@pkmn/sim';

const toID = (text) => String(text).toLowerCase().replace(/[^a-z0-9]+/g, '');
let live = null;

function species(mon) {
  const parts = mon.form.split('-');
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
  const out = {
    name: mon.name,
    species: found.name,
    ability: ability.exists ? ability.name : found.abilities['0'],
    moves: moves.length ? moves : ['Tackle'],
    nature: mon.nature || 'Serious',
    level: mon.level,
    item: '',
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
  battle.setPlayer('p1', {name: 'You', team: input.mine.map(set)});
  battle.setPlayer('p2', {name: 'Foe', team: input.foe.map(set)});
  for (const side of [battle.p1, battle.p2]) side.pokemon.forEach((p, i) => { p.slot = i; });
  if (battle.requestState === 'teampreview') {
    battle.choose('p1', 'default');
    battle.choose('p2', 'default');
  }
  return {key: input.key, seed, slips: input.slips, battle, done: [], steps: 3, from: 0};
}

function choose(game, choice) {
  const battle = game.battle;
  if (battle.ended) return false;
  const from = battle.log.length;
  const theirs = battle.p2.activeRequest;
  const reply = theirs && !theirs.wait ? think(game) : null;
  if (!battle.choose('p1', choice)) return false;
  if (reply && !battle.choose('p2', reply)) battle.choose('p2', 'default');
  advance(game);
  game.from = from;
  game.done.push(choice);
  return true;
}

const STATS = {atk: 'Attack', def: 'Defense', spa: 'Sp. Atk', spd: 'Sp. Def', spe: 'Speed', accuracy: 'accuracy', evasion: 'evasiveness'};
const STATUS = {brn: 'was burned', par: 'was paralyzed', slp: 'fell asleep', frz: 'was frozen', psn: 'was poisoned', tox: 'was badly poisoned'};
const CANT = {par: 'is paralyzed and could not move', slp: 'is fast asleep', frz: 'is frozen', flinch: 'flinched', recharge: 'must recharge'};

function tell(battle, from) {
  const out = [];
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
    switch (p[1]) {
      case 'move': out.push(name(p[2]) + ' used ' + p[3] + '.'); break;
      case 'switch': case 'drag': out.push(name(p[2]) + ' came out.'); break;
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
      case '-heal': out.push(name(p[2]) + ' got HP back.'); break;
      case '-terastallize': out.push(name(p[2]) + ' Terastallized into ' + p[3] + '!'); break;
      case 'cant': out.push(name(p[2]) + ' ' + (CANT[p[3]] || 'could not move') + '.'); break;
      default: break;
    }
  }
  return out;
}

function view(game) {
  const battle = game.battle;
  const request = battle.ended ? null : battle.p1.activeRequest;
  const team = (side) => side.pokemon.map((p) => ({
    slot: p.slot, hp: p.fainted ? 0 : p.hp, maxhp: p.maxhp, fainted: !!p.fainted, active: !!p.isActive, status: p.fainted ? '' : p.status,
    order: side.pokemon.indexOf(p) + 1, tera: p.terastallized || '', teraType: p.teraType,
  })).sort((a, b) => a.slot - b.slot);
  const active = request && request.active ? request.active[0] : null;
  return {
    turn: battle.turn,
    told: tell(battle, game.from),
    mine: team(battle.p1),
    foe: team(battle.p2),
    moves: active ? active.moves.map((m) => {
      const slot = battle.p1.active[0].moveSlots.find((s) => s.id === m.id);
      return {name: m.move, pp: m.pp === undefined ? (slot ? slot.pp : 1) : m.pp, maxpp: m.maxpp === undefined ? (slot ? slot.maxpp : 1) : m.maxpp, disabled: !!m.disabled};
    }) : [],
    canTera: !!(active && active.canTerastallize),
    trapped: !!(active && (active.trapped || active.maybeTrapped)),
    mustSwitch: !!(request && request.forceSwitch),
    over: !!battle.ended,
    won: battle.ended && battle.winner === 'You',
  };
}

globalThis.paldea = (text) => {
  try {
    const input = JSON.parse(text);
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
