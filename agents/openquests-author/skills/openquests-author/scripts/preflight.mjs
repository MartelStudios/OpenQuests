import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import Ajv from 'ajv';

const [pack, expectedFile, identityFile] = process.argv.slice(2);
const schemas = fileURLToPath(new URL('../schemas/', import.meta.url));
const read = file => fs.readFileSync(file, 'utf8').replace(/^\uFEFF/, '');
const readJson = file => JSON.parse(read(file));
const walk = dir => fs.readdirSync(dir, { withFileTypes: true }).flatMap(entry => {
  const file = path.join(dir, entry.name);
  return entry.isDirectory() ? walk(file) : [file];
});
const errors = [];
const warnings = [];
const expected = new Set();
const ids = new Set();
const strings = new Set();
const languages = new Map();
const langPrefixes = new Set();
const bareLangKeys = new Set();
const assets = [];
const ajv = new Ajv({ strict: false, validateFormats: false, allErrors: true });
const stores = new Map();

for (const file of fs.readdirSync(schemas).filter(file => file.endsWith('.json'))) {
  const schema = readJson(path.join(schemas, file));
  ajv.addSchema(schema, file);
  if (schema.hytale?.path) {
    stores.set(schema.hytale.path.replace(/\/$/, ''), file);
  }
}

const manifest = readJson(path.join(pack, 'manifest.json'));
if (manifest.IncludesAssetPack !== true || manifest.Main || !manifest.Group || !manifest.Name) {
  throw new Error('Expected an asset-only manifest with Group, Name and IncludesAssetPack: true.');
}

const server = path.join(pack, 'Server');
for (const file of walk(server)) {
  const relative = path.relative(server, file).split(path.sep).join('/');
  if (relative.startsWith('Languages/') && file.endsWith('.lang')) {
    const [, locale, ...parts] = relative.split('/');
    const prefix = parts.join('.').slice(0, -5);
    langPrefixes.add(prefix + '.');
    const keys = languages.get(locale) ?? new Set();
    languages.set(locale, keys);
    for (const [index, line] of read(file).split(/\r?\n/).entries()) {
      if (!line.trim() || line.trimStart().startsWith('#')) continue;
      const match = line.match(/^\s*([^=\s]+)\s*=/);
      if (!match) {
        errors.push(relative + ':' + (index + 1) + ': expected key = value');
        continue;
      }
      const key = prefix + '.' + match[1];
      bareLangKeys.add(match[1]);
      if (match[1].startsWith(prefix + '.')) errors.push(relative + ': repeated file prefix in ' + match[1]);
      if (keys.has(key)) errors.push(relative + ': duplicate lang key ' + key);
      keys.add(key);
    }
    continue;
  }
  if (!file.endsWith('.json')) continue;
  try {
    const asset = readJson(file);
    const id = path.basename(file, '.json');
    ids.add(id);
    assets.push(asset);
    const store = [...stores.keys()].find(folder => relative.startsWith(folder + '/'));
    if (!store) {
      if (/^Open(?:Quests|Dialogues)\//.test(relative)) errors.push(relative + ': unknown asset folder');
      continue;
    }
    const schema = stores.get(store);
    const validate = ajv.getSchema(schema);
    if (!validate(asset)) {
      // The root schemas are an anyOf of every codec type, whose errors are noise: for a known
      // Type, validate against its own definition, since ajv paths inside a $ref lose the branch.
      const root = ajv.schemas[schema].schema;
      const definitions = ajv.schemas['common.json'].schema.definitions;
      const branch = root.anyOf?.find(option =>
        definitions[option.$ref?.split('/').at(-1)]?.properties?.Type?.const === asset?.Type);
      const types = (root.anyOf ?? []).map(option =>
        definitions[option.$ref?.split('/').at(-1)]?.properties?.Type?.const).filter(Boolean);
      const validateType = branch && ajv.getSchema(branch.$ref);
      const diagnostics = validateType && !validateType(asset) ? validateType.errors : validate.errors;
      // A Type another mod registers is not in the bundled schemas: only the server boot can check it.
      if (!branch && typeof asset?.Type === 'string' && types.length) {
        warnings.push(relative + ': Type "' + asset.Type + '" is not in the bundled schemas, only the server boot checks it.' +
          ' Bundled types: ' + types.join(', '));
      } else errors.push(relative + ': ' + ajv.errorsText(diagnostics.map(error => error.keyword === 'additionalProperties'
          ? { ...error, message: 'has unknown field "' + error.params.additionalProperty + '"' }
          : error)));
    }
    const row = [store, id].join('\t');
    if (expected.has(row)) errors.push(relative + ': duplicate ID in ' + store);
    expected.add(row);
    if (store === 'NPC/Groups') {
      for (const role of asset.IncludeRoles ?? []) {
        if (/^[a-zA-Z0-9_-]+$/.test(role)) expected.add([store, id, role].join('\t'));
      }
    }
  } catch (error) {
    errors.push(relative + ': ' + error.message);
  }
}

function collect(value, field) {
  if (typeof value === 'string') {
    strings.add(value);
    if ((field?.endsWith('Key') || ['Text', 'Name', 'Epithet'].includes(field))
        && (bareLangKeys.has(value) || /^(quest|dialogue|character|chapter(?:-group)?|category)\.[\w.-]+$/.test(value))) {
      errors.push('Missing lang file prefix: ' + value);
    }
  } else if (Array.isArray(value)) {
    for (const entry of value) collect(entry, field);
  } else if (value && typeof value === 'object') {
    for (const [key, entry] of Object.entries(value)) if (!key.startsWith('$')) collect(entry, key);
  }
}
for (const asset of assets) collect(asset);

const prefixes = new Set([...ids].filter(id => id.includes('_')).map(id => id.split('_')[0]));
prefixes.add(manifest.Name);
for (const value of strings) {
  if (/^[\w]+_[\w]+$/.test(value) && prefixes.has(value.split('_')[0]) && !ids.has(value)) {
    errors.push('Undeclared pack ID: ' + value);
  }
}

const defined = new Set([...languages.values()].flatMap(keys => [...keys]));
langPrefixes.add(manifest.Name.toLowerCase() + '.');
const used = new Set([...strings].filter(value => defined.has(value) ||
  (/^[\w.-]+$/.test(value) && [...langPrefixes].some(prefix => value.startsWith(prefix)))));
if (used.size && !languages.has('en-US')) errors.push('Missing en-US fallback locale');
for (const [locale, keys] of languages) {
  for (const key of new Set([...defined, ...used])) {
    if (!keys.has(key)) errors.push(locale + ': missing lang key ' + key);
  }
}
for (const warning of warnings) console.warn('WARNING: ' + warning);
for (const key of defined) if (!used.has(key)) errors.push('Unused lang key: ' + key);
if (!expected.size) errors.push('No assets found in the supported folders');
if (errors.length) {
  for (const error of new Set(errors)) console.error(error);
  process.exitCode = 1;
} else {
  if (expectedFile) fs.writeFileSync(expectedFile, [...expected].join('\n') + '\n');
  if (identityFile) fs.writeFileSync(identityFile, manifest.Group + ':' + manifest.Name + '\n');
  console.log('PREFLIGHT PASSED');
}
