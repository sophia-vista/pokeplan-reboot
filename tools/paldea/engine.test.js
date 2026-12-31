import assert from 'node:assert/strict';
import test from 'node:test';
import '../../assets/paldea/showdown.js';

const charizard = {num: 6, form: 'charizard', moves: ['ember', 'growl'], level: 50};
const blissey = {num: 242, form: 'blissey', moves: ['splash'], level: 50};
function play(key, lead, ...choices) {
  const result = JSON.parse(globalThis.paldea(JSON.stringify({
    key, seed: 1, slips: 0, mine: [lead, {...blissey, band: true}], foe: [blissey], choices,
  })));
  assert.ok(!result.error, result.error);
  return result;
}

test('Protean appears once across two turns and survives replay', () => {
  const cat = {num: 908, form: 'meowscarada', ability: 'protean', moves: ['night-slash', 'flower-trick'], level: 50};
  const first = play('cat', cat, 'move 1');
  assert.ok(first.told.some(line => line.includes('Protean') && line.includes('Dark')));
  const second = play('cat', cat, 'move 1', 'move 2');
  assert.equal(second.mine[0].types, 'Dark');
  assert.equal(second.history.filter(line => line.includes('Protean')).length, 1);
  assert.ok(second.history.includes('Turn 2'));
  assert.ok(second.history.every(line => !line.includes('—')));
  assert.deepEqual(play('reload', cat, 'move 1', 'move 2'), second);
});

test('opponents with the same name reveal moves separately, including after replay', () => {
  const input = {
    key: 'duplicates', seed: 1, slips: 0,
    mine: [{...charizard, level: 100, moves: ['splash', 'flamethrower']}],
    foe: [
      {num: 10, form: 'caterpie', level: 1, moves: ['splash']},
      {num: 10, form: 'caterpie', level: 1, moves: ['tackle']},
    ],
    choices: ['move 1', 'move 2'],
  };
  const run = () => JSON.parse(globalThis.paldea(JSON.stringify(input)));
  const first = run();
  assert.deepEqual(first.foe.map(mon => mon.details), [['Seen moves, Splash'], []]);
  play('another battle', charizard);
  assert.deepEqual(run(), first);
});

test('Mega Stone selects the right form and consumes the team transformation', () => {
  const lead = {...charizard, mega: 'charizard-mega-x'};
  assert.ok(play('mega', lead).canMega);
  const view = play('mega', lead, 'move 1 mega');
  assert.ok(view.mine[0].mega);
  assert.equal(view.mine[0].types, 'Fire / Dragon');
  const switched = play('mega', lead, 'move 1 mega', 'switch 2');
  assert.ok(!switched.canMax && !switched.canTera);
  assert.equal(play('plain', charizard, 'move 1 mega').accepted, false);
});

test('Dynamax doubles HP, supplies Max Moves for three turns and expires', () => {
  const lead = {...charizard, band: true};
  const start = play('band', lead);
  assert.ok(start.canMax);
  assert.equal(start.moves[1].maxName, 'Max Guard');
  const move = 'move 1 dynamax';
  const first = play('band', lead, move);
  assert.equal(first.mine[0].maxhp, 2 * start.mine[0].maxhp);
  assert.ok(first.history.some(line => line.includes('Max Flare')));
  assert.ok(play('band', lead, move, 'move 1').mine[0].maxed);
  const end = play('band', lead, move, 'move 1', 'move 1');
  assert.equal(end.mine[0].maxhp, start.mine[0].maxhp);
  assert.ok(!end.canMax && !end.canTera && !end.mine[0].maxed);
  assert.equal(play('plain', charizard, move).accepted, false);
  assert.ok(!play('switch', lead, move, 'switch 2').mine[0].maxed);
  assert.equal(play('tera', lead, 'move 1 terastallize', move).accepted, false);
});

test('Dynamax HP scaling does not count as healing or damage', () => {
  const lead = {...charizard, band: true};
  const run = choices => JSON.parse(globalThis.paldea(JSON.stringify({
    key: 'hp', seed: 2, slips: 0, mine: [lead], foe: [{...blissey, moves: ['tackle']}], choices,
  })));
  const view = run(['move 1 dynamax']);
  const player = view.mine[0];
  const lost = player.maxhp - player.hp;
  assert.ok(lost > 0);
  assert.ok(view.history.includes('Charizard, -' + lost + ' HP, ' + player.hp + '/' + player.maxhp + ' HP'));
  const moves = ['move 1 dynamax', 'move 1', 'move 1'];
  const expired = run(moves);
  const normal = run([...moves, 'move 1']);
  const damage = expired.mine[0].hp - normal.mine[0].hp;
  assert.ok(normal.history.some(line => line.startsWith('Charizard, -' + damage + ' HP, ' + normal.mine[0].hp + '/')));
});

test('Details shows type hints, Max Move power, field turns and revealed attacks only', () => {
  const lead = {...charizard, band: true};
  const run = choices => JSON.parse(globalThis.paldea(JSON.stringify({
    key: 'details', seed: 9, slips: 0, mine: [lead],
    foe: [{num: 9, form: 'blastoise', level: 50, moves: ['splash', 'growl']}], choices,
  })));
  const initial = run([]);
  assert.deepEqual(initial.foe[0].details, []);
  assert.equal(initial.moves[0].info.match, '×0.5');
  assert.match(initial.moves[0].maxInfo.summary, /90 power/);
  assert.equal(initial.moves[1].info.match, '');
  const next = run(['move 1 dynamax']);
  assert.deepEqual(next.foe[0].details, ['Seen moves, Splash']);
  assert.match(next.mine[0].changes, /Dynamax \(2t\)/);
  assert.ok(next.field.some(value => value.includes('4t')));
  assert.deepEqual(run(['move 1 dynamax']), next);
});
