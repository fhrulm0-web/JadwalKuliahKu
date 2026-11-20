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
- **Master Frame Node ID**: `8:687`
- **Master Frame Name**: `Design System & Component Library`
- **Position & Dimensions**: `x: 0, y: 0`, `width: 480px`, `height: 2137px`

### Component Registry
| Component Name | Node ID | Size (W x H) | Description |
|---|---|---|---|
| `Buttons/Primary` | `8:783` | 432 x 48dp | Filled button (`#1E3A8A`), radius 12dp, text white Label Large |
| `Buttons/Outlined` | `8:785` | 432 x 48dp | Outlined button, 1.5dp stroke (`#CBD5E1`), radius 12dp, text primary |
| `Chips/DayTab-Senin-Active` | `8:788` | 86 x 32dp | Active day tab chip (`#1E3A8A`), radius 18dp, text white |
| `Chips/DayTab-Selasa-Inactive` | `8:790` | 93 x 34dp | Inactive day tab chip, white fill, 1dp stroke (`#CBD5E1`) |
| `Chips/DayTab-Rabu-Inactive` | `8:792` | 84 x 34dp | Inactive day tab chip |
| `Chips/DayTab-Kamis-Inactive` | `8:794` | 88 x 34dp | Inactive day tab chip |
| `Badges/Weather-Level0-Safe` | `8:800` | 192 x 27dp | Emerald pill (`#ECFDF5`), border `#A7F3D0`, text `#065F46` |
| `Badges/Weather-Level1-Caution` | `8:802` | 207 x 27dp | Amber pill (`#FFFBEB`), border `#FDE68A`, text `#92400E` |
| `Badges/Weather-Level2-Warning` | `8:804` | 241 x 27dp | Rose pill (`#FEF2F2`), border `#FECACA`, text `#991B1B` |
| `Badges/Mode-Online` | `8:807` | 95 x 27dp | Indigo pill (`#EFF6FF`), border `#BFDBFE`, text `#1E40AF` |
| `Badges/Mode-Offline` | `8:809` | 90 x 27dp | Slate pill (`#F1F5F9`), border `#E2E8F0`, text `#475569` |
| `Banners/Alert-Level2` | `8:815` | 432 x 76dp | Warning banner (`#FEF2F2`), border `#FECACA`, text `#991B1B` |
| `Banners/Alert-Level1` | `8:818` | 432 x 76dp | Caution banner (`#FFFBEB`), border `#FDE68A`, text `#92400E` |
| `Banners/Alert-Level0` | `8:821` | 432 x 76dp | Safe banner (`#ECFDF5`), border `#A7F3D0`, text `#065F46` |
| `Banners/Permission-ExactAlarm` | `8:824` | 432 x 60dp | System permission alert banner with integrated "Aktifkan" button |
| `Navigation/Bottom-Bar` | `8:833` | 432 x 72dp | M3 Bottom navigation bar with 3 tabs and clean vector icons |
| `Cards/Course-Item` | `8:858` | 432 x 136dp | Course card template with time badge, switch toggle, and weather pill |

---

## 6. Implementation Guidelines for Designers & Developers

1. **Screen Frame Specs**:
   - Modern Android baseline: **393 x 852 dp**.
   - Margin: **16dp** left and right padding for main content containers.
   - Screen coordinates:
     * Design System Library: `x: 0, y: 0`
     * Screen 1 (Onboarding / Campus Setup): `x: 500, y: 0`
     * Screen 2 (Today Schedule): `x: 1000, y: 0`
     * Screen 3 (Weekly Schedule): `x: 1500, y: 0`
     * Screen 4 (Course Form): `x: 2000, y: 0`
     * Screen 5 (Modals & Bottom Sheets): `x: 2500, y: 0`

2. **Touch Targets**:
   - Every clickable action, button, toggle, and tab MUST guarantee a minimum touch target area of **48 x 48 dp**.

3. **Accessibility**:
   - High contrast must be maintained for all text: Body copy >= 4.5:1 against surface, titles/headings >= 3:1.
   - Colored warning banners use tinted text derived from the primary hue (`#991B1B` on `#FEF2F2`, `#92400E` on `#FFFBEB`, `#065F46` on `#ECFDF5`), never raw gray text.

4. **Jetpack Compose Mapping**:
   - Colors map directly to `MaterialTheme.colorScheme` and custom `WeatherAlertColors` extension.
   - Typography maps directly to `androidx.compose.material3.Typography`.
   - Shapes map to `androidx.compose.material3.Shapes`.
