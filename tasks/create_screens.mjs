import fs from 'node:fs';
import { runFigma } from './run_figma.mjs';

const figmaScript = `
// Load required fonts
await figma.loadFontAsync({ family: 'Inter', style: 'Regular' });
await figma.loadFontAsync({ family: 'Inter', style: 'Medium' });
await figma.loadFontAsync({ family: 'Inter', style: 'Semi Bold' });
await figma.loadFontAsync({ family: 'Inter', style: 'Bold' });

// Colors helper
const rgb = (hex, a = 1) => {
  const h = hex.replace('#', '');
  const r = parseInt(h.substring(0, 2), 16) / 255;
  const g = parseInt(h.substring(2, 4), 16) / 255;
  return { r, g, b: parseInt(h.substring(4, 6), 16) / 255, a };
};

const solid = (hex, a = 1) => {
  const { r, g, b } = rgb(hex);
  return [{ type: 'SOLID', color: { r, g, b }, opacity: a }];
};

// SVG helper
function svg(xml, width, height, name = 'icon') {
  const node = figma.createNodeFromSvg(xml);
  node.name = name;
  if (width && height) {
    node.rescale(width / node.width);
  }
  return node;
}

// Text helper
function txt(str, { style = 'Regular', size = 14, color = '#0F172A', align = 'LEFT', autoRename = true }) {
  const t = figma.createText();
  t.fontName = { family: 'Inter', style };
  t.fontSize = size;
  t.characters = str;
  t.fills = solid(color);
  t.textAlignHorizontal = align;
  t.autoRename = autoRename;
  return t;
}

// Auto layout frame helper
function autoFrame({ layout = 'VERTICAL', spacing = 0, pt = 0, pb = 0, pl = 0, pr = 0, primary = 'AUTO', counter = 'AUTO', alignPrimary = 'MIN', alignCounter = 'MIN', name = 'Frame' } = {}) {
  const f = figma.createFrame();
  f.name = name;
  f.fills = [];
  f.layoutMode = layout;
  f.itemSpacing = spacing;
  f.paddingTop = pt;
  f.paddingBottom = pb;
  f.paddingLeft = pl;
  f.paddingRight = pr;
  f.primaryAxisAlignItems = alignPrimary;
  f.counterAxisAlignItems = alignCounter;
  f.primaryAxisSizingMode = primary;
  f.counterAxisSizingMode = counter;
  return f;
}

// Wrapped text helper for auto-layout frames
function wrappedTxt(str, parent, { style = 'Regular', size = 14, color = '#0F172A', align = 'LEFT', autoRename = true }) {
  const t = figma.createText();
  t.fontName = { family: 'Inter', style };
  t.fontSize = size;
  t.characters = str;
  t.fills = solid(color);
  t.textAlignHorizontal = align;
  t.autoRename = autoRename;
  parent.appendChild(t);
  if (parent.layoutMode && parent.layoutMode !== 'NONE') {
    t.layoutSizingHorizontal = 'FILL';
    t.textAutoResize = 'HEIGHT';
  }
  return t;
}

// Helper: append child and fill horizontal
function appendFill(parent, child) {
  parent.appendChild(child);
  if (parent.layoutMode && parent.layoutMode !== 'NONE') {
    child.layoutSizingHorizontal = 'FILL';
  }
  return child;
}

// Status bar
function createStatusBar(color = '#0F172A') {
  const bar = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'SPACE_BETWEEN', alignCounter: 'CENTER', pl: 24, pr: 24, pt: 10, pb: 10, primary: 'FIXED', counter: 'FIXED', name: 'Status Bar (Android)' });
  bar.resize(393, 44);

  const time = txt('09:41', { style: 'Semi Bold', size: 14, color });
  bar.appendChild(time);

  const icons = autoFrame({ layout: 'HORIZONTAL', spacing: 8, alignCounter: 'CENTER', name: 'Icons' });
  icons.appendChild(svg(\`<svg width="17" height="12" viewBox="0 0 17 12" fill="none"><rect x="0" y="9" width="3" height="3" rx="0.5" fill="\${color}"/><rect x="4.5" y="6" width="3" height="6" rx="0.5" fill="\${color}"/><rect x="9" y="3" width="3" height="9" rx="0.5" fill="\${color}"/><rect x="13.5" y="0" width="3" height="12" rx="0.5" fill="\${color}"/></svg>\`, 17, 12, 'cellular'));
  icons.appendChild(svg(\`<svg width="16" height="12" viewBox="0 0 16 12" fill="none"><path d="M8 9.5C8.83 9.5 9.5 10.17 9.5 11C9.5 11.83 8.83 12.5 8 12.5C7.17 12.5 6.5 11.83 6.5 11C6.5 10.17 7.17 9.5 8 9.5ZM1.19 3.82C3.12 2.22 5.48 1.34 8 1.34C10.52 1.34 12.88 2.22 14.81 3.82L8 12L1.19 3.82Z" fill="\${color}"/></svg>\`, 16, 12, 'wifi'));
  icons.appendChild(svg(\`<svg width="24" height="12" viewBox="0 0 24 12" fill="none"><rect x="0.5" y="0.5" width="20" height="11" rx="2.5" stroke="\${color}"/><rect x="2" y="2" width="14" height="8" rx="1.5" fill="\${color}"/><path d="M22 4C22.55 4 23 4.45 23 5V7C23 7.55 22.55 8 22 8V4Z" fill="\${color}"/></svg>\`, 24, 12, 'battery'));

  bar.appendChild(icons);
  return bar;
}

// Navigation Bar Indicator
function createNavBar(pillColor = '#0F172A') {
  const nav = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'CENTER', alignCounter: 'CENTER', pb: 4, primary: 'FIXED', counter: 'FIXED', name: 'Navigation Bar (Android)' });
  nav.resize(393, 16);

  const pill = figma.createRectangle();
  pill.name = 'Home Indicator';
  pill.resize(134, 5);
  pill.cornerRadius = 2.5;
  pill.fills = solid(pillColor);
  nav.appendChild(pill);
  return nav;
}

// Clean up existing Screen 4 / Screen 5 / stray nodes
const toRemove = figma.currentPage.children.filter(c => 
  c.name.includes('Screen 4') || 
  c.name.includes('Screen 5') ||
  c.name === 'Form Content Container' ||
  c.name.startsWith('Card: Identitas')
);
for (const node of toRemove) {
  node.remove();
}

console.log('Building Screen 4...');

// -------------------------------------------------------------
// SCREEN 4: COURSE FORM SCREEN (Strict 393 x 852 px)
// -------------------------------------------------------------
const s4 = figma.createFrame();
s4.name = 'Screen 4: Course Form Screen (Tambah Mata Kuliah)';
s4.resize(393, 852);
s4.x = 2000;
s4.y = 0;
s4.fills = solid('#F8FAFC');
s4.clipsContent = true;
figma.currentPage.appendChild(s4);

// Status bar
const s4Status = createStatusBar();
s4Status.x = 0;
s4Status.y = 0;
s4.appendChild(s4Status);

// Top App Bar
const topBar4 = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'SPACE_BETWEEN', alignCounter: 'CENTER', pl: 16, pr: 16, primary: 'FIXED', counter: 'FIXED', name: 'Top App Bar' });
topBar4.resize(393, 50);
topBar4.x = 0;
topBar4.y = 44;
topBar4.fills = solid('#FFFFFF');
topBar4.strokes = solid('#E2E8F0');
topBar4.strokeBottomWeight = 1;
topBar4.strokeTopWeight = 0;
topBar4.strokeLeftWeight = 0;
topBar4.strokeRightWeight = 0;

const leftTop = autoFrame({ layout: 'HORIZONTAL', spacing: 10, alignCounter: 'CENTER', name: 'Left Content' });
leftTop.appendChild(svg(\`<svg width="20" height="20" viewBox="0 0 24 24" fill="none"><path d="M15 19.92L8.48 13.4C7.71 12.63 7.71 11.37 8.48 10.6L15 4.08" stroke="#0F172A" stroke-width="2.2" stroke-miterlimit="10" stroke-linecap="round" stroke-linejoin="round"/></svg>\`, 20, 20, 'back_button'));
leftTop.appendChild(txt('Tambah Mata Kuliah', { style: 'Semi Bold', size: 16, color: '#0F172A' }));
topBar4.appendChild(leftTop);

const saveHeaderBtn = autoFrame({ layout: 'HORIZONTAL', alignCounter: 'CENTER', alignPrimary: 'CENTER', pl: 14, pr: 14, pt: 6, pb: 6, name: 'Simpan Action' });
saveHeaderBtn.fills = solid('#2563EB');
saveHeaderBtn.cornerRadius = 6;
saveHeaderBtn.appendChild(txt('Simpan', { style: 'Semi Bold', size: 12, color: '#FFFFFF' }));
topBar4.appendChild(saveHeaderBtn);

s4.appendChild(topBar4);

// Form Content Container
const scrollContent = autoFrame({ layout: 'VERTICAL', spacing: 8, pl: 14, pr: 14, pt: 6, pb: 6, primary: 'AUTO', counter: 'FIXED', name: 'Form Content Container' });
scrollContent.resize(393, 680);
scrollContent.x = 0;
scrollContent.y = 94;
s4.appendChild(scrollContent);

// CARD 1: Identitas Mata Kuliah
const card1 = autoFrame({ layout: 'VERTICAL', spacing: 6, pl: 12, pr: 12, pt: 8, pb: 8, primary: 'AUTO', counter: 'AUTO', name: 'Card: Identitas Mata Kuliah' });
card1.fills = solid('#FFFFFF');
card1.cornerRadius = 12;
card1.strokes = solid('#E2E8F0');
card1.strokeWeight = 1;
appendFill(scrollContent, card1);

card1.appendChild(txt('INFORMASI PERKULIAHAN', { style: 'Semi Bold', size: 10, color: '#64748B' }));

// Field 1: Course Name
const f1 = autoFrame({ layout: 'VERTICAL', spacing: 3, primary: 'AUTO', counter: 'AUTO', name: 'Field: Nama Mata Kuliah' });
appendFill(card1, f1);
f1.appendChild(txt('Nama Mata Kuliah *', { style: 'Medium', size: 11, color: '#0F172A' }));

const f1Input = autoFrame({ layout: 'HORIZONTAL', alignCounter: 'CENTER', pl: 10, pr: 10, primary: 'AUTO', counter: 'FIXED', name: 'Input Box (Active)' });
f1Input.fills = solid('#FFFFFF');
f1Input.cornerRadius = 8;
f1Input.strokes = solid('#2563EB');
f1Input.strokeWeight = 1.5;
f1Input.resize(341, 34);
f1Input.appendChild(txt('Pemrograman Berorientasi Objek', { style: 'Regular', size: 12, color: '#0F172A' }));
appendFill(f1, f1Input);

const f1Hint = autoFrame({ layout: 'HORIZONTAL', spacing: 4, alignCounter: 'CENTER', primary: 'AUTO', counter: 'AUTO', name: 'Hint' });
f1Hint.appendChild(svg(\`<svg width="11" height="11" viewBox="0 0 14 14" fill="none"><path d="M11.66 3.5L5.24 9.91L2.33 7" stroke="#059669" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></svg>\`, 11, 11, 'valid'));
f1Hint.appendChild(txt('Wajib diisi • Karakter valid', { style: 'Medium', size: 10, color: '#059669' }));
f1.appendChild(f1Hint);

// Field 2: Room
const f2 = autoFrame({ layout: 'VERTICAL', spacing: 3, primary: 'AUTO', counter: 'AUTO', name: 'Field: Ruangan' });
appendFill(card1, f2);
f2.appendChild(txt('Ruangan / Gedung (Opsional)', { style: 'Medium', size: 11, color: '#0F172A' }));

const f2Input = autoFrame({ layout: 'HORIZONTAL', spacing: 6, alignCounter: 'CENTER', pl: 10, pr: 10, primary: 'AUTO', counter: 'FIXED', name: 'Input Box' });
f2Input.fills = solid('#FFFFFF');
f2Input.cornerRadius = 8;
f2Input.strokes = solid('#E2E8F0');
f2Input.strokeWeight = 1;
f2Input.resize(341, 34);
f2Input.appendChild(svg(\`<svg width="14" height="14" viewBox="0 0 24 24" fill="none"><path d="M12 13.43C13.72 13.43 15.12 12.03 15.12 10.31C15.12 8.59 13.72 7.19 12 7.19C10.28 7.19 8.88 8.59 8.88 10.31C8.88 12.03 10.28 13.43 12 13.43Z" stroke="#64748B" stroke-width="1.5"/><path d="M3.62 8.49C5.59 -0.17 18.42 -0.16 20.38 8.5C21.53 13.58 18.37 17.88 15.6 20.54C13.59 22.48 10.41 22.48 8.39 20.54C5.63 17.88 2.47 13.57 3.62 8.49Z" stroke="#64748B" stroke-width="1.5"/></svg>\`, 14, 14, 'pin'));
f2Input.appendChild(txt('Lab Komputer 3, Gd. B Lt. 2', { style: 'Regular', size: 12, color: '#0F172A' }));
appendFill(f2, f2Input);

// CARD 2: Jadwal & Waktu
const card2 = autoFrame({ layout: 'VERTICAL', spacing: 6, pl: 12, pr: 12, pt: 8, pb: 8, primary: 'AUTO', counter: 'AUTO', name: 'Card: Jadwal & Waktu' });
card2.fills = solid('#FFFFFF');
card2.cornerRadius = 12;
card2.strokes = solid('#E2E8F0');
card2.strokeWeight = 1;
appendFill(scrollContent, card2);

card2.appendChild(txt('HARI & WAKTU PERKULIAHAN', { style: 'Semi Bold', size: 10, color: '#64748B' }));

// Field 3: Day Selector Chips
const f3 = autoFrame({ layout: 'VERTICAL', spacing: 3, primary: 'AUTO', counter: 'AUTO', name: 'Field: Hari Kuliah' });
appendFill(card2, f3);
f3.appendChild(txt('Hari Kuliah *', { style: 'Medium', size: 11, color: '#0F172A' }));

const dayRow = autoFrame({ layout: 'HORIZONTAL', spacing: 5, alignCounter: 'CENTER', primary: 'AUTO', counter: 'AUTO', name: 'Day Chip Selector' });
f3.appendChild(dayRow);

const days = [
  { name: 'Senin', short: 'Sen', selected: true },
  { name: 'Selasa', short: 'Sel', selected: false },
  { name: 'Rabu', short: 'Rab', selected: false },
  { name: 'Kamis', short: 'Kam', selected: false },
  { name: 'Jumat', short: 'Jum', selected: false },
  { name: 'Sabtu', short: 'Sab', selected: false },
  { name: 'Minggu', short: 'Min', selected: false },
];

for (const d of days) {
  const chip = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'CENTER', alignCounter: 'CENTER', primary: 'FIXED', counter: 'FIXED', name: 'Chip: ' + d.name });
  chip.resize(42, 26);
  chip.cornerRadius = 6;
  if (d.selected) {
    chip.fills = solid('#2563EB');
    chip.appendChild(txt(d.short, { style: 'Semi Bold', size: 11, color: '#FFFFFF' }));
  } else {
    chip.fills = solid('#FFFFFF');
    chip.strokes = solid('#E2E8F0');
    chip.strokeWeight = 1;
    chip.appendChild(txt(d.short, { style: 'Medium', size: 11, color: '#475569' }));
  }
  dayRow.appendChild(chip);
}

// Field 4: Time Pickers
const f4 = autoFrame({ layout: 'VERTICAL', spacing: 4, primary: 'AUTO', counter: 'AUTO', name: 'Field: Jam Kuliah' });
appendFill(card2, f4);

const timePickersRow = autoFrame({ layout: 'HORIZONTAL', spacing: 8, primary: 'AUTO', counter: 'AUTO', name: 'Time Pickers Row' });
appendFill(f4, timePickersRow);

// Start Time
const startBox = autoFrame({ layout: 'VERTICAL', spacing: 2, primary: 'AUTO', counter: 'AUTO', name: 'Start Time Box' });
appendFill(timePickersRow, startBox);
startBox.appendChild(txt('Jam Mulai *', { style: 'Medium', size: 10, color: '#475569' }));

const startInput = autoFrame({ layout: 'HORIZONTAL', spacing: 6, alignCounter: 'CENTER', pl: 8, pr: 8, primary: 'AUTO', counter: 'FIXED', name: 'Picker: Jam Mulai' });
startInput.fills = solid('#FFFFFF');
startInput.cornerRadius = 6;
startInput.strokes = solid('#E2E8F0');
startInput.strokeWeight = 1;
startInput.resize(165, 32);
startInput.appendChild(svg(\`<svg width="14" height="14" viewBox="0 0 24 24" fill="none"><path d="M12 22C17.52 22 22 17.52 22 12C22 6.48 17.52 2 12 2C6.48 2 2 6.48 2 12C2 17.52 6.48 22 12 22Z" stroke="#64748B" stroke-width="1.5"/><path d="M12 6V12L15 15" stroke="#64748B" stroke-width="1.5" stroke-linecap="round"/></svg>\`, 14, 14, 'clock'));
startInput.appendChild(txt('08:30', { style: 'Semi Bold', size: 13, color: '#0F172A' }));
appendFill(startBox, startInput);

// End Time
const endBox = autoFrame({ layout: 'VERTICAL', spacing: 2, primary: 'AUTO', counter: 'AUTO', name: 'End Time Box' });
appendFill(timePickersRow, endBox);
endBox.appendChild(txt('Jam Selesai *', { style: 'Medium', size: 10, color: '#475569' }));

const endInput = autoFrame({ layout: 'HORIZONTAL', spacing: 6, alignCounter: 'CENTER', pl: 8, pr: 8, primary: 'AUTO', counter: 'FIXED', name: 'Picker: Jam Selesai' });
endInput.fills = solid('#FFFFFF');
endInput.cornerRadius = 6;
endInput.strokes = solid('#2563EB');
endInput.strokeWeight = 1.5;
endInput.resize(165, 32);
endInput.appendChild(svg(\`<svg width="14" height="14" viewBox="0 0 24 24" fill="none"><path d="M12 22C17.52 22 22 17.52 22 12C22 6.48 17.52 2 12 2C6.48 2 2 6.48 2 12C2 17.52 6.48 22 12 22Z" stroke="#2563EB" stroke-width="1.5"/><path d="M12 6V12L15 15" stroke="#2563EB" stroke-width="1.5" stroke-linecap="round"/></svg>\`, 14, 14, 'clock_active'));
endInput.appendChild(txt('10:10', { style: 'Semi Bold', size: 13, color: '#0F172A' }));
appendFill(endBox, endInput);

// Duration & Validation Box
const timeValid = autoFrame({ layout: 'HORIZONTAL', spacing: 5, alignCounter: 'CENTER', pl: 8, pr: 8, pt: 4, pb: 4, primary: 'AUTO', counter: 'AUTO', name: 'Time Validation Indicator' });
timeValid.fills = solid('#ECFDF5');
timeValid.cornerRadius = 6;
timeValid.strokes = solid('#A7F3D0');
timeValid.strokeWeight = 1;
appendFill(f4, timeValid);
timeValid.appendChild(svg(\`<svg width="11" height="11" viewBox="0 0 14 14" fill="none"><path d="M11.66 3.5L5.24 9.91L2.33 7" stroke="#059669" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></svg>\`, 11, 11, 'check'));
timeValid.appendChild(txt('Valid: Durasi 100 mnt (2 SKS) • Selesai setelah mulai', { style: 'Medium', size: 10, color: '#065F46' }));

// CARD 3: Mode Perkuliahan & Pengingat
const card3 = autoFrame({ layout: 'VERTICAL', spacing: 6, pl: 12, pr: 12, pt: 8, pb: 8, primary: 'AUTO', counter: 'AUTO', name: 'Card: Mode & Pengingat' });
card3.fills = solid('#FFFFFF');
card3.cornerRadius = 12;
card3.strokes = solid('#E2E8F0');
card3.strokeWeight = 1;
appendFill(scrollContent, card3);

card3.appendChild(txt('MODE & PENGINGAT CUACA', { style: 'Semi Bold', size: 10, color: '#64748B' }));

// Mode Perkuliahan Options Row
const f5 = autoFrame({ layout: 'VERTICAL', spacing: 3, primary: 'AUTO', counter: 'AUTO', name: 'Field: Mode Perkuliahan' });
appendFill(card3, f5);
f5.appendChild(txt('Mode Perkuliahan', { style: 'Medium', size: 11, color: '#0F172A' }));

const modeRow = autoFrame({ layout: 'HORIZONTAL', spacing: 8, primary: 'AUTO', counter: 'AUTO', name: 'Mode Selection Row' });
appendFill(f5, modeRow);

// Option 1: Tatap Muka
const opt1 = autoFrame({ layout: 'HORIZONTAL', spacing: 6, alignCounter: 'CENTER', pl: 8, pr: 8, pt: 4, pb: 4, primary: 'AUTO', counter: 'AUTO', name: 'Option: Tatap Muka (Selected)' });
opt1.fills = solid('#EFF6FF');
opt1.cornerRadius = 8;
opt1.strokes = solid('#2563EB');
opt1.strokeWeight = 1.5;
appendFill(modeRow, opt1);

opt1.appendChild(svg(\`<svg width="14" height="14" viewBox="0 0 20 20" fill="none"><circle cx="10" cy="10" r="9" stroke="#2563EB" stroke-width="2"/><circle cx="10" cy="10" r="5" fill="#2563EB"/></svg>\`, 14, 14, 'radio_on'));
const opt1Text = autoFrame({ layout: 'VERTICAL', spacing: 1, name: 'Text' });
opt1Text.appendChild(txt('Tatap Muka', { style: 'Semi Bold', size: 11, color: '#1E40AF' }));
opt1Text.appendChild(txt('Rute cuaca aktif', { style: 'Regular', size: 9, color: '#475569' }));
opt1.appendChild(opt1Text);

// Option 2: Daring
const opt2 = autoFrame({ layout: 'HORIZONTAL', spacing: 6, alignCounter: 'CENTER', pl: 8, pr: 8, pt: 4, pb: 4, primary: 'AUTO', counter: 'AUTO', name: 'Option: Kelas Daring' });
opt2.fills = solid('#FFFFFF');
opt2.cornerRadius = 8;
opt2.strokes = solid('#E2E8F0');
opt2.strokeWeight = 1;
appendFill(modeRow, opt2);

opt2.appendChild(svg(\`<svg width="14" height="14" viewBox="0 0 20 20" fill="none"><circle cx="10" cy="10" r="9" stroke="#CBD5E1" stroke-width="1.5"/></svg>\`, 14, 14, 'radio_off'));
const opt2Text = autoFrame({ layout: 'VERTICAL', spacing: 1, name: 'Text' });
opt2Text.appendChild(txt('Kelas Daring', { style: 'Medium', size: 11, color: '#0F172A' }));
opt2Text.appendChild(txt('Tanpa rute cuaca', { style: 'Regular', size: 9, color: '#64748B' }));
opt2.appendChild(opt2Text);

// Active Reminder Toggle Row
const toggleRow = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'SPACE_BETWEEN', alignCounter: 'CENTER', pt: 4, primary: 'AUTO', counter: 'AUTO', name: 'Row: Toggle Pengingat' });
toggleRow.strokes = solid('#F1F5F9');
toggleRow.strokeTopWeight = 1;
toggleRow.strokeBottomWeight = 0;
toggleRow.strokeLeftWeight = 0;
toggleRow.strokeRightWeight = 0;
appendFill(card3, toggleRow);

const toggleText = autoFrame({ layout: 'VERTICAL', spacing: 1, name: 'Text' });
toggleText.appendChild(txt('Aktifkan Pengingat Kuliah', { style: 'Semi Bold', size: 11, color: '#0F172A' }));
toggleText.appendChild(txt('Kirim alarm presisi dan info cuaca', { style: 'Regular', size: 9, color: '#64748B' }));
toggleRow.appendChild(toggleText);

const switchM3 = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'MAX', alignCounter: 'CENTER', pr: 2, primary: 'FIXED', counter: 'FIXED', name: 'Switch M3 (ON)' });
switchM3.resize(38, 22);
switchM3.cornerRadius = 11;
switchM3.fills = solid('#2563EB');

const switchKnob = figma.createRectangle();
switchKnob.name = 'Knob';
switchKnob.resize(16, 16);
switchKnob.cornerRadius = 8;
switchKnob.fills = solid('#FFFFFF');
switchM3.appendChild(switchKnob);
toggleRow.appendChild(switchM3);

// Reminder Offset Picker
const f6 = autoFrame({ layout: 'VERTICAL', spacing: 3, primary: 'AUTO', counter: 'AUTO', name: 'Field: Offset Pengingat' });
appendFill(card3, f6);
f6.appendChild(txt('Waktu Pengingat Sebelum Kuliah', { style: 'Medium', size: 11, color: '#0F172A' }));

const offsetRow = autoFrame({ layout: 'HORIZONTAL', spacing: 5, alignCounter: 'CENTER', primary: 'AUTO', counter: 'AUTO', name: 'Offset Chips Row' });
f6.appendChild(offsetRow);

const offsets = [
  { label: '15 menit', selected: false },
  { label: '30 menit', selected: false },
  { label: '45 mnt (Default)', selected: true },
  { label: '60 menit', selected: false },
];

for (const off of offsets) {
  const chip = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'CENTER', alignCounter: 'CENTER', pl: 7, pr: 7, pt: 4, pb: 4, primary: 'AUTO', counter: 'AUTO', name: 'Chip: ' + off.label });
  chip.cornerRadius = 6;
  if (off.selected) {
    chip.fills = solid('#2563EB');
    chip.appendChild(txt(off.label, { style: 'Semi Bold', size: 9, color: '#FFFFFF' }));
  } else {
    chip.fills = solid('#FFFFFF');
    chip.strokes = solid('#E2E8F0');
    chip.strokeWeight = 1;
    chip.appendChild(txt(off.label, { style: 'Medium', size: 9, color: '#475569' }));
  }
  offsetRow.appendChild(chip);
}

f6.appendChild(txt('Alarm aktif tepat pukul 07:45 WIB (45 mnt sebelum 08:30).', { style: 'Medium', size: 9, color: '#2563EB' }));

// Fixed Bottom Action Bar (Docked at y: 780, height: 72)
const bottomBar4 = autoFrame({ layout: 'VERTICAL', alignPrimary: 'SPACE_BETWEEN', pl: 16, pr: 16, pt: 8, pb: 4, primary: 'FIXED', counter: 'FIXED', name: 'Bottom Action Bar' });
bottomBar4.resize(393, 72);
bottomBar4.x = 0;
bottomBar4.y = 780;
bottomBar4.fills = solid('#FFFFFF');
bottomBar4.strokes = solid('#E2E8F0');
bottomBar4.strokeTopWeight = 1;
bottomBar4.strokeBottomWeight = 0;
bottomBar4.strokeLeftWeight = 0;
bottomBar4.strokeRightWeight = 0;

const saveBtn4 = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'CENTER', alignCounter: 'CENTER', primary: 'AUTO', counter: 'FIXED', name: 'Primary Button: Simpan Mata Kuliah' });
saveBtn4.fills = solid('#2563EB');
saveBtn4.cornerRadius = 10;
saveBtn4.resize(361, 40);
saveBtn4.appendChild(txt('Simpan Mata Kuliah', { style: 'Semi Bold', size: 13, color: '#FFFFFF' }));
appendFill(bottomBar4, saveBtn4);

bottomBar4.appendChild(createNavBar());
s4.appendChild(bottomBar4);

console.log('Screen 4 created successfully!');

// -------------------------------------------------------------
// SCREEN 5A: SCHEDULE CONFLICT WARNING DIALOG (Strict 393 x 852 px)
// -------------------------------------------------------------
console.log('Building Screen 5A (Conflict Modal)...');

const s5a = figma.createFrame();
s5a.name = 'Screen 5A: Schedule Conflict Warning Dialog';
s5a.resize(393, 852);
s5a.x = 2500;
s5a.y = 0;
s5a.fills = solid('#F8FAFC');
s5a.clipsContent = true;
figma.currentPage.appendChild(s5a);

// Background mock
const bgMockA = figma.createFrame();
bgMockA.name = 'Background App Content';
bgMockA.resize(393, 852);
bgMockA.fills = solid('#F1F5F9');
s5a.appendChild(bgMockA);

// Dark Scrim Overlay
const scrimA = figma.createFrame();
scrimA.name = 'Modal Scrim Overlay';
scrimA.resize(393, 852);
scrimA.fills = solid('#0F172A', 0.65);
s5a.appendChild(scrimA);

// Center Modal Card
const modalA = autoFrame({ layout: 'VERTICAL', alignCounter: 'CENTER', spacing: 11, pl: 18, pr: 18, pt: 20, pb: 18, primary: 'AUTO', counter: 'FIXED', name: 'Modal Dialog: Konflik Jadwal' });
modalA.resize(345, 470);
modalA.x = 24;
modalA.y = 175;
modalA.fills = solid('#FFFFFF');
modalA.cornerRadius = 24;

modalA.effects = [
  {
    type: 'DROP_SHADOW',
    color: { r: 0.05, g: 0.09, b: 0.16, a: 0.22 },
    offset: { x: 0, y: 16 },
    radius: 32,
    spread: 0,
    visible: true,
    blendMode: 'NORMAL'
  }
];

// Warning Icon Badge
const warnBadgeA = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'CENTER', alignCounter: 'CENTER', primary: 'FIXED', counter: 'FIXED', name: 'Warning Icon Circle' });
warnBadgeA.resize(46, 46);
warnBadgeA.cornerRadius = 23;
warnBadgeA.fills = solid('#FEF2F2');
warnBadgeA.strokes = solid('#FEE2E2');
warnBadgeA.strokeWeight = 1.5;
warnBadgeA.appendChild(svg(\`<svg width="22" height="22" viewBox="0 0 24 24" fill="none"><path d="M12 9V14" stroke="#DC2626" stroke-width="2" stroke-linecap="round"/><path d="M11.99 17.5H12.01" stroke="#DC2626" stroke-width="2.5" stroke-linecap="round"/><path d="M10.29 3.86L1.82 18C1.64 18.3 1.55 18.65 1.55 19C1.55 20.1 2.45 21 3.55 21H20.45C20.8 21 21.15 20.91 21.45 20.73C22.4 20.18 22.73 18.96 22.18 18L13.71 3.86C13.53 3.56 13.27 3.32 12.96 3.17C11.96 2.69 10.76 3.03 10.29 3.86Z" stroke="#DC2626" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>\`, 22, 22, 'warning_triangle'));
modalA.appendChild(warnBadgeA);

// Modal Title & Subtitle Wrapped
wrappedTxt('Jadwal Bentrok Terdeteksi', modalA, { style: 'Bold', size: 17, color: '#0F172A', align: 'CENTER' });
wrappedTxt('Mata kuliah ini bertabrakan dengan Struktur Data (09:00 - 10:40) di hari yang sama (Senin).', modalA, { style: 'Regular', size: 12, color: '#475569', align: 'CENTER' });

// Comparison Card
const compCard = autoFrame({ layout: 'VERTICAL', spacing: 7, pl: 12, pr: 12, pt: 9, pb: 9, primary: 'AUTO', counter: 'AUTO', name: 'Comparison Detail Card' });
compCard.fills = solid('#F8FAFC');
compCard.cornerRadius = 10;
compCard.strokes = solid('#E2E8F0');
compCard.strokeWeight = 1;
appendFill(modalA, compCard);

// Course A (Eksisting)
const rowA1 = autoFrame({ layout: 'VERTICAL', spacing: 2, primary: 'AUTO', counter: 'AUTO', name: 'Row Existing' });
appendFill(compCard, rowA1);

const badgeA1 = autoFrame({ layout: 'HORIZONTAL', pl: 6, pr: 6, pt: 2, pb: 2, name: 'Badge' });
badgeA1.fills = solid('#F1F5F9');
badgeA1.cornerRadius = 4;
badgeA1.appendChild(txt('Jadwal Eksisting', { style: 'Semi Bold', size: 9, color: '#475569' }));
rowA1.appendChild(badgeA1);

rowA1.appendChild(txt('Struktur Data', { style: 'Semi Bold', size: 12, color: '#0F172A' }));
rowA1.appendChild(txt('Senin, 09:00 - 10:40 • Lab Komputer 1', { style: 'Regular', size: 10, color: '#64748B' }));

// Conflict Window Pill
const conflictPill = autoFrame({ layout: 'HORIZONTAL', spacing: 5, alignCounter: 'CENTER', pl: 8, pr: 8, pt: 4, pb: 4, primary: 'AUTO', counter: 'AUTO', name: 'Conflict Overlap Banner' });
conflictPill.fills = solid('#FFFBEB');
conflictPill.cornerRadius = 6;
conflictPill.strokes = solid('#FDE68A');
conflictPill.strokeWeight = 1;
appendFill(compCard, conflictPill);
conflictPill.appendChild(svg(\`<svg width="8" height="8" viewBox="0 0 12 12" fill="none"><circle cx="6" cy="6" r="5" fill="#D97706"/></svg>\`, 8, 8, 'dot'));
conflictPill.appendChild(txt('Tumpang tindih: 70 menit (09:00 - 10:10)', { style: 'Semi Bold', size: 10, color: '#92400E' }));

// Course B (Baru)
const rowA2 = autoFrame({ layout: 'VERTICAL', spacing: 2, primary: 'AUTO', counter: 'AUTO', name: 'Row New' });
appendFill(compCard, rowA2);

const badgeA2 = autoFrame({ layout: 'HORIZONTAL', pl: 6, pr: 6, pt: 2, pb: 2, name: 'Badge' });
badgeA2.fills = solid('#EFF6FF');
badgeA2.cornerRadius = 4;
badgeA2.appendChild(txt('Mata Kuliah Baru', { style: 'Semi Bold', size: 9, color: '#1E40AF' }));
rowA2.appendChild(badgeA2);

rowA2.appendChild(txt('Pemrograman Berorientasi Objek', { style: 'Semi Bold', size: 12, color: '#2563EB' }));
rowA2.appendChild(txt('Senin, 08:30 - 10:10 • Lab Komputer 3', { style: 'Regular', size: 10, color: '#64748B' }));

// Footnote info
wrappedTxt('Tetap menyimpan akan mencatat kedua jadwal, namun alarm dan pengingat cuaca akan aktif bersamaan.', modalA, { style: 'Regular', size: 10, color: '#64748B', align: 'CENTER' });

// Buttons Action Row
const btnColA = autoFrame({ layout: 'VERTICAL', spacing: 6, primary: 'AUTO', counter: 'AUTO', name: 'Action Buttons' });
appendFill(modalA, btnColA);

// Primary Button: Tetap Simpan
const saveAnywayBtn = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'CENTER', alignCounter: 'CENTER', primary: 'AUTO', counter: 'FIXED', name: 'Button: Tetap Simpan' });
saveAnywayBtn.fills = solid('#DC2626');
saveAnywayBtn.cornerRadius = 10;
saveAnywayBtn.resize(309, 40);
saveAnywayBtn.appendChild(txt('Tetap Simpan', { style: 'Semi Bold', size: 13, color: '#FFFFFF' }));
appendFill(btnColA, saveAnywayBtn);

// Secondary Button: Batal
const cancelBtn = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'CENTER', alignCounter: 'CENTER', primary: 'AUTO', counter: 'FIXED', name: 'Button: Batal' });
cancelBtn.fills = solid('#FFFFFF');
cancelBtn.cornerRadius = 10;
cancelBtn.strokes = solid('#CBD5E1');
cancelBtn.strokeWeight = 1.25;
cancelBtn.resize(309, 40);
cancelBtn.appendChild(txt('Batal & Sesuaikan Waktu', { style: 'Semi Bold', size: 13, color: '#475569' }));
appendFill(btnColA, cancelBtn);

s5a.appendChild(modalA);

// Status and navigation bars for realistic context
const s5aStatus = createStatusBar('#FFFFFF');
s5aStatus.x = 0;
s5aStatus.y = 0;
s5a.appendChild(s5aStatus);

const navWrapA = createNavBar('#FFFFFF');
navWrapA.x = 0;
navWrapA.y = 828;
s5a.appendChild(navWrapA);

console.log('Screen 5A created successfully!');

// -------------------------------------------------------------
// SCREEN 5B: WEATHER ALERT DETAIL BOTTOM SHEET (Strict 393 x 852 px)
// -------------------------------------------------------------
console.log('Building Screen 5B (Weather Sheet)...');

const s5b = figma.createFrame();
s5b.name = 'Screen 5B: Weather Alert Detail Bottom Sheet';
s5b.resize(393, 852);
s5b.x = 2950;
s5b.y = 0;
s5b.fills = solid('#F8FAFC');
s5b.clipsContent = true;
figma.currentPage.appendChild(s5b);

// Background mock
const bgMockB = figma.createFrame();
bgMockB.name = 'Background App Content';
bgMockB.resize(393, 852);
bgMockB.fills = solid('#F1F5F9');
s5b.appendChild(bgMockB);

// Dark Scrim Overlay
const scrimB = figma.createFrame();
scrimB.name = 'Sheet Scrim Overlay';
scrimB.resize(393, 852);
scrimB.fills = solid('#0F172A', 0.60);
s5b.appendChild(scrimB);

// Bottom Sheet Container (Flush anchored at bottom of phone)
const sheetHeight = 580;
const sheet = autoFrame({ layout: 'VERTICAL', spacing: 7, pl: 14, pr: 14, pt: 8, pb: 6, primary: 'FIXED', counter: 'FIXED', name: 'Weather Detail Bottom Sheet' });
sheet.resize(393, sheetHeight);
sheet.x = 0;
sheet.y = 852 - sheetHeight; // exactly 272
sheet.fills = solid('#FFFFFF');
sheet.topLeftRadius = 24;
sheet.topRightRadius = 24;
sheet.bottomLeftRadius = 0;
sheet.bottomRightRadius = 0;

sheet.effects = [
  {
    type: 'DROP_SHADOW',
    color: { r: 0.05, g: 0.09, b: 0.16, a: 0.22 },
    offset: { x: 0, y: -8 },
    radius: 24,
    spread: 0,
    visible: true,
    blendMode: 'NORMAL'
  }
];

// Drag handle pill
const dragHandle = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'CENTER', primary: 'AUTO', counter: 'AUTO', name: 'Drag Handle Container' });
appendFill(sheet, dragHandle);
const handlePill = figma.createRectangle();
handlePill.name = 'Pill';
handlePill.resize(36, 4);
handlePill.cornerRadius = 2;
handlePill.fills = solid('#CBD5E1');
dragHandle.appendChild(handlePill);

// Sheet Header
const sheetHeader = autoFrame({ layout: 'VERTICAL', spacing: 2, primary: 'AUTO', counter: 'AUTO', name: 'Sheet Header' });
appendFill(sheet, sheetHeader);

const badgeHeaderRow = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'SPACE_BETWEEN', alignCounter: 'CENTER', primary: 'AUTO', counter: 'AUTO', name: 'Badge Header Row' });
appendFill(sheetHeader, badgeHeaderRow);

// Level 2 Warning Badge
const lvl2Badge = autoFrame({ layout: 'HORIZONTAL', spacing: 5, alignCounter: 'CENTER', pl: 8, pr: 8, pt: 3, pb: 3, name: 'Badge: Level 2 Peringatan' });
lvl2Badge.fills = solid('#FEF2F2');
lvl2Badge.strokes = solid('#FECACA');
lvl2Badge.strokeWeight = 1;
lvl2Badge.cornerRadius = 6;
badgeHeaderRow.appendChild(lvl2Badge);
lvl2Badge.appendChild(svg(\`<svg width="10" height="10" viewBox="0 0 12 12" fill="none"><circle cx="6" cy="6" r="5" fill="#DC2626"/></svg>\`, 10, 10, 'red_dot'));
lvl2Badge.appendChild(txt('[Peringatan Cuaca Ekstrem]', { style: 'Bold', size: 10, color: '#991B1B' }));

// Close button
const closeBtn = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'CENTER', alignCounter: 'CENTER', primary: 'FIXED', counter: 'FIXED', name: 'Close Button' });
closeBtn.fills = solid('#F1F5F9');
closeBtn.cornerRadius = 12;
closeBtn.resize(24, 24);
closeBtn.appendChild(svg(\`<svg width="12" height="12" viewBox="0 0 14 14" fill="none"><path d="M10.5 3.5L3.5 10.5M3.5 3.5L10.5 10.5" stroke="#475569" stroke-width="1.75" stroke-linecap="round"/></svg>\`, 12, 12, 'close'));
badgeHeaderRow.appendChild(closeBtn);

wrappedTxt('Pemrograman Web', sheetHeader, { style: 'Bold', size: 16, color: '#0F172A' });
wrappedTxt('Senin, 13:00 - 15:30 • Ruang Lab Komputer 3', sheetHeader, { style: 'Medium', size: 11, color: '#475569' });

const bufferInfo = autoFrame({ layout: 'HORIZONTAL', spacing: 5, alignCounter: 'CENTER', pl: 8, pr: 8, pt: 2, pb: 2, primary: 'AUTO', counter: 'AUTO', name: 'Buffer Info' });
bufferInfo.fills = solid('#EFF6FF');
bufferInfo.cornerRadius = 6;
appendFill(sheetHeader, bufferInfo);
bufferInfo.appendChild(svg(\`<svg width="12" height="12" viewBox="0 0 24 24" fill="none"><path d="M12 22C17.52 22 22 17.52 22 12C22 6.48 17.52 2 12 2C6.48 2 2 6.48 2 12C2 17.52 6.48 22 12 22Z" stroke="#2563EB" stroke-width="1.5"/><path d="M12 6V12L15 15" stroke="#2563EB" stroke-width="1.5" stroke-linecap="round"/></svg>\`, 12, 12, 'buffer_clock'));
bufferInfo.appendChild(txt('Kampus UI Depok • Evaluasi Rute: Mulai 12:30 (Buffer 30 mnt)', { style: 'Semi Bold', size: 10, color: '#1E40AF' }));

// Weather Alert Summary Card (Rose / Crimson Level 2)
const alertBanner = autoFrame({ layout: 'VERTICAL', spacing: 4, pl: 10, pr: 10, pt: 6, pb: 6, primary: 'AUTO', counter: 'AUTO', name: 'Alert Banner (Level 2)' });
alertBanner.fills = solid('#FEF2F2');
alertBanner.cornerRadius = 10;
alertBanner.strokes = solid('#FCA5A5');
alertBanner.strokeWeight = 1;
appendFill(sheet, alertBanner);

const alertTitleRow = autoFrame({ layout: 'HORIZONTAL', spacing: 6, alignCounter: 'CENTER', primary: 'AUTO', counter: 'AUTO', name: 'Alert Title Row' });
appendFill(alertBanner, alertTitleRow);
alertTitleRow.appendChild(svg(\`<svg width="15" height="15" viewBox="0 0 24 24" fill="none"><path d="M19 16.9C19.96 16.4 20.67 15.52 20.91 14.45C21.15 13.38 20.89 12.26 20.21 11.4C19.53 10.54 18.5 10.05 17.41 10.05H16.48C16.14 7.74 14.88 5.67 12.98 4.39C11.08 3.11 8.71 2.74 6.51 3.39C4.31 4.04 2.47 5.64 1.54 7.72C0.61 9.8 0.67 12.18 1.7 14.21C2.73 16.24 4.63 17.72 6.88 18.22" stroke="#DC2626" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/><path d="M13 14L10 18H14L11 22" stroke="#DC2626" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>\`, 15, 15, 'storm'));
alertTitleRow.appendChild(txt('Potensi Hujan Lebat Disertai Petir (85%)', { style: 'Bold', size: 12, color: '#991B1B' }));

wrappedTxt('WMO Code 95: Prakiraan hujan lebat & petir pada rentang perjalanan (12:30) hingga awal kuliah (13:30). Suhu 28°C, hembusan angin 34 km/jam.', alertBanner, { style: 'Regular', size: 10, color: '#475569' });

const adviceBox = autoFrame({ layout: 'HORIZONTAL', pl: 8, pr: 8, pt: 4, pb: 4, primary: 'AUTO', counter: 'AUTO', name: 'Advice Box' });
adviceBox.fills = solid('#FFFFFF');
adviceBox.cornerRadius = 6;
adviceBox.strokes = solid('#FECACA');
adviceBox.strokeWeight = 1;
appendFill(alertBanner, adviceBox);
wrappedTxt('Saran: Berangkat 20 menit lebih awal, bawa jas hujan tebal & alas kaki anti air.', adviceBox, { style: 'Semi Bold', size: 10, color: '#7F1D1D' });

// Hourly Weather Breakdown (Grid)
const hourlySec = autoFrame({ layout: 'VERTICAL', spacing: 3, primary: 'AUTO', counter: 'AUTO', name: 'Section: Hourly Breakdown' });
appendFill(sheet, hourlySec);
hourlySec.appendChild(txt('RINCIAN PER JAM (OPEN-METEO)', { style: 'Semi Bold', size: 10, color: '#64748B' }));

const hourlyGrid = autoFrame({ layout: 'HORIZONTAL', spacing: 5, primary: 'AUTO', counter: 'AUTO', name: 'Hourly Grid Columns' });
appendFill(hourlySec, hourlyGrid);

const hourlyData = [
  { time: '12:00', label: 'Perjalanan', temp: '30°C', rain: '45%', warn: false, badgeText: 'Gerimis', badgeBg: '#FFFBEB', badgeColor: '#92400E' },
  { time: '13:00', label: 'Masuk', temp: '28°C', rain: '85%', warn: true, badgeText: 'Petir', badgeBg: '#FEF2F2', badgeColor: '#991B1B' },
  { time: '14:00', label: 'Kuliah', temp: '27°C', rain: '75%', warn: true, badgeText: 'Hujan', badgeBg: '#FEF2F2', badgeColor: '#991B1B' },
  { time: '15:00', label: 'Selesai', temp: '28°C', rain: '40%', warn: false, badgeText: 'Berawan', badgeBg: '#FFFBEB', badgeColor: '#92400E' },
];

for (const h of hourlyData) {
  const col = autoFrame({ layout: 'VERTICAL', spacing: 2, alignCounter: 'CENTER', pl: 4, pr: 4, pt: 5, pb: 5, primary: 'AUTO', counter: 'AUTO', name: 'Slot: ' + h.time });
  col.cornerRadius = 8;
  appendFill(hourlyGrid, col);

  if (h.warn) {
    col.fills = solid('#FEF2F2');
    col.strokes = solid('#FCA5A5');
    col.strokeWeight = 1.5;
  } else {
    col.fills = solid('#F8FAFC');
    col.strokes = solid('#E2E8F0');
    col.strokeWeight = 1;
  }

  col.appendChild(txt(h.time, { style: 'Semi Bold', size: 10, color: '#0F172A' }));
  col.appendChild(txt(h.label, { style: 'Regular', size: 8, color: '#64748B' }));

  const hBadge = autoFrame({ layout: 'HORIZONTAL', pl: 3, pr: 3, pt: 1, pb: 1, name: 'Badge' });
  hBadge.fills = solid(h.badgeBg);
  hBadge.cornerRadius = 3;
  hBadge.appendChild(txt(h.badgeText, { style: 'Semi Bold', size: 8, color: h.badgeColor }));
  col.appendChild(hBadge);

  col.appendChild(txt(h.temp, { style: 'Bold', size: 11, color: '#0F172A' }));
  col.appendChild(txt(h.rain, { style: 'Medium', size: 9, color: h.warn ? '#DC2626' : '#2563EB' }));
}

// Precipitation Probability Bar Chart
const chartSec = autoFrame({ layout: 'VERTICAL', spacing: 3, pl: 10, pr: 10, pt: 6, pb: 6, primary: 'AUTO', counter: 'AUTO', name: 'Section: Precipitation Chart' });
chartSec.fills = solid('#F8FAFC');
chartSec.cornerRadius = 10;
chartSec.strokes = solid('#E2E8F0');
chartSec.strokeWeight = 1;
appendFill(sheet, chartSec);

const chartHeader = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'SPACE_BETWEEN', alignCounter: 'CENTER', primary: 'AUTO', counter: 'AUTO', name: 'Header' });
appendFill(chartSec, chartHeader);
chartHeader.appendChild(txt('Peluang Presipitasi Hujan (%)', { style: 'Semi Bold', size: 10, color: '#0F172A' }));
chartHeader.appendChild(txt('Waspada: >=70%', { style: 'Medium', size: 9, color: '#DC2626' }));

// Bars container
const barsBox = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'SPACE_AROUND', alignCounter: 'MAX', pl: 10, pr: 10, pb: 3, primary: 'AUTO', counter: 'FIXED', name: 'Bars Visual Container' });
barsBox.resize(345, 48);
barsBox.fills = solid('#FFFFFF');
barsBox.cornerRadius = 6;
barsBox.strokes = solid('#E2E8F0');
barsBox.strokeWeight = 1;
appendFill(chartSec, barsBox);

const barValues = [
  { time: '12:00', pct: 45, color: '#F59E0B' },
  { time: '13:00', pct: 85, color: '#DC2626' },
  { time: '14:00', pct: 75, color: '#DC2626' },
  { time: '15:00', pct: 40, color: '#F59E0B' },
];

for (const b of barValues) {
  const barCol = autoFrame({ layout: 'VERTICAL', spacing: 1, alignCounter: 'CENTER', name: 'BarCol' });
  barCol.appendChild(txt(b.pct + '%', { style: 'Semi Bold', size: 8, color: b.color }));

  const rect = figma.createRectangle();
  rect.name = 'Bar ' + b.time;
  rect.resize(24, Math.round(b.pct * 0.26));
  rect.cornerRadius = 3;
  rect.fills = solid(b.color);
  barCol.appendChild(rect);

  barCol.appendChild(txt(b.time, { style: 'Regular', size: 8, color: '#64748B' }));
  barsBox.appendChild(barCol);
}

// Sheet Action Button
const closeSheetBtn = autoFrame({ layout: 'HORIZONTAL', alignPrimary: 'CENTER', alignCounter: 'CENTER', primary: 'AUTO', counter: 'FIXED', name: 'Button: Tutup Rincian Cuaca' });
closeSheetBtn.fills = solid('#0F172A');
closeSheetBtn.cornerRadius = 10;
closeSheetBtn.resize(365, 38);
closeSheetBtn.appendChild(txt('Mengerti & Tutup', { style: 'Semi Bold', size: 13, color: '#FFFFFF' }));
appendFill(sheet, closeSheetBtn);

sheet.appendChild(createNavBar('#0F172A'));
s5b.appendChild(sheet);

// Status bar for screen 5b
const s5bStatus = createStatusBar('#FFFFFF');
s5bStatus.x = 0;
s5bStatus.y = 0;
s5b.appendChild(s5bStatus);

console.log('Screen 5B created successfully!');

// Scroll and zoom to view all created screens
figma.viewport.scrollAndZoomIntoView([s4, s5a, s5b]);

// Return IDs of created screens
return {
  screen4: { id: s4.id, name: s4.name, x: s4.x, y: s4.y, width: s4.width, height: s4.height },
  screen5a: { id: s5a.id, name: s5a.name, x: s5a.x, y: s5a.y, width: s5a.width, height: s5a.height },
  screen5b: { id: s5b.id, name: s5b.name, x: s5b.x, y: s5b.y, width: s5b.width, height: s5b.height }
};
`;

async function main() {
  console.log('Sending final refined script to Figma...');
  const result = await runFigma(figmaScript, 90000);
  console.log('Result:', JSON.stringify(result, null, 2));
}

main().catch(err => {
  console.error(err);
  process.exit(1);
});
