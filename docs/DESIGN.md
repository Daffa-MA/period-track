# ATHAURA Design System for Stitch

## Color Palette

### Primary
- Primary: #F472B6 (Pink - main action)
- Primary Dark: #DB2777 (Dark pink - hover/pressed)

### Accents
- Lavender: #C4B5FD (Predictions, secondary elements)
- Mint: #A5D8D0 (Fertile window, positive states)
- Butter: #FDE68A (Highlights, attention)

### Semantic
- Error: #DC2626 (Error, destructive)
- Success: #15803D (Positive outcomes)

### Neutrals
- Background: #FFF8FC (Page background)
- Surface: #FFFFFF (Card background)
- Text Primary: #352B37 (Main text)
- Text Secondary: #927F8B (Subtle text)
- Border: #F5DCE8 (Dividers)

## Typography

### Font Family
Plus Jakarta Sans (SansSerif)

### Scale
- Display Large: 32sp, Bold
- Display Medium: 28sp, Bold
- Display Small: 24sp, Bold
- Headline Large: 20sp, Bold
- Headline Medium: 18sp, SemiBold
- Headline Small: 16sp, SemiBold
- Title Large: 16sp, SemiBold
- Title Medium: 14sp, SemiBold
- Title Small: 12sp, Medium
- Body Large: 16sp, Normal
- Body Medium: 14sp, Normal
- Body Small: 12sp, Normal
- Label Large: 14sp, Medium
- Label Medium: 12sp, Medium
- Label Small: 11sp, Medium

## Components

### Button
- Primary: Pink (#F472B6), White text, 8dp radius, 44dp height
- Secondary: Surface with border, 8dp radius, 44dp height
- State: Press scale 0.98x, 100-150ms spring animation

### Card
- Background: White (#FFFFFF)
- Corner radius: 12dp
- Elevation: 2dp shadow
- Padding: 16dp internal
- Margin: 16dp horizontal, 8dp vertical

### Chip / Filter
- Selected: Primary pink, white text
- Unselected: Surface variant
- Corner radius: 8dp
- Height: 32dp

### Input
- TextField: Surface background, Primary border on focus
- Height: 40-120dp depending on type
- Corner radius: 8dp
- Padding: 12dp

### Progress
- Track: Surface variant
- Indicator: Primary pink
- Height: 8dp
- Corner radius: 4dp
- Animation: Spring, smooth update

## Screens

### 1. Home Screen
- Header: Greeting + "ATHAURA" title
- Cards (staggered entrance):
  - Your Cycle (day, phase)
  - Next Period (countdown + big number)
  - Cycle Progress (bar)
  - Today's Log (empty state or summary)
  - Daily Tip (info card)
- Bottom: 5-item navigation

### 2. Calendar Screen
- Header: Month/year + nav arrows
- Legend: 5 color indicators
- Grid: 7x6 calendar
  - Period: Red (#DC2626)
  - Ovulation: Pink (#F472B6)
  - Fertile: Mint (#A5D8D0)
  - Predicted: Lavender (#C4B5FD)
  - Today: Green (#15803D)
- Size: 40dp × 40dp cells

### 3. Daily Log / Tracking Screen
- Current Status: Cycle info card
- Sections:
  - Mood: FilterChip selector (7 options, 2 rows)
  - Symptoms: FilterChip multi-select (8 options, 2 per row)
  - Flow: Radio selector (4 levels)
  - Pain: Slider 0-10
  - Energy: 5-tap bar
  - Notes: TextField
- Error display: Red background, error text
- Actions: Save (pink button), Cancel (gray)
- Previous logs: List of recent entries

### 4. Insights Screen (Placeholder)
- Charts area (future charts)
- Cycle stats
- Pattern analysis

### 5. Profile Screen (Placeholder)
- User info
- Settings
- App preferences

## Animations

### Screen Transitions
- Duration: 300ms (250-350ms range)
- Type: Fade + Slide
- Curve: Tween (linear)

### Component Interactions
- Button press: 0.98x scale, spring animation
- Card entrance: Fade + vertical slide (200ms)
- Progress update: Spring animation (no bounce)
- Chip selection: Quick fade (150ms)

### Navigation
- Bottom nav: No animation (instant)
- Screen swap: Fade in/out

## Spacing System

### Margins
- Horizontal page padding: 16dp
- Vertical spacing between cards: 8-12dp
- Section margins: 8dp

### Padding
- Card internal: 16dp
- Button content: 8dp vertical
- Component internal: 12dp

### Touch Targets
- Minimum: 40dp
- Calendar day cells: 40dp × 40dp
- Nav items: Responsive

## Dark Mode (Future)

- Background: #1A1620
- Surface: #2A2430
- Text: Light variants
- Same color accents

## States

### Loading
- CircularProgressIndicator: Primary pink
- Overlay: Semi-transparent

### Empty
- Centered message + icon
- CTA button to create entry

### Error
- Red box with error message
- Retry/dismiss options

### Success
- Toast (not built in G2)
- Form reset

## Accessibility

- Contrast ratios: WCAG AA compliant
- Min text size: 12sp
- Color + text indicators (not color-only)
- Touch targets: 40dp minimum
- Focus indicators: Visible
- Reduced motion: Respected via Material 3
