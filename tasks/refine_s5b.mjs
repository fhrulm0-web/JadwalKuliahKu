import fs from 'node:fs';
import path from 'node:path';
import { runFigma } from './run_figma.mjs';

const figmaScript = `
// 1. Load Fonts
await figma.loadFontAsync({ family: 'Inter', style: 'Regular' });
await figma.loadFontAsync({ family: 'Inter', style: 'Medium' });
await figma.loadFontAsync({ family: 'Inter', style: 'Semi Bold' });
await figma.loadFontAsync({ family: 'Inter', style: 'Bold' });
await figma.loadFontAsync({ family: 'Roboto', style: 'Regular' });
await figma.loadFontAsync({ family: 'Roboto', style: 'Medium' });
await figma.loadFontAsync({ family: 'Roboto', style: 'Bold' });

// 2. Helper Functions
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

function autoFrame(opts) {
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
  f.fills = [];
  // Default to AUTO (hug content) unless explicitly set to FIXED
  f.primaryAxisSizingMode = opts.primary === 'FIXED' ? 'FIXED' : 'AUTO';
  f.counterAxisSizingMode = opts.counter === 'FIXED' ? 'FIXED' : 'AUTO';
  return f;
}

function appendFill(parent, child) {
  parent.appendChild(child);
  if (parent.layoutMode !== 'NONE') {
    child.layoutSizingHorizontal = 'FILL';
  }
  return child;
}

function txt(text, opts = {}) {
  const t = figma.createText();
  t.fontName = { family: opts.font || 'Inter', style: opts.style || 'Regular' };
  t.characters = text;
  t.fontSize = opts.size || 14;
  t.fills = solid(opts.color || '#0F172A');
  if (opts.lineHeight) {
    t.lineHeight = { value: opts.lineHeight, unit: 'PIXELS' };
  }
  return t;
}

function wrappedTxt(text, parent, opts = {}) {
  const t = figma.createText();
  t.fontName = { family: opts.font || 'Inter', style: opts.style || 'Regular' };
  t.characters = text;
  t.fontSize = opts.size || 14;
  t.fills = solid(opts.color || '#0F172A');
  if (opts.lineHeight) {
    t.lineHeight = { value: opts.lineHeight, unit: 'PIXELS' };
  }
  parent.appendChild(t);
  t.layoutSizingHorizontal = 'FILL';
  t.textAutoResize = 'HEIGHT';
  return t;
}

function svg(content, width, height, name = 'Icon') {
  const node = figma.createNodeFromSvg(content);
  node.name = name;
  node.resize(width, height);
  return node;
}

// 3. Remove existing Screen 5B if present
const existingS5b = figma.currentPage.children.find(c => 
  c.name.includes('Screen 5B') || (c.x === 2950 && c.y === 0) || c.id === '11:4248' || c.id === '8:4147'
);
if (existingS5b) {
  console.log('Removing old Screen 5B:', existingS5b.id, existingS5b.name);
  existingS5b.remove();
}

// 4. Create Screen 5B Root Frame
const s5b = figma.createFrame();
s5b.name = 'Screen 5B: Weather Alert Detail Bottom Sheet';
s5b.resize(393, 852);
s5b.x = 2950;
s5b.y = 0;
s5b.fills = solid('#F8FAFC');
s5b.clipsContent = true;
figma.currentPage.appendChild(s5b);

// Background Mock representing underlying app screen
const bgMock = figma.createFrame();
bgMock.name = 'Background App Content';
bgMock.resize(393, 852);
bgMock.fills = solid('#F1F5F9');
s5b.appendChild(bgMock);

// Header mock in background
const bgHeader = figma.createFrame();
bgHeader.name = 'Header Mock';
bgHeader.resize(393, 120);
bgHeader.fills = solid('#FFFFFF');
bgMock.appendChild(bgHeader);

// Course card mock in background
const bgCard = figma.createFrame();
bgCard.name = 'Card Mock';
bgCard.resize(353, 140);
bgCard.x = 20;
bgCard.y = 140;
bgCard.cornerRadius = 16;
bgCard.fills = solid('#FFFFFF');
bgMock.appendChild(bgCard);

// Dark Scrim Overlay (60% slate-900)
const scrim = figma.createFrame();
scrim.name = 'Sheet Scrim Overlay';
scrim.resize(393, 852);
scrim.fills = solid('#0F172A', 0.60);
s5b.appendChild(scrim);

// Status bar for screen 5b (top of phone)
const statusFrame = figma.createFrame();
statusFrame.name = 'Status Bar';
statusFrame.resize(393, 44);
statusFrame.x = 0;
statusFrame.y = 0;
statusFrame.fills = [];
const timeTxt = txt('09:41', { font: 'Roboto', style: 'Medium', size: 14, color: '#FFFFFF' });
timeTxt.x = 24;
timeTxt.y = 12;
statusFrame.appendChild(timeTxt);
s5b.appendChild(statusFrame);

// 5. Polished Bottom Sheet Container
// Let auto-layout calculate height, then anchor flush at bottom
const sheet = autoFrame({
  layout: 'VERTICAL',
  spacing: 12,
  pl: 20,
  pr: 20,
  pt: 12,
  pb: 8,
  primary: 'AUTO',
  counter: 'FIXED',
  name: 'Weather Detail Bottom Sheet'
});
sheet.resize(393, 100); // initial width 393
sheet.fills = solid('#FFFFFF');
sheet.topLeftRadius = 24;
sheet.topRightRadius = 24;
sheet.bottomLeftRadius = 0;
sheet.bottomRightRadius = 0;

sheet.effects = [
  {
    type: 'DROP_SHADOW',
    color: { r: 0.05, g: 0.09, b: 0.16, a: 0.25 },
    offset: { x: 0, y: -10 },
    radius: 32,
    spread: 0,
    visible: true,
    blendMode: 'NORMAL'
  }
];

// 5A. Drag Handle Pill
const dragHandle = autoFrame({
  layout: 'HORIZONTAL',
  alignPrimary: 'CENTER',
  alignCounter: 'CENTER',
  name: 'Drag Handle Container'
});
dragHandle.paddingTop = 0;
dragHandle.paddingBottom = 4;
appendFill(sheet, dragHandle);

const handlePill = figma.createRectangle();
handlePill.name = 'Pill';
handlePill.resize(36, 4);
handlePill.cornerRadius = 2;
handlePill.fills = solid('#CBD5E1');
dragHandle.appendChild(handlePill);

// 5B. Sheet Header Section
const sheetHeader = autoFrame({
  layout: 'VERTICAL',
  spacing: 4,
  name: 'Sheet Header'
});
appendFill(sheet, sheetHeader);

// Row 1: Warning badge and Close Button
const badgeHeaderRow = autoFrame({
  layout: 'HORIZONTAL',
  alignPrimary: 'SPACE_BETWEEN',
  alignCounter: 'CENTER',
  name: 'Badge Header Row'
});
appendFill(sheetHeader, badgeHeaderRow);

const lvl2Badge = autoFrame({
  layout: 'HORIZONTAL',
  spacing: 6,
  alignCounter: 'CENTER',
  pl: 8,
  pr: 10,
  pt: 4,
  pb: 4,
  name: 'Badge: Level 2 Peringatan'
});
lvl2Badge.fills = solid('#FEF2F2');
lvl2Badge.strokes = solid('#FECACA');
lvl2Badge.strokeWeight = 1;
lvl2Badge.cornerRadius = 8;
badgeHeaderRow.appendChild(lvl2Badge);
lvl2Badge.appendChild(svg(\`<svg width="10" height="10" viewBox="0 0 12 12" fill="none"><circle cx="6" cy="6" r="5" fill="#DC2626"/></svg>\`, 10, 10, 'red_dot'));
lvl2Badge.appendChild(txt('[Peringatan Cuaca Ekstrem]', { style: 'Bold', size: 12, color: '#991B1B' }));

// Close button (32x32)
const closeBtn = autoFrame({
  layout: 'HORIZONTAL',
  alignPrimary: 'CENTER',
  alignCounter: 'CENTER',
  primary: 'FIXED',
  counter: 'FIXED',
  name: 'Close Button'
});
closeBtn.fills = solid('#F1F5F9');
closeBtn.strokes = solid('#E2E8F0');
closeBtn.strokeWeight = 1;
closeBtn.cornerRadius = 16;
closeBtn.resize(32, 32);
closeBtn.appendChild(svg(\`<svg width="14" height="14" viewBox="0 0 14 14" fill="none"><path d="M10.5 3.5L3.5 10.5M3.5 3.5L10.5 10.5" stroke="#475569" stroke-width="2" stroke-linecap="round"/></svg>\`, 14, 14, 'close'));
badgeHeaderRow.appendChild(closeBtn);

// Title & Subtitle
wrappedTxt('Pemrograman Web', sheetHeader, { style: 'Bold', size: 18, color: '#0F172A', lineHeight: 24 });
wrappedTxt('Senin, 13:00 - 15:30 • Ruang Lab Komputer 3', sheetHeader, { style: 'Medium', size: 13, color: '#475569', lineHeight: 18 });

// Buffer Badge
const bufferInfo = autoFrame({
  layout: 'HORIZONTAL',
  spacing: 6,
  alignCounter: 'CENTER',
  pl: 10,
  pr: 10,
  pt: 5,
  pb: 5,
  name: 'Buffer Info'
});
bufferInfo.fills = solid('#EFF6FF');
bufferInfo.strokes = solid('#DBEAFE');
bufferInfo.strokeWeight = 1;
bufferInfo.cornerRadius = 8;
appendFill(sheetHeader, bufferInfo);
bufferInfo.appendChild(svg(\`<svg width="14" height="14" viewBox="0 0 24 24" fill="none"><path d="M12 22C17.52 22 22 17.52 22 12C22 6.48 17.52 2 12 2C6.48 2 2 6.48 2 12C2 17.52 6.48 22 12 22Z" stroke="#2563EB" stroke-width="1.8"/><path d="M12 6V12L15 15" stroke="#2563EB" stroke-width="1.8" stroke-linecap="round"/></svg>\`, 14, 14, 'buffer_clock'));
bufferInfo.appendChild(txt('Kampus UI Depok • Evaluasi: 12:30 (Buffer 30 mnt)', { style: 'Medium', size: 12, color: '#1E40AF' }));

// 5C. Weather Alert Summary Card (Crimson / Level 2)
const alertBanner = autoFrame({
  layout: 'VERTICAL',
  spacing: 6,
  pl: 14,
  pr: 14,
  pt: 10,
  pb: 10,
  name: 'Alert Banner (Level 2)'
});
alertBanner.fills = solid('#FEF2F2');
alertBanner.cornerRadius = 12;
alertBanner.strokes = solid('#FCA5A5');
alertBanner.strokeWeight = 1;
appendFill(sheet, alertBanner);

const alertTitleRow = autoFrame({
  layout: 'HORIZONTAL',
  spacing: 8,
  alignCounter: 'CENTER',
  name: 'Alert Title Row'
});
appendFill(alertBanner, alertTitleRow);
alertTitleRow.appendChild(svg(\`<svg width="18" height="18" viewBox="0 0 24 24" fill="none"><path d="M19 16.9C19.96 16.4 20.67 15.52 20.91 14.45C21.15 13.38 20.89 12.26 20.21 11.4C19.53 10.54 18.5 10.05 17.41 10.05H16.48C16.14 7.74 14.88 5.67 12.98 4.39C11.08 3.11 8.71 2.74 6.51 3.39C4.31 4.04 2.47 5.64 1.54 7.72C0.61 9.8 0.67 12.18 1.7 14.21C2.73 16.24 4.63 17.72 6.88 18.22" stroke="#DC2626" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/><path d="M13 14L10 18H14L11 22" stroke="#DC2626" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>\`, 18, 18, 'storm'));
alertTitleRow.appendChild(txt('Potensi Hujan Lebat Disertai Petir (85%)', { style: 'Bold', size: 14, color: '#991B1B' }));

wrappedTxt('WMO Code 95: Prakiraan hujan lebat & petir pada rentang perjalanan (12:30) hingga awal kuliah (13:30). Suhu 28°C, angin 34 km/j.', alertBanner, { style: 'Regular', size: 13, color: '#334155', lineHeight: 18 });

const adviceBox = autoFrame({
  layout: 'HORIZONTAL',
  pl: 10,
  pr: 10,
  pt: 6,
  pb: 6,
  name: 'Advice Box'
});
adviceBox.fills = solid('#FFFFFF');
adviceBox.cornerRadius = 8;
adviceBox.strokes = solid('#FECACA');
adviceBox.strokeWeight = 1;
appendFill(alertBanner, adviceBox);
wrappedTxt('Saran: Berangkat 20 menit lebih awal, bawa jas hujan tebal & amankan perangkat elektronik dalam tas kedap air.', adviceBox, { style: 'Semi Bold', size: 12, color: '#7F1D1D', lineHeight: 17 });

// 5D. Hourly Weather Breakdown
const hourlySec = autoFrame({
  layout: 'VERTICAL',
  spacing: 6,
  name: 'Section: Hourly Breakdown'
});
appendFill(sheet, hourlySec);
hourlySec.appendChild(txt('RINCIAN PER JAM (OPEN-METEO)', { style: 'Semi Bold', size: 11, color: '#64748B' }));

const hourlyGrid = autoFrame({
  layout: 'HORIZONTAL',
  spacing: 6,
  name: 'Hourly Grid Columns'
});
appendFill(hourlySec, hourlyGrid);

const hourlyData = [
  { time: '12:00', label: 'Perjalanan', temp: '30°C', rain: '45%', warn: false, badgeText: 'Gerimis', badgeBg: '#FFFBEB', badgeBorder: '#FDE68A', badgeColor: '#92400E' },
  { time: '13:00', label: 'Masuk', temp: '28°C', rain: '85%', warn: true, badgeText: 'Petir', badgeBg: '#FEF2F2', badgeBorder: '#FECACA', badgeColor: '#991B1B' },
  { time: '14:00', label: 'Kuliah', temp: '27°C', rain: '75%', warn: true, badgeText: 'Hujan', badgeBg: '#FEF2F2', badgeBorder: '#FECACA', badgeColor: '#991B1B' },
  { time: '15:00', label: 'Selesai', temp: '28°C', rain: '40%', warn: false, badgeText: 'Berawan', badgeBg: '#FFFBEB', badgeBorder: '#FDE68A', badgeColor: '#92400E' },
];

for (const h of hourlyData) {
  const col = autoFrame({
    layout: 'VERTICAL',
    spacing: 2,
    alignCounter: 'CENTER',
    pl: 4,
    pr: 4,
    pt: 6,
    pb: 6,
    name: 'Slot: ' + h.time
  });
  col.cornerRadius = 10;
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

  col.appendChild(txt(h.time, { style: 'Semi Bold', size: 12, color: '#0F172A' }));
  col.appendChild(txt(h.label, { style: 'Regular', size: 11, color: '#64748B' }));

  const hBadge = autoFrame({ layout: 'HORIZONTAL', pl: 6, pr: 6, pt: 2, pb: 2, name: 'Badge' });
  hBadge.fills = solid(h.badgeBg);
  hBadge.strokes = solid(h.badgeBorder);
  hBadge.strokeWeight = 1;
  hBadge.cornerRadius = 4;
  hBadge.appendChild(txt(h.badgeText, { style: 'Semi Bold', size: 11, color: h.badgeColor }));
  col.appendChild(hBadge);

  col.appendChild(txt(h.temp, { style: 'Bold', size: 15, color: '#0F172A' }));
  col.appendChild(txt(h.rain, { style: 'Semi Bold', size: 12, color: h.warn ? '#DC2626' : '#2563EB' }));
}

// 5E. Precipitation Probability Bar Chart
const chartSec = autoFrame({
  layout: 'VERTICAL',
  spacing: 6,
  pl: 12,
  pr: 12,
  pt: 8,
  pb: 8,
  name: 'Section: Precipitation Chart'
});
chartSec.fills = solid('#F8FAFC');
chartSec.cornerRadius = 12;
chartSec.strokes = solid('#E2E8F0');
chartSec.strokeWeight = 1;
appendFill(sheet, chartSec);

const chartHeader = autoFrame({
  layout: 'HORIZONTAL',
  alignPrimary: 'SPACE_BETWEEN',
  alignCounter: 'CENTER',
  name: 'Chart Header'
});
appendFill(chartSec, chartHeader);
chartHeader.appendChild(txt('Peluang Presipitasi Hujan (%)', { style: 'Semi Bold', size: 12, color: '#0F172A' }));
chartHeader.appendChild(txt('Ambang Waspada: >=70%', { style: 'Medium', size: 11, color: '#DC2626' }));

// Bars container with 70% threshold indicator
const barsBox = autoFrame({
  layout: 'HORIZONTAL',
  alignPrimary: 'SPACE_AROUND',
  alignCounter: 'MAX',
  pl: 8,
  pr: 8,
  pt: 4,
  pb: 4,
  primary: 'AUTO',
  counter: 'FIXED',
  name: 'Bars Visual Container'
});
barsBox.resize(329, 96);
barsBox.fills = solid('#FFFFFF');
barsBox.cornerRadius = 8;
barsBox.strokes = solid('#E2E8F0');
barsBox.strokeWeight = 1;
appendFill(chartSec, barsBox);

const barValues = [
  { time: '12:00', pct: 45, height: 32, color: '#F59E0B' },
  { time: '13:00', pct: 85, height: 62, color: '#DC2626' },
  { time: '14:00', pct: 75, height: 54, color: '#DC2626' },
  { time: '15:00', pct: 40, height: 28, color: '#F59E0B' },
];

for (const b of barValues) {
  const barCol = autoFrame({
    layout: 'VERTICAL',
    spacing: 2,
    alignCounter: 'CENTER',
    name: 'BarCol: ' + b.time
  });

  barCol.appendChild(txt(b.pct + '%', { style: 'Semi Bold', size: 11, color: b.color }));

  const rect = figma.createRectangle();
  rect.name = 'Bar';
  rect.resize(28, b.height);
  rect.cornerRadius = 4;
  rect.fills = solid(b.color);
  barCol.appendChild(rect);

  barCol.appendChild(txt(b.time, { style: 'Regular', size: 11, color: '#64748B' }));
  barsBox.appendChild(barCol);
}

// Dashed line inside barsBox using layoutPositioning ABSOLUTE
const threshLine = figma.createLine();
threshLine.name = '70% Warning Threshold Line';
threshLine.resize(310, 0);
threshLine.strokes = solid('#FCA5A5');
threshLine.strokeWeight = 1.5;
threshLine.dashPattern = [4, 3];
barsBox.appendChild(threshLine);
threshLine.layoutPositioning = 'ABSOLUTE';
threshLine.x = 10;
threshLine.y = 42;

// Subtle threshold reference note below bars
const threshNote = autoFrame({
  layout: 'HORIZONTAL',
  spacing: 5,
  alignCounter: 'CENTER',
  name: 'Threshold Note'
});
threshNote.appendChild(svg(\`<svg width="10" height="10" viewBox="0 0 10 10" fill="none"><circle cx="5" cy="5" r="4" fill="#DC2626"/></svg>\`, 10, 10, 'red_dot'));
threshNote.appendChild(txt('Pukul 13:00 & 14:00 melebihi ambang waspada 70%', { style: 'Medium', size: 11, color: '#991B1B' }));
appendFill(chartSec, threshNote);

// 5F. Bottom CTA Button (48dp height, 15sp SemiBold, Slate-900)
const closeSheetBtn = autoFrame({
  layout: 'HORIZONTAL',
  alignPrimary: 'CENTER',
  alignCounter: 'CENTER',
  primary: 'AUTO',
  counter: 'FIXED',
  name: 'Button: Tutup Rincian Cuaca'
});
closeSheetBtn.fills = solid('#0F172A');
closeSheetBtn.cornerRadius = 12;
closeSheetBtn.resize(353, 48);
closeSheetBtn.appendChild(txt('Mengerti & Tutup', { style: 'Semi Bold', size: 15, color: '#FFFFFF' }));
appendFill(sheet, closeSheetBtn);

// 5G. Navigation Gesture Bar
const navBar = autoFrame({
  layout: 'HORIZONTAL',
  alignPrimary: 'CENTER',
  alignCounter: 'CENTER',
  primary: 'AUTO',
  counter: 'FIXED',
  name: 'Navigation Bar'
});
navBar.resize(353, 16);
const navPill = figma.createRectangle();
navPill.name = 'Gesture Pill';
navPill.resize(108, 4);
navPill.cornerRadius = 2;
navPill.fills = solid('#0F172A');
navBar.appendChild(navPill);
appendFill(sheet, navBar);

s5b.appendChild(sheet);

// Anchor sheet flush at the bottom
sheet.x = 0;
sheet.y = 852 - sheet.height;
console.log('Sheet calculated height:', sheet.height, 'Sheet Y:', sheet.y);

console.log('Polished Screen 5B created with Node ID:', s5b.id);
figma.viewport.scrollAndZoomIntoView([s5b]);

// Export screenshot
const bytes = await s5b.exportAsync({ format: 'PNG', constraint: { type: 'SCALE', value: 1 } });
return {
  id: s5b.id,
  name: s5b.name,
  x: s5b.x,
  y: s5b.y,
  width: s5b.width,
  height: s5b.height,
  sheetHeight: sheet.height,
  sheetY: sheet.y,
  base64: figma.base64Encode(bytes)
};
`;

async function main() {
  console.log('Building polished Screen 5B...');
  const res = await runFigma(figmaScript, 60000);
  console.log('Figma result:', {
    id: res.result.id,
    name: res.result.name,
    sheetHeight: res.result.sheetHeight,
    sheetY: res.result.sheetY
  });

  const outPath = path.resolve('docs/screen_5b_weather_sheet.png');
  fs.writeFileSync(outPath, Buffer.from(res.result.base64, 'base64'));
  console.log('Saved screenshot to:', outPath);
}

main().catch(err => {
  console.error(err);
  process.exit(1);
});
