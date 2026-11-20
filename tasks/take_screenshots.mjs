import fs from 'node:fs';
import path from 'node:path';
import { runFigma } from './run_figma.mjs';

const script = `
const nodes = figma.currentPage.children.filter(c => 
  c.name.includes('Screen 0') || c.name.includes('Screen 4') || c.name.includes('Screen 5') || c.name.includes('Screen 6') || c.name.includes('User Flow')
);

const exports = [];
for (const n of nodes) {
  const bytes = await n.exportAsync({ format: 'PNG', constraint: { type: 'SCALE', value: 1 } });
  exports.push({
    id: n.id,
    name: n.name,
    base64: figma.base64Encode(bytes)
  });
}
return exports;
`;

async function main() {
  console.log('Exporting screenshots...');
  const res = await runFigma(script, 60000);
  const outDir = path.resolve('tasks/screenshots');
  fs.mkdirSync(outDir, { recursive: true });

  for (const item of res.result) {
    const filename = item.name.replace(/[^a-zA-Z0-9_-]/g, '_') + '.png';
    const filePath = path.join(outDir, filename);
    fs.writeFileSync(filePath, Buffer.from(item.base64, 'base64'));
    console.log('Saved:', filePath);
  }
}

main().catch(err => {
  console.error(err);
  process.exit(1);
});
