import fs from 'node:fs';
import path from 'node:path';
import { runFigma } from './run_figma.mjs';

const script = `
const nodes = figma.currentPage.children.filter(c => 
  c.name.startsWith('Layar') || c.name.startsWith('Alur Pengguna') || c.name.startsWith('Sistem Desain')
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
  console.log('Exporting all Indonesian Figma screenshots...');
  const res = await runFigma(script, 120000);
  const outDir = path.resolve('tasks/screenshots');
  const docsDir = path.resolve('docs');
  fs.mkdirSync(outDir, { recursive: true });
  fs.mkdirSync(docsDir, { recursive: true });

  for (const item of res.result) {
    const filename = item.name.replace(/[^a-zA-Z0-9_-]/g, '_') + '.png';
    const filePath = path.join(outDir, filename);
    const buffer = Buffer.from(item.base64, 'base64');
    fs.writeFileSync(filePath, buffer);
    console.log('Saved:', filePath);

    // Map to docs reference files
    if (item.name.includes('Layar 0')) fs.writeFileSync(path.join(docsDir, 'layar_0_sambutan.png'), buffer);
    if (item.name.includes('Layar 1')) fs.writeFileSync(path.join(docsDir, 'layar_1_setup_lokasi.png'), buffer);
    if (item.name.includes('Layar 2 - Jadwal Kuliah Hari Ini')) fs.writeFileSync(path.join(docsDir, 'layar_2_hari_ini.png'), buffer);
    if (item.name.includes('Layar 2 - Hari Bebas')) fs.writeFileSync(path.join(docsDir, 'layar_2_hari_bebas.png'), buffer);
    if (item.name.includes('Layar 3 - Jadwal Kuliah Mingguan')) fs.writeFileSync(path.join(docsDir, 'layar_3_mingguan.png'), buffer);
    if (item.name.includes('Layar 3 - Hari Tanpa')) fs.writeFileSync(path.join(docsDir, 'layar_3_rabu_kosong.png'), buffer);
    if (item.name.includes('Layar 4')) fs.writeFileSync(path.join(docsDir, 'layar_4_formulir_kuliah.png'), buffer);
    if (item.name.includes('Layar 5A')) fs.writeFileSync(path.join(docsDir, 'layar_5a_dialog_bentrok.png'), buffer);
    if (item.name.includes('Layar 5B')) fs.writeFileSync(path.join(docsDir, 'layar_5b_detail_cuaca.png'), buffer);
    if (item.name.includes('Layar 6')) fs.writeFileSync(path.join(docsDir, 'layar_6_pengaturan.png'), buffer);
    if (item.name.includes('Alur Pengguna')) fs.writeFileSync(path.join(docsDir, 'alur_pengguna_navigasi.png'), buffer);
    if (item.name.includes('Sistem Desain')) fs.writeFileSync(path.join(docsDir, 'sistem_desain_pustaka.png'), buffer);
  }
}

main().catch(err => {
  console.error(err);
  process.exit(1);
});
