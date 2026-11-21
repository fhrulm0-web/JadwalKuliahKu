# JadwalKuliahKu Design System Specification

## 1. Overview & Philosophy

JadwalKuliahKu is a utility-focused, native Android college schedule application with Open-Meteo weather integration. The design language is built on **Google Material 3 (Material You)**, engineered for quick daily scannability, deterministic weather status comprehension, and high accessibility (WCAG AA).

### Core Principles
- **Utilitarian Clarity**: Academic schedules and weather forecasts are presented with zero clutter. Information hierarchy guides student decisions within seconds.
- **Deterministic Color Semantics**: Weather status is communicated via distinct, tested color pairings that maintain legible contrast across both light and dark modes.
- **Zero Decorative Symbols**: Adheres strictly to clean vector iconography and text labels without emojis or decorative glyphs in copy.
- **Native Android Ergonomics**: Minimum 48x48dp touch targets, standard bottom navigation, and Material 3 auto layout token alignments.

---

## 2. Color Token Architecture

The color system employs a three-layer token structure: Primitive -> Semantic -> Component.

### 2.1 Primitive & Semantic Brand Palette
| Token Name | Hex Code | Role / Usage |
|---|---|---|
| `md.sys.color.primary` | `#1E3A8A` | Deep Indigo. Primary actions, active navigation icons, key highlights |
| `md.sys.color.primary-variant` | `#2563EB` | Sapphire Blue. Interactive links, secondary highlights |
| `md.sys.color.secondary` | `#0D9488` | Teal Accent. Secondary buttons, specific filter tags |
| `md.sys.color.surface-bg` | `#F8FAFC` | Slate 50. Screen canvas background |
| `md.sys.color.surface-card` | `#FFFFFF` | Pure White. Card containers, elevated surfaces |
| `md.sys.color.surface-highlight`| `#F1F5F9` | Slate 100. Neutral chips, inactive toggle track, input fills |
| `md.sys.color.surface-dark` | `#0F172A` | Slate 900. Dark theme background / high-contrast containers |
| `md.sys.color.outline` | `#E2E8F0` | Slate 200. Default card borders, dividers, subtle outlines |
| `md.sys.color.outline-variant` | `#CBD5E1` | Slate 300. Inactive button borders, text field borders |
| `md.sys.color.text-primary` | `#0F172A` | Slate 900. High-emphasis headings, titles, active labels |
| `md.sys.color.text-secondary` | `#475569` | Slate 600. Medium-emphasis subtitles, metadata, room info |
| `md.sys.color.text-muted` | `#64748B` | Slate 500. Captions, helper texts, inactive tab labels |
| `md.sys.color.text-disabled` | `#94A3B8` | Slate 400. Disabled states, spec annotations |

### 2.2 Semantic Weather Tokens
Deterministic 3-level warning hierarchy based on WMO standards and Open-Meteo precipitation intensity:

| Level / Mode | Background | Border | Text Foreground | Condition Trigger |
|---|---|---|---|---|
| **Level 0 (Safe / Kondusif)** | `#ECFDF5` | `#A7F3D0` | `#065F46` | Clear / overcast, rain prob < 40%, wind < 30 km/h |
| **Level 1 (Caution / Waspada)**| `#FFFBEB` | `#FDE68A` | `#92400E` | Drizzle / windy, rain prob 40-69%, wind >= 30 km/h |
| **Level 2 (Warning / Peringatan)**| `#FEF2F2` | `#FECACA` | `#991B1B` | Heavy rain / thunder, rain prob >= 70%, precip >= 2.0 mm |
| **Online Class (Daring)** | `#EFF6FF` | `#BFDBFE` | `#1E40AF` | Remote lecture, outdoor travel buffer suppressed |
| **Offline / No Forecast** | `#F1F5F9` | `#E2E8F0` | `#475569` | Stale cache (>12h) or offline mode fallback |

---

## 3. Typography Scale (Inter / Roboto Material 3)

All type sizes map to Material 3 standard typographic roles:

| Role | Font Size | Line Height | Weight | Tracking | Usage |
|---|---|---|---|---|---|
| **Display Large** | 28sp | 36dp | Bold (700) | -0.02em | Onboarding hero, critical headers |
| **Headline Medium** | 22sp | 28dp | Bold (700) | -0.01em | Top App Bar titles, main screen headers |
| **Title Large** | 18sp | 24dp | Semi Bold (600) | 0 | Section headers, dialog headers |
| **Title Medium** | 16sp | 22dp | Semi Bold (600) | 0.01em | Course card titles, form field headers |
| **Body Large** | 16sp | 24dp | Regular (400) | 0.01em | Primary explanatory body copy, descriptions |
| **Body Medium** | 14sp | 20dp | Regular (400) | 0.02em | Alert banner descriptions, dialog body text |
| **Label Large** | 14sp | 20dp | Semi Bold (600) | 0.01em | Primary and secondary button text (48dp height) |
| **Label Medium** | 12sp | 16dp | Medium (500) | 0.02em | Weather badges, status pills, day count badges |
| **Caption Small** | 11sp | 14dp | Regular (400) | 0.02em | Timestamps, helper footnotes, sync status |

---

## 4. Spacing, Elevation & Corner Radii

### 4.1 Spacing Scale
- `space-4`: 4dp (Tight grouping, badge internal padding)
- `space-8`: 8dp (Element gaps, chip spacing, icon margins)
- `space-12`: 12dp (Component row gaps, input field internal spacing)
- `space-16`: 16dp (Screen side margins, card internal padding)
- `space-20`: 20dp (Inter-card gaps)
- `space-24`: 24dp (Section separators, modal padding)
- `space-32`: 32dp (Major layout blocks, onboarding margins)

### 4.2 Corner Radii
- `radius-sm`: 6dp (Time and small mode pills)
- `radius-md`: 8dp (Weather status badges, action buttons inside banners)
- `radius-lg`: 12dp (Standard buttons, alert banners, bottom navigation)
- `radius-xl`: 16dp (Course cards, dialog containers, bottom sheets)
- `radius-pill`: 18dp - 24dp (Day filter chips, toggle switch tracks)

### 4.3 Elevation & Shadows
- Flat / Subtle Border: Cards and banners use 1dp outline (`#E2E8F0` or semantic border) without blur halo.
- Modal & Sheet: 4dp - 8dp elevation with soft y-offset (`offset-y: 4px`, `blur: 16px`, `color: rgba(15, 23, 42, 0.08)`).

---

## 5. Reusable Component Inventory (Figma)

All components are authored in Figma under the Master Frame:
- **Master Frame Node ID**: `29:1841`
- **Master Frame Name**: `Sistem Desain & Pustaka Komponen`
- **Position & Dimensions**: `x: 0, y: 0`, `width: 480px`, `height: 2137px`

### Component Registry (Indonesian Localization)
| Component Name | Node Name (Figma) | Role / Usage |
|---|---|---|
| `Buttons/Primary` | `Tombol/Utama (Primary)` | Filled button (`#1E3A8A`), radius 12dp, text white Label Large |
| `Buttons/Outlined` | `Tombol/Garis-Luar (Outlined)` | Outlined button, 1.5dp stroke (`#CBD5E1`), radius 8dp, text primary |
| `Buttons/FAB` | `Tombol/Aksi-Mengambang (FAB)` | Floating action button (56x56dp), radius 16dp, `#1E3A8A` |
| `Chips/DayTab-Active` | `Chip/Hari-Aktif` | Active day tab chip (`#1E3A8A`), radius 18dp, text white |
| `Chips/DayTab-Inactive` | `Chip/Hari-Inaktif` | Inactive day tab chip, white fill, 1dp stroke (`#CBD5E1`) |
| `Badges/Weather-Safe` | `Lencana/Cuaca-Kondusif (Level 0)` | Emerald pill (`#ECFDF5`), border `#A7F3D0`, text `#065F46` |
| `Badges/Weather-Caution` | `Lencana/Cuaca-Waspada (Level 1)` | Amber pill (`#FFFBEB`), border `#FDE68A`, text `#92400E` |
| `Badges/Weather-Warning` | `Lencana/Cuaca-Peringatan (Level 2)` | Rose pill (`#FEF2F2`), border `#FECACA`, text `#991B1B` |
| `Badges/Mode-Online` | `Lencana/Kelas-Daring` | Indigo pill (`#EFF6FF`), border `#BFDBFE`, text `#1E40AF` |
| `Banners/Alert-Warning` | `Spanduk/Peringatan-Cuaca-Ekstrem` | Warning banner (`#FEF2F2`), border `#FECACA`, text `#991B1B` |
| `Banners/Alert-Caution` | `Spanduk/Waspada-Cuaca` | Caution banner (`#FFFBEB`), border `#FDE68A`, text `#92400E` |
| `Banners/Alert-Safe` | `Spanduk/Cuaca-Kondusif` | Safe banner (`#ECFDF5`), border `#A7F3D0`, text `#065F46` |
| `Banners/Permission-ExactAlarm` | `Spanduk/Izin-Alarm-Presisi` | Permission warning banner with integrated "Aktifkan" button |
| `Navigation/Bottom-Bar` | `Bilah Navigasi Bawah (3 Menu)` | M3 Bottom navigation bar with 3 tabs and clean vector icons |
| `Cards/Course-Item` | `Kartu Kuliah (Today & Weekly)` | Course card template with time badge, switch toggle / weather pill |

---

## 6. Implementation Guidelines for Designers & Developers

1. **Screen Frame Specs**:
   - Modern Android baseline: **393 x 852 dp**.
   - Margin: **16dp** left and right padding for main content containers.
   - Synchronized Master Frames (Bahasa Indonesia):
     * Sistem Desain: `Sistem Desain & Pustaka Komponen` (`29:1841`, `x: 0, y: 0`)
     * Layar 0: `Layar 0 - Layar Sambutan & Selamat Datang` (`29:2`, `x: 500, y: 900`)
     * Layar 1: `Layar 1 - Setup Lokasi Kampus` (`29:976`, `x: 500, y: 0`)
     * Layar 2: `Layar 2 - Jadwal Kuliah Hari Ini` (`29:1032`, `x: 1000, y: 0`)
     * Layar 2 Empty: `Layar 2 - Hari Bebas Kuliah (Empty State)` (`29:1166`, `x: 1000, y: 900`)
     * Layar 3: `Layar 3 - Jadwal Kuliah Mingguan` (`29:1229`, `x: 1500, y: 0`)
     * Layar 3 Empty: `Layar 3 - Hari Tanpa Kuliah (Rabu)` (`29:1349`, `x: 1500, y: 900`)
     * Layar 4: `Layar 4 - Formulir Mata Kuliah (Tambah & Edit)` (`29:1417`, `x: 2000, y: 0`)
     * Layar 5A: `Layar 5A - Dialog Peringatan Bentrok Jadwal` (`29:1543`, `x: 2500, y: 0`)
     * Layar 5B: `Layar 5B - Lembar Detail Cuaca Perkuliahan` (`29:1565`, `x: 2950, y: 0`)
     * Layar 6: `Layar 6 - Pengaturan Aplikasi` (`29:1629`, `x: 3450, y: 0`)
     * Alur Pengguna: `Alur Pengguna & Arsitektur Navigasi Layar` (`29:1771`, `x: 500, y: -480`)

2. **Touch Targets**:
   - Every clickable action, button, toggle, and tab MUST guarantee a minimum touch target area of **48 x 48 dp**.

3. **Accessibility**:
   - High contrast must be maintained for all text: Body copy >= 4.5:1 against surface, titles/headings >= 3:1.
   - Colored warning banners use tinted text derived from the primary hue (`#991B1B` on `#FEF2F2`, `#92400E` on `#FFFBEB`, `#065F46` on `#ECFDF5`), never raw gray text.

4. **Jetpack Compose Mapping**:
   - Colors map directly to `MaterialTheme.colorScheme` and custom `WeatherAlertColors` extension.
   - Typography maps directly to `androidx.compose.material3.Typography`.
   - Shapes map to `androidx.compose.material3.Shapes`.
