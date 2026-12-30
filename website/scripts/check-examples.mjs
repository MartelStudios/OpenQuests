// Fails the build when a JSON example of the documentation does not parse
import { globSync, readFileSync } from 'node:fs';

const failures = [];
let count = 0;

for (const file of globSync('src/content/docs/**/*.{md,mdx}')) {
  const page = readFileSync(file, 'utf8').replaceAll('\r\n', '\n');
  for (const [, example] of page.matchAll(/^ *```json[^\n]*\n(.*?)^ *```/gms)) {
    count++;
    try {
      JSON.parse(example);
    } catch (error) {
      failures.push(`${file}: ${error.message}\n${example}`);
    }
  }
}

if (count === 0) failures.push('No JSON example found, the pages moved or the pattern is wrong.');
if (failures.length > 0) {
  console.error(failures.join('\n'));
  process.exit(1);
}
console.log(`${count} JSON examples parse.`);
