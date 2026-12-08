// Migrates OpenQuests pack JSON from v5 to v6 in place, touching only the fields that moved.
// Usage: node migrate-v6.mjs <pack folder or json file>...
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const SOURCE_TYPES = { PlayerConnect: 'Connect', PlayerEnterWorld: 'EnterWorld' };
const POLICIES = {
  Once: {},
  AfterEnd: { PerOccasion: 'EachTime', WhileRunning: 'Wait' },
  Replace: { PerOccasion: 'EachTime', WhileRunning: 'Replace' }
};

// Parses JSON keeping where each value and member sits, so edits leave the rest of the text as written.
function parse(text) {
  let i = 0;
  const space = () => { while (/\s/.test(text[i] ?? '')) i++; };
  const fail = what => { throw new Error(`${what} at offset ${i}`); };
  const string = () => {
    const start = i++;
    while (text[i] !== '"') { if (i >= text.length) fail('Unterminated string'); i += text[i] === '\\' ? 2 : 1; }
    i++;
    return JSON.parse(text.slice(start, i));
  };
  const value = () => {
    space();
    const start = i;
    if (text[i] === '{') {
      i++;
      const members = [];
      space();
      if (text[i] === '}') i++;
      else for (;;) {
        space();
        const keyStart = i;
        const key = string();
        space();
        if (text[i++] !== ':') fail('Expected :');
        const node = value();
        members.push({ key, keyStart, node });
        space();
        if (text[i] === ',') { i++; continue; }
        if (text[i++] !== '}') fail('Expected }');
        break;
      }
      return { kind: 'object', members, start, end: i };
    }
    if (text[i] === '[') {
      i++;
      const items = [];
      space();
      if (text[i] === ']') i++;
      else for (;;) {
        items.push(value());
        space();
        if (text[i] === ',') { i++; continue; }
        if (text[i++] !== ']') fail('Expected ]');
        break;
      }
      return { kind: 'array', items, start, end: i };
    }
    if (text[i] === '"') return { kind: 'string', value: string(), start, end: i };
    const literal = /^(-?\d+(\.\d+)?([eE][+-]?\d+)?|true|false|null)/.exec(text.slice(i));
    if (!literal) fail('Unexpected character');
    i += literal[0].length;
    return { kind: 'literal', value: JSON.parse(literal[0]), start, end: i };
  };
  const root = value();
  space();
  if (i !== text.length) fail('Trailing text');
  return root;
}

const member = (object, key) => object.members.find(entry => entry.key === key);
const plain = (text, node) => JSON.parse(text.slice(node.start, node.end));

// Migrates one file's text; returns it unchanged when nothing is v5.
export function migrate(raw, file = 'input') {
  const bom = raw.startsWith('\uFEFF') ? '\uFEFF' : '';
  const text = raw.slice(bom.length);
  const eol = text.includes('\r\n') ? '\r\n' : '\n';
  const indent = (/\n([ \t]+)\S/.exec(text) ?? [, '  '])[1];
  const edits = [];

  const lineIndent = offset => /[ \t]*$/.exec(text.slice(text.lastIndexOf('\n', offset - 1) + 1, offset))[0];
  const write = (entry, key, value) => {
    const lines = JSON.stringify(value, null, indent).split('\n');
    const margin = lineIndent(entry.keyStart);
    return `${JSON.stringify(key)}: ${lines.map((line, n) => (n ? margin : '') + line).join(eol)}`;
  };
  const replace = (entry, key, value) => edits.push({ start: entry.keyStart, end: entry.node.end, text: write(entry, key, value) });
  const remove = (object, entry) => {
    const at = object.members.indexOf(entry);
    if (at > 0) edits.push({ start: object.members[at - 1].node.end, end: entry.node.end, text: '' });
    else if (object.members.length > 1) edits.push({ start: entry.keyStart, end: object.members[1].keyStart, text: '' });
    else edits.push({ start: object.start + 1, end: object.end - 1, text: '' });
  };
  const questIds = node => {
    const items = node.kind === 'array' ? node.items : [node];
    if (items.some(item => item.kind !== 'string')) {
      throw new Error(`${file}: a quest written inline cannot move into an assignment, which lists quest ids only: give it its own file`);
    }
    return items.map(item => item.value);
  };

  const visit = node => {
    if (node.kind === 'array') return node.items.forEach(visit);
    if (node.kind !== 'object') return;
    const type = member(node, 'Type')?.node.value;
    const moved = new Set();

    const quest = member(node, 'Quest');
    if (type === 'AssignQuest' && quest) {
      replace(quest, 'Assignment', { Source: { Type: 'OnDemand' }, Policy: { PerOccasion: 'EachTime' }, QuestAssetIds: questIds(quest.node) });
      moved.add(quest);
    }

    const ids = member(node, 'QuestAssetIds');
    const shared = member(node, 'Shared');
    if (type === 'GrantQuest' && (ids || shared)) {
      if (!ids) throw new Error(`${file}: GrantQuest has Shared but no QuestAssetIds`);
      const assignment = { Source: { Type: 'OnDemand' } };
      if (shared && plain(text, shared.node) === true) assignment.Scope = { Type: 'Chain' };
      assignment.Line = 'Continue';
      assignment.QuestAssetIds = questIds(ids.node);
      replace(ids, 'Assignment', assignment);
      if (shared) remove(node, shared);
      moved.add(ids).add(shared);
    }

    const trigger = member(node, 'Trigger');
    if (trigger?.node.kind === 'object') {
      edits.push({ start: trigger.keyStart, end: trigger.keyStart + '"Trigger"'.length, text: '"Source"' });
      const source = member(trigger.node, 'Type')?.node;
      if (source?.kind === 'string' && SOURCE_TYPES[source.value]) edits.push({ start: source.start, end: source.end, text: JSON.stringify(SOURCE_TYPES[source.value]) });
      trigger.node.members.forEach(entry => visit(entry.node));
      moved.add(trigger);
    }

    const repeat = member(node, 'Repeat');
    if (repeat?.node.kind === 'object') {
      const { Type: kind = 'Once', ...rest } = plain(text, repeat.node);
      if (!POLICIES[kind]) throw new Error(`${file}: unknown Repeat type ${kind}`);
      const policy = { ...POLICIES[kind], ...rest };
      if (Object.keys(policy).length) replace(repeat, 'Policy', policy);
      else remove(node, repeat);
      moved.add(repeat);
    }

    node.members.filter(entry => !moved.has(entry)).forEach(entry => visit(entry.node));
  };

  visit(parse(text));
  if (!edits.length) return raw;
  let out = text;
  for (const edit of edits.sort((a, b) => b.start - a.start)) out = out.slice(0, edit.start) + edit.text + out.slice(edit.end);
  return bom + out;
}

const walk = target => fs.statSync(target).isDirectory()
  ? fs.readdirSync(target, { withFileTypes: true })
      .filter(entry => !['node_modules', 'build', '.git'].includes(entry.name))
      .flatMap(entry => walk(path.join(target, entry.name)))
  : target.endsWith('.json') ? [target] : [];

if (process.argv[1] && fileURLToPath(import.meta.url) === path.resolve(process.argv[1])) {
  const targets = process.argv.slice(2);
  if (!targets.length) {
    console.error('Usage: node migrate-v6.mjs <pack folder or json file>...');
    process.exit(2);
  }
  let changed = 0;
  for (const file of targets.flatMap(walk)) {
    const raw = fs.readFileSync(file, 'utf8');
    const out = migrate(raw, file);
    if (out !== raw) {
      fs.writeFileSync(file, out);
      console.log(file);
      changed++;
    }
  }
  console.log(`${changed} file(s) migrated`);
}
