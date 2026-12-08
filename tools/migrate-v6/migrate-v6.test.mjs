import test from 'node:test';
import assert from 'node:assert/strict';
import { migrate } from './migrate-v6.mjs';

const lines = (...rows) => rows.join('\n') + '\n';

test('an assignment moves to Source and Policy', () => {
  const v5 = lines(
    '{',
    '  "Trigger": {',
    '    "Type": "PlayerEnterWorld",',
    '    "World": "default"',
    '  },',
    '  "Repeat": {',
    '    "Type": "AfterEnd",',
    '    "Max": 2',
    '  },',
    '  "QuestAssetIds": [ "Daily" ]',
    '}');
  assert.equal(migrate(v5), lines(
    '{',
    '  "Source": {',
    '    "Type": "EnterWorld",',
    '    "World": "default"',
    '  },',
    '  "Policy": {',
    '    "PerOccasion": "EachTime",',
    '    "WhileRunning": "Wait",',
    '    "Max": 2',
    '  },',
    '  "QuestAssetIds": [ "Daily" ]',
    '}'));
});

test('Repeat Once with nothing else goes, Replace fails the old line', () => {
  assert.equal(migrate('{ "Trigger": { "Type": "PlayerConnect" }, "Repeat": { "Type": "Once" } }'), '{ "Source": { "Type": "Connect" } }');
  assert.equal(migrate('{ "Repeat": { "Type": "Once" }, "Trigger": { "Type": "Schedule" } }'), '{ "Source": { "Type": "Schedule" } }');
  assert.match(migrate('{"Repeat":{"Type":"Replace"}}'), /"PerOccasion": "EachTime",\n\s+"WhileRunning": "Replace"/);
});

test('AssignQuest hands its quest at every answer, as v5 did', () => {
  const v5 = '\uFEFF{\r\n\t"Actions": [\r\n\t\t{\r\n\t\t\t"Type": "AssignQuest",\r\n\t\t\t"Quest": "Elder"\r\n\t\t}\r\n\t]\r\n}\r\n';
  assert.equal(migrate(v5), '\uFEFF{\r\n\t"Actions": [\r\n\t\t{\r\n\t\t\t"Type": "AssignQuest",\r\n\t\t\t"Assignment": {\r\n'
    + '\t\t\t\t"Source": {\r\n\t\t\t\t\t"Type": "OnDemand"\r\n\t\t\t\t},\r\n'
    + '\t\t\t\t"Policy": {\r\n\t\t\t\t\t"PerOccasion": "EachTime"\r\n\t\t\t\t},\r\n'
    + '\t\t\t\t"QuestAssetIds": [\r\n\t\t\t\t\t"Elder"\r\n\t\t\t\t]\r\n'
    + '\t\t\t}\r\n\t\t}\r\n\t]\r\n}\r\n');
});

test('GrantQuest continues the chain, shared through the Chain scope', () => {
  const shared = JSON.parse(migrate('{ "Rewards": [ { "Type": "GrantQuest", "Shared": true, "AutoClaim": true, "QuestAssetIds": [ "A", "B" ] } ] }'));
  assert.deepEqual(shared.Rewards[0], {
    Type: 'GrantQuest',
    AutoClaim: true,
    Assignment: { Source: { Type: 'OnDemand' }, Scope: { Type: 'Chain' }, Line: 'Continue', QuestAssetIds: ['A', 'B'] }
  });
  const own = JSON.parse(migrate('{ "Type": "GrantQuest", "QuestAssetIds": [ "A" ], "Shared": false }'));
  assert.deepEqual(own, { Type: 'GrantQuest', Assignment: { Source: { Type: 'OnDemand' }, Line: 'Continue', QuestAssetIds: ['A'] } });
});

test('other objects named Quest or listing quests are left as they are', () => {
  const kept = '{ "Type": "SetQuestState", "Quest": "A", "Next": { "QuestAssetIds": [ "B" ] } }';
  assert.equal(migrate(kept), kept);
});

test('running twice changes nothing more', () => {
  const v5 = '{ "Type": "GrantQuest", "Shared": true, "QuestAssetIds": [ "A" ], "Then": { "Type": "AssignQuest", "Quest": "B" } }';
  const once = migrate(v5);
  assert.notEqual(once, v5);
  assert.equal(migrate(once), once);
});

test('a quest written inline stops the migration, naming the file', () => {
  assert.throws(() => migrate('{ "Type": "AssignQuest", "Quest": { "Objectives": [] } }', 'Elder.json'), /Elder\.json: a quest written inline/);
  assert.throws(() => migrate('{ "Type": "GrantQuest", "QuestAssetIds": [ { "Objectives": [] } ] }', 'Next.json'), /Next\.json/);
});
