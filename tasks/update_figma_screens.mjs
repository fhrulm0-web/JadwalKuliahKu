import fs from 'node:fs';
import { runFigma } from './run_figma.mjs';

const figmaScript = `
// 1. Load Fonts
await figma.loadFontAsync({ family: 'Inter', style: 'Regular' });
await figma.loadFontAsync({ family: 'Inter', style: 'Medium' });
await figma.loadFontAsync({ family: 'Inter', style: 'Semi Bold' });
await figma.loadFontAsync({ family: 'Inter', style: 'Bold' });

// 2. Colors & Helper Functions
function solid(hex, opacity = 1) {
  const clean = hex.replace('#', '');
  return [{
    type: 'SOLID',
    color: {
      r: parseInt(clean.substring(0, 2), 16) / 255,
      g: parseInt(clean.substring(2, 4), 16) / 255,
      b: parseInt(clean.substring(4, 6), 16) / 255
    },
    opacity
  }];
}

function autoFrame(opts = {}) {
  const f = figma.createFrame();
  f.name = opts.name || 'Frame';
  f.layoutMode = opts.layout || 'VERTICAL';
  f.itemSpacing = opts.spacing !== undefined ? opts.spacing : 0;
  f.paddingLeft = opts.pl !== undefined ? opts.pl : (opts.p || 0);
  f.paddingRight = opts.pr !== undefined ? opts.pr : (opts.p || 0);
  f.paddingTop = opts.pt !== undefined ? opts.pt : (opts.p || 0);
  f.paddingBottom = opts.pb !== undefined ? opts.pb : (opts.p || 0);
  f.primaryAxisAlignItems = opts.alignPrimary || 'MIN';
  f.counterAxisAlignItems = opts.alignCounter || 'MIN';
  f.fills = opts.fill ? solid(opts.fill, opts.fillOpacity || 1) : [];
  if (opts.radius) f.cornerRadius = opts.radius;
  if (opts.stroke) {
    f.strokes = solid(opts.stroke);
    f.strokeWeight = opts.strokeWidth || 1;
  }
  f.primaryAxisSizingMode = opts.primary === 'FIXED' ? 'FIXED' : 'AUTO';
  f.counterAxisSizingMode = opts.counter === 'FIXED' ? 'FIXED' : 'AUTO';
  return f;
}

function txt(text, opts = {}) {
  const t = figma.createText();
  t.fontName = { family: 'Inter', style: opts.style || 'Regular' };
  t.characters = text;
  t.fontSize = opts.size || 14;
  t.fills = solid(opts.color || '#0F172A');
  if (opts.align) t.textAlignHorizontal = opts.align;
  if (opts.lineHeight) t.lineHeight = { value: opts.lineHeight, unit: 'PIXELS' };
  return t;
}

function appendFill(parent, child) {
  parent.appendChild(child);
  if (parent.layoutMode && parent.layoutMode !== 'NONE') {
    child.layoutSizingHorizontal = 'FILL';
  }
  return child;
}

function wrappedTxt(text, parent, opts = {}) {
  const t = figma.createText();
  t.fontName = { family: 'Inter', style: opts.style || 'Regular' };
  t.characters = text;
  t.fontSize = opts.size || 14;
  t.fills = solid(opts.color || '#0F172A');
  if (opts.align) t.textAlignHorizontal = opts.align;
  if (opts.lineHeight) t.lineHeight = { value: opts.lineHeight, unit: 'PIXELS' };
  parent.appendChild(t);
  if (parent.layoutMode && parent.layoutMode !== 'NONE') {
    t.layoutSizingHorizontal = 'FILL';
    t.textAutoResize = 'HEIGHT';
  }
  return t;
}

function createStatusBar() {
  const bar = autoFrame({
    name: 'Status Bar',
    layout: 'HORIZONTAL',
    primary: 'FIXED',
    counter: 'FIXED',
    alignCounter: 'CENTER',
    pl: 24,
    pr: 24
  });
  bar.resize(393, 44);
  const time = txt('09:41', { style: 'Semi Bold', size: 14, color: '#0F172A' });
  bar.appendChild(time);

  const spacer = autoFrame({ name: 'Spacer', layout: 'HORIZONTAL' });
  bar.appendChild(spacer);
  spacer.layoutGrow = 1;

  const icons = txt('5G  100%', { style: 'Medium', size: 12, color: '#475569' });
  bar.appendChild(icons);
  return bar;
}

// 3. Remove old versions of Screen 0, Screen 6, and Navigation Architecture
figma.currentPage.children
  .filter(c => c.name.includes('Screen 0') || c.name.includes('Screen 6') || c.name.includes('User Flow') || c.name.includes('Navigation Architecture'))
  .forEach(c => {
    console.log('Removing old node:', c.name);
    c.remove();
  });

// ==========================================
// 4. CREATE SCREEN 0: Welcome & Splash Screen
// ==========================================
const s0 = figma.createFrame();
s0.name = 'Screen 0: Welcome & Splash Screen';
s0.x = 500;
s0.y = 900;
s0.resize(393, 852);
s0.fills = solid('#F8FAFC');
s0.clipsContent = true;
figma.currentPage.appendChild(s0);

const s0Layout = autoFrame({
  name: 'Screen 0 Content',
  layout: 'VERTICAL',
  primary: 'FIXED',
  counter: 'FIXED',
  spacing: 0
});
s0Layout.resize(393, 852);
s0.appendChild(s0Layout);

s0Layout.appendChild(createStatusBar());

// Scrollable Body
const s0Body = autoFrame({
  name: 'Body Container',
  layout: 'VERTICAL',
  spacing: 16,
  pt: 20,
  pb: 24,
  pl: 24,
  pr: 24,
  alignCounter: 'CENTER'
});
s0Body.layoutGrow = 1;
appendFill(s0Layout, s0Body);

// App Logo Shield
const logoCircle = autoFrame({
  name: 'App Logo',
  layout: 'VERTICAL',
  alignPrimary: 'CENTER',
  alignCounter: 'CENTER',
  primary: 'FIXED',
  counter: 'FIXED',
  fill: '#4F46E5',
  radius: 28
});
logoCircle.resize(84, 84);
const logoLetter = txt('JK', { style: 'Bold', size: 36, color: '#FFFFFF' });
logoCircle.appendChild(logoLetter);
s0Body.appendChild(logoCircle);

// Title & Tagline
const s0Header = autoFrame({
  name: 'Header Texts',
  layout: 'VERTICAL',
  spacing: 6,
  alignCounter: 'CENTER'
});
appendFill(s0Body, s0Header);

const appName = txt('JadwalKuliahKu', { style: 'Bold', size: 24, color: '#0F172A', align: 'CENTER' });
appendFill(s0Header, appName);

wrappedTxt(
  'Sinkronisasi Cerdas Jadwal Kuliah & Prakiraan Cuaca Kampus',
  s0Header,
  { style: 'Regular', size: 13, color: '#475569', align: 'CENTER', lineHeight: 18 }
);

// 3 Feature Cards
function featureCard(title, desc, badgeColor, badgeBg) {
  const card = autoFrame({
    name: 'Feature Card: ' + title,
    layout: 'HORIZONTAL',
    spacing: 14,
    p: 14,
    fill: '#FFFFFF',
    radius: 14,
    stroke: '#E2E8F0'
  });

  const badge = autoFrame({
    name: 'Badge',
    layout: 'VERTICAL',
    alignPrimary: 'CENTER',
    alignCounter: 'CENTER',
    primary: 'FIXED',
    counter: 'FIXED',
    fill: badgeBg,
    radius: 10
  });
  badge.resize(38, 38);
  const badgeDot = autoFrame({
    name: 'Dot',
    layout: 'VERTICAL',
    primary: 'FIXED',
    counter: 'FIXED',
    fill: badgeColor,
    radius: 6
  });
  badgeDot.resize(12, 12);
  badge.appendChild(badgeDot);
  card.appendChild(badge);

  const col = autoFrame({ name: 'Texts', layout: 'VERTICAL', spacing: 3 });
  col.layoutGrow = 1;
  card.appendChild(col);

  col.appendChild(txt(title, { style: 'Semi Bold', size: 14, color: '#0F172A' }));
  wrappedTxt(desc, col, { style: 'Regular', size: 12, color: '#64748B', lineHeight: 16 });

  return card;
}

appendFill(s0Body, featureCard(
  'Jadwal Kuliah Terstruktur',
  'Kelola mata kuliah mingguan dengan pendeteksi bentrok jadwal otomatis.',
  '#0284C7',
  '#F0F9FF'
));

appendFill(s0Body, featureCard(
  'Prakiraan Cuaca Kampus',
  'Terintegrasi data Open-Meteo untuk memantau hujan sebelum berangkat.',
  '#3B82F6',
  '#EFF6FF'
));

appendFill(s0Body, featureCard(
  'Pengingat Presisi & Aman',
  'Alarm andal dengan kalkulasi travel buffer dan peringatan cuaca buruk.',
  '#4F46E5',
  '#EEF2FF'
));

// Bottom Action Bar
const s0Bottom = autoFrame({
  name: 'Bottom Action Bar',
  layout: 'VERTICAL',
  p: 20,
  fill: '#FFFFFF',
  stroke: '#E2E8F0'
});
appendFill(s0Layout, s0Bottom);

const btnStart = autoFrame({
  name: 'Button: Mulai Atur Kampus',
  layout: 'HORIZONTAL',
  alignPrimary: 'CENTER',
  alignCounter: 'CENTER',
  primary: 'FIXED',
  counter: 'FIXED',
  fill: '#4F46E5',
  radius: 12
});
btnStart.resize(353, 50);
btnStart.appendChild(txt('Mulai Atur Kampus', { style: 'Semi Bold', size: 15, color: '#FFFFFF' }));
s0Bottom.appendChild(btnStart);


// ==========================================
// 5. CREATE SCREEN 6: Pengaturan (Settings Screen)
// ==========================================
const s6 = figma.createFrame();
s6.name = 'Screen 6: Pengaturan (Settings Screen)';
s6.x = 3450;
s6.y = 0;
s6.resize(393, 852);
s6.fills = solid('#F8FAFC');
s6.clipsContent = true;
figma.currentPage.appendChild(s6);

const s6Layout = autoFrame({
  name: 'Screen 6 Content',
  layout: 'VERTICAL',
  primary: 'FIXED',
  counter: 'FIXED',
  spacing: 0
});
s6Layout.resize(393, 852);
s6.appendChild(s6Layout);

s6Layout.appendChild(createStatusBar());

// Header Bar
const s6Header = autoFrame({
  name: 'Settings Header',
  layout: 'VERTICAL',
  spacing: 4,
  pt: 12,
  pb: 12,
  pl: 20,
  pr: 20
});
appendFill(s6Layout, s6Header);
s6Header.appendChild(txt('Pengaturan', { style: 'Bold', size: 22, color: '#0F172A' }));
s6Header.appendChild(txt('Konfigurasi kampus, estimasi perjalanan, dan diagnosa.', { style: 'Regular', size: 12, color: '#64748B' }));

// Settings Scroll Body
const s6Body = autoFrame({
  name: 'Settings Body',
  layout: 'VERTICAL',
  spacing: 12,
  pt: 4,
  pb: 16,
  pl: 16,
  pr: 16
});
s6Body.layoutGrow = 1;
appendFill(s6Layout, s6Body);

// Card 1: Lokasi Kampus
const cardCampus = autoFrame({
  name: 'Card: Lokasi Kampus',
  layout: 'VERTICAL',
  spacing: 10,
  p: 14,
  fill: '#FFFFFF',
  radius: 14,
  stroke: '#E2E8F0'
});
appendFill(s6Body, cardCampus);

const campusTopRow = autoFrame({ layout: 'HORIZONTAL', alignCounter: 'CENTER', spacing: 8 });
appendFill(cardCampus, campusTopRow);
campusTopRow.appendChild(txt('LOKASI KAMPUS UTAMA', { style: 'Bold', size: 11, color: '#0284C7' }));

cardCampus.appendChild(txt('Universitas Gadjah Mada', { style: 'Bold', size: 15, color: '#0F172A' }));
cardCampus.appendChild(txt('Koordinat: -7.77, 110.38', { style: 'Regular', size: 12, color: '#64748B' }));

const btnChangeCampus = autoFrame({
  layout: 'HORIZONTAL',
  alignPrimary: 'CENTER',
  alignCounter: 'CENTER',
  primary: 'FIXED',
  counter: 'FIXED',
  fill: '#F1F5F9',
  radius: 8,
  stroke: '#CBD5E1'
});
btnChangeCampus.resize(329, 36);
btnChangeCampus.appendChild(txt('Ubah Lokasi Kampus', { style: 'Semi Bold', size: 13, color: '#334155' }));
cardCampus.appendChild(btnChangeCampus);

// Card 2: Travel Buffer
const cardBuffer = autoFrame({
  name: 'Card: Travel Buffer',
  layout: 'VERTICAL',
  spacing: 10,
  p: 14,
  fill: '#FFFFFF',
  radius: 14,
  stroke: '#E2E8F0'
});
appendFill(s6Body, cardBuffer);
cardBuffer.appendChild(txt('ESTIMASI PERJALANAN (TRAVEL BUFFER)', { style: 'Bold', size: 11, color: '#4F46E5' }));
wrappedTxt('Notifikasi alarm & evaluasi cuaca dimajukan sebelum kuliah dimulai:', cardBuffer, { style: 'Regular', size: 12, color: '#64748B' });

const bufferChips = autoFrame({ layout: 'HORIZONTAL', spacing: 8 });
appendFill(cardBuffer, bufferChips);
['15 mnt', '30 mnt', '45 mnt', '60 mnt'].forEach((label, idx) => {
  const isSelected = idx === 1;
  const chip = autoFrame({
    layout: 'HORIZONTAL',
    alignPrimary: 'CENTER',
    alignCounter: 'CENTER',
    primary: 'FIXED',
    counter: 'FIXED',
    fill: isSelected ? '#4F46E5' : '#F8FAFC',
    stroke: isSelected ? '#4F46E5' : '#E2E8F0',
    radius: 8
  });
  chip.resize(76, 34);
  chip.appendChild(txt(label, { style: isSelected ? 'Bold' : 'Medium', size: 12, color: isSelected ? '#FFFFFF' : '#475569' }));
  bufferChips.appendChild(chip);
});

// Card 3: Weather Sync
const cardSync = autoFrame({
  name: 'Card: Weather Sync',
  layout: 'VERTICAL',
  spacing: 10,
  p: 14,
  fill: '#FFFFFF',
  radius: 14,
  stroke: '#E2E8F0'
});
appendFill(s6Body, cardSync);
cardSync.appendChild(txt('SINKRONISASI PRAKIRAAN CUACA', { style: 'Bold', size: 11, color: '#16A34A' }));

const syncStatusRow = autoFrame({ layout: 'HORIZONTAL', alignCounter: 'CENTER', spacing: 6 });
syncStatusRow.appendChild(txt('Status Cuaca: Terkini (Hari Ini, 09:30)', { style: 'Regular', size: 12, color: '#334155' }));
cardSync.appendChild(syncStatusRow);

const btnSync = autoFrame({
  layout: 'HORIZONTAL',
  alignPrimary: 'CENTER',
  alignCounter: 'CENTER',
  primary: 'FIXED',
  counter: 'FIXED',
  fill: '#F0FDF4',
  radius: 8,
  stroke: '#BBF7D0'
});
btnSync.resize(329, 36);
btnSync.appendChild(txt('Sinkronkan Cuaca Sekarang', { style: 'Semi Bold', size: 13, color: '#16A34A' }));
cardSync.appendChild(btnSync);

// Card 4: System Diagnostics
const cardDiag = autoFrame({
  name: 'Card: Diagnostics',
  layout: 'VERTICAL',
  spacing: 10,
  p: 14,
  fill: '#FFFFFF',
  radius: 14,
  stroke: '#E2E8F0'
});
appendFill(s6Body, cardDiag);
cardDiag.appendChild(txt('NOTIFIKASI & DIAGNOSTIK SISTEM', { style: 'Bold', size: 11, color: '#D97706' }));
cardDiag.appendChild(txt('Izin Notifikasi: Diizinkan  |  Exact Alarm: Aktif', { style: 'Medium', size: 12, color: '#475569' }));

const btnTestNotif = autoFrame({
  layout: 'HORIZONTAL',
  alignPrimary: 'CENTER',
  alignCounter: 'CENTER',
  primary: 'FIXED',
  counter: 'FIXED',
  fill: '#FFFBEB',
  radius: 8,
  stroke: '#FDE68A'
});
btnTestNotif.resize(329, 36);
btnTestNotif.appendChild(txt('Kirim Notifikasi Uji Coba', { style: 'Semi Bold', size: 13, color: '#B45309' }));
cardDiag.appendChild(btnTestNotif);

// Card 5: About App
const cardAbout = autoFrame({
  name: 'Card: About',
  layout: 'VERTICAL',
  spacing: 4,
  p: 12,
  fill: '#F8FAFC',
  radius: 12,
  stroke: '#E2E8F0',
  alignCounter: 'CENTER'
});
appendFill(s6Body, cardAbout);
cardAbout.appendChild(txt('JadwalKuliahKu v1.0.0 (Release Build)', { style: 'Semi Bold', size: 12, color: '#475569', align: 'CENTER' }));
cardAbout.appendChild(txt('Sinkronisasi Jadwal Kuliah & Prakiraan Cuaca Terintegrasi', { style: 'Regular', size: 11, color: '#94A3B8', align: 'CENTER' }));

// Bottom Navigation Bar (3 items)
const s6BottomNav = autoFrame({
  name: 'Bottom Navigation Bar (3 Tabs)',
  layout: 'HORIZONTAL',
  primary: 'FIXED',
  counter: 'FIXED',
  fill: '#FFFFFF',
  stroke: '#E2E8F0'
});
s6BottomNav.resize(393, 64);

function navTab(label, isActive) {
  const tab = autoFrame({
    layout: 'VERTICAL',
    alignPrimary: 'CENTER',
    alignCounter: 'CENTER',
    spacing: 4
  });
  tab.layoutGrow = 1;
  const dot = autoFrame({
    layout: 'VERTICAL',
    primary: 'FIXED',
    counter: 'FIXED',
    fill: isActive ? '#4F46E5' : '#94A3B8',
    radius: 4
  });
  dot.resize(8, 8);
  tab.appendChild(dot);
  tab.appendChild(txt(label, { style: isActive ? 'Bold' : 'Medium', size: 11, color: isActive ? '#4F46E5' : '#64748B' }));
  return tab;
}

s6BottomNav.appendChild(navTab('Hari Ini', false));
s6BottomNav.appendChild(navTab('Mingguan', false));
s6BottomNav.appendChild(navTab('Pengaturan', true));
s6Layout.appendChild(s6BottomNav);


// ==========================================
// 6. CREATE USER FLOW & NAVIGATION ARCHITECTURE BOARD
// ==========================================
const flowBoard = autoFrame({
  name: 'User Flow & Screen Transition Architecture',
  layout: 'VERTICAL',
  spacing: 16,
  p: 24,
  fill: '#FFFFFF',
  radius: 20,
  stroke: '#CBD5E1'
});
flowBoard.x = 500;
flowBoard.y = -480;
flowBoard.resize(3343, 420);
figma.currentPage.appendChild(flowBoard);

// Flow Board Header
flowBoard.appendChild(txt('App Navigation Architecture & Screen Decision Points', { style: 'Bold', size: 22, color: '#0F172A' }));
flowBoard.appendChild(txt('Visualisasi alur perpindahan layar dari Onboarding, Jadwal Kuliah, Alert Cuaca, hingga Pengaturan Sistem.', { style: 'Regular', size: 13, color: '#64748B' }));

// Row of Step Cards
const flowStepsRow = autoFrame({
  name: 'Flow Steps Row',
  layout: 'HORIZONTAL',
  spacing: 20,
  alignCounter: 'CENTER'
});
appendFill(flowBoard, flowStepsRow);

function flowStepCard(stepNumber, title, fromScreen, toScreen, triggerAction, colorHex, bgHex) {
  const card = autoFrame({
    name: 'Step ' + stepNumber + ': ' + title,
    layout: 'VERTICAL',
    spacing: 8,
    p: 16,
    fill: '#F8FAFC',
    radius: 14,
    stroke: '#E2E8F0',
    primary: 'FIXED',
    counter: 'FIXED'
  });
  card.resize(520, 260);

  const topRow = autoFrame({ layout: 'HORIZONTAL', alignCounter: 'CENTER', spacing: 8 });
  appendFill(card, topRow);

  const badge = autoFrame({
    layout: 'VERTICAL',
    alignPrimary: 'CENTER',
    alignCounter: 'CENTER',
    p: 4,
    fill: bgHex,
    radius: 6,
    stroke: colorHex
  });
  badge.appendChild(txt('ALUR ' + stepNumber, { style: 'Bold', size: 11, color: colorHex }));
  topRow.appendChild(badge);

  topRow.appendChild(txt(title, { style: 'Bold', size: 14, color: '#0F172A' }));

  const routeRow = autoFrame({ layout: 'HORIZONTAL', alignCounter: 'CENTER', spacing: 8, p: 8, fill: '#FFFFFF', radius: 8, stroke: '#E2E8F0' });
  appendFill(card, routeRow);
  routeRow.appendChild(txt(fromScreen, { style: 'Semi Bold', size: 12, color: '#475569' }));
  routeRow.appendChild(txt('--->', { style: 'Bold', size: 12, color: colorHex }));
  routeRow.appendChild(txt(toScreen, { style: 'Bold', size: 12, color: '#0F172A' }));

  card.appendChild(txt('EVENT / TRIGGER:', { style: 'Bold', size: 10, color: '#94A3B8' }));
  wrappedTxt(triggerAction, card, { style: 'Medium', size: 12, color: '#334155', lineHeight: 17 });

  return card;
}

flowStepsRow.appendChild(flowStepCard(
  '1',
  'Onboarding Gateway',
  'Screen 0 (Welcome)',
  'Screen 1 (Setup Kampus)',
  'Pengguna baru membuka aplikasi untuk pertama kali -> Tekan tombol "Mulai Atur Kampus".',
  '#4F46E5',
  '#EEF2FF'
));

flowStepsRow.appendChild(flowStepCard(
  '2',
  'Aktivasi Dashboard',
  'Screen 1 (Setup Kampus)',
  'Screen 2 (Hari Ini)',
  'Pengguna memilih kampus (Open-Meteo Geocoding) & klik "Simpan Lokasi" -> Masuk Dashboard Utama.',
  '#0284C7',
  '#F0F9FF'
));

flowStepsRow.appendChild(flowStepCard(
  '3',
  'Detail Cuaca Kuliah (5B)',
  'Screen 2 (Hari Ini)',
  'Screen 5B (Weather Sheet)',
  'Pengguna mengetuk Hero Alert Banner atau Badge Cuaca pada CourseItemCard -> Modal Bottom Sheet muncul.',
  '#DC2626',
  '#FEF2F2'
));

flowStepsRow.appendChild(flowStepCard(
  '4',
  'Tambah / Edit Jadwal',
  'Screen 2 / Screen 3',
  'Screen 4 (Course Form)',
  'Pengguna menekan Floating Action Button (+) atau mengetuk salah satu item kuliah untuk mengedit.',
  '#059669',
  '#ECFDF5'
));

flowStepsRow.appendChild(flowStepCard(
  '5',
  'Deteksi Bentrok (5A)',
  'Screen 4 (Course Form)',
  'Screen 5A (Conflict Dialog)',
  'Pengguna menekan "Simpan Jadwal" saat terdeteksi jam kuliah bertabrakan -> Dialog konfirmasi bentrok muncul.',
  '#D97706',
  '#FFFBEB'
));

flowStepsRow.appendChild(flowStepCard(
  '6',
  'Menu Pengaturan',
  'Screen 2 / Screen 3',
  'Screen 6 (Pengaturan)',
  'Pengguna menekan tab "Pengaturan" pada Bottom Navigation Bar untuk mengelola travel buffer dan diagnosa.',
  '#7C3AED',
  '#F5F3FF'
));

return { success: true, s0: s0.id, s6: s6.id, flowBoard: flowBoard.id };
`;

fs.writeFileSync('tasks/_temp_update_screens.js', figmaScript);

runFigma(figmaScript)
  .then((r) => {
    console.log('FIGMA UPDATE SUCCESS:', JSON.stringify(r.result, null, 2));
    if (r.logs && r.logs.length) console.log('LOGS:', r.logs.join('\n'));
    if (fs.existsSync('tasks/_temp_update_screens.js')) fs.unlinkSync('tasks/_temp_update_screens.js');
  })
  .catch((err) => {
    console.error('FIGMA UPDATE ERROR:', err);
    process.exit(1);
  });
