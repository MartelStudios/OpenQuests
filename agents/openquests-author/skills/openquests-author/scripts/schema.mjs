// Prints schema definitions as one line per field, without Hytale boilerplate.
// Usage: node scripts/schema.mjs <Type value | definition name | asset schema, e.g. OpenQuestAsset>
import fs from 'node:fs';
import { fileURLToPath } from 'node:url';

const dir = fileURLToPath(new URL('../schemas/', import.meta.url));
const definitions = JSON.parse(fs.readFileSync(dir + 'common.json', 'utf8')).definitions;
const name = process.argv[2];
if (!name) {
  console.error('Usage: node scripts/schema.mjs <Type | Definition | AssetSchema>');
  process.exit(2);
}
const refName = ref => ref.split('/').at(-1);
const typeOf = node => node.$ref ? refName(node.$ref)
  : node.const !== undefined ? JSON.stringify(node.const)
  : node.enum ? node.enum.join(' | ')
  : node.anyOf ? node.anyOf.filter(option => option.type !== 'null').map(typeOf).join(' | ')
  : node.type === 'array' ? typeOf(node.items ?? {}) + '[]'
  : node.type === 'object' && node.additionalProperties ? 'map of ' + typeOf(node.additionalProperties)
  : [node.type].flat().filter(type => type && type !== 'null').join(' | ') || 'any';
const firstLine = text => text ? '. ' + text.split('\n')[0] : '';

function print(match) {
  if (match.anyOf && !match.properties) {
    console.log((match.title ?? name) + ' is one of (Type: definition):');
    for (const option of match.anyOf.filter(option => option.$ref)) {
      const type = definitions[refName(option.$ref)]?.properties?.Type?.const;
      console.log('  ' + (type ?? '-') + ': ' + refName(option.$ref));
    }
    return;
  }
  console.log((match.title ?? name) + firstLine(match.description));
  for (const [field, node] of Object.entries(match.properties ?? {})) {
    if (field.startsWith('$') || field === 'Parent') continue;
    const required = match.required?.includes(field) ? ' (required)' : '';
    const fallback = node.default !== undefined ? ' = ' + JSON.stringify(node.default) : '';
    console.log('  ' + field + ': ' + typeOf(node) + fallback + required + firstLine(node.description));
  }
}

// A Type value can name several definitions, such as the Deliver quest and the Deliver action.
const assetFile = dir + name + '.json';
const matches = fs.existsSync(assetFile) ? [JSON.parse(fs.readFileSync(assetFile, 'utf8'))]
  : definitions[name] ? [definitions[name]]
  : Object.values(definitions).filter(definition => definition.properties?.Type?.const === name);
if (!matches.length) {
  console.error('No definition, Type or asset schema named ' + name);
  process.exit(1);
}
matches.forEach(print);
