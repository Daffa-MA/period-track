# ATHAURA UI/UX Polish Design Specification

## Design System (LunaFlow-inspired)

### 1. Spacing Grid (8px base)
- **4px** - micro gaps (icon spacing)
- **8px** - tight (component internal spacing)
- **12px** - small (card padding, section gaps)
- **16px** - base (standard padding, screen margins)
- **24px** - large (section breaks)
- **32px** - xlarge (screen separations)

### 2. Card System

**Base Card:**
- Background: Surface (white)
- Border: none
- Radius: 16dp
- Padding: 16dp
- Shadow: `elevation(4.dp)` 0 2px 8px rgba(0,0,0,0.08)
- Spacing between cards: 12dp

**Elevated Card (CTAs, highlights):**
- Shadow: `elevation(8.dp)` 0 4px 16px rgba(0,0,0,0.12)
- Interactive lift on hover

### 3. Button States & Styling

**Primary Button:**
- Default: bg Primary (#F472B6), text white, height 48dp, radius 12dp
- Hover/Pressed: brightness +10%, scale 98%
- Disabled: opacity 50%, no interactions
- Loading: spinner overlay, disabled state

**Secondary Button (Cancel, Outline):**
- Default: border 2dp Primary, bg transparent, text Primary
- Hover: bg Primary.copy(alpha=0.1)
- Pressed: inset shadow, scale 98%

### 4. Component Refinements

#### Energy Level Selector
- Current: 5x 40dp boxes (too small)
- Improved: 5x 56dp boxes, spacing 8dp
- Full responsive width: (width - 32dp padding) / 5
- Touch target: 48dp minimum
- Label below: "Very Low" → "Very High"

#### Flow Selection (Menstrual Flow)
- Unify with chips pattern (not mixed radio + text)
- FilterChip style: selected bg Primary, unselected bg surface border
- Icon optional: drop icon for context
- Spacing: 8dp between chips, 2-column grid

#### Mood/Symptoms Chips
- Unselected: bg surface, border Border color, text onSurface
- Selected: bg Primary, text white
- Height: 40dp minimum
- Hover: border Primary
- Tap animation: scale 1.0 → 1.05 → 1.0

#### Cancel Button
- Currently: plain text on surfaceVariant (unclear)
- Improved: **button style** with border 2dp, rounded 12dp
- bg surfaceVariant, text onSurface
- Visible & tappable

### 5. Color Corrections

Replace hardcoded colors with theme:
- `Color(0xFFDC2626)` → `Error`
- `Color(0xFF15803D)` → `Success`
- Calendar: Error (period), Primary (ovulation), Mint (fertile), Lavender (predicted), Success (today)

### 6. Animation Specs

**Card Entry (cascade):**
```
Duration: 300ms
Timing: easeOut (spring spec for smooth deceleration)
Sequence:
  - Card 1 (delay 0ms): translateY(+24dp) + alpha(0%) → Y(0) alpha(100%)
  - Card 2 (delay 100ms): same
  - Card 3 (delay 200ms): same
  - Card 4 (delay 300ms): same
  - Card 5 (delay 400ms): same
```

**Button Press:**
```
Duration: 100ms
Scale: 1.0 → 0.98 → 1.0
Shadow: default → -2px inset → default
```

**Chip Selection:**
```
Duration: 150ms easeOut
Scale: 1.0 → 1.05 → 1.0
Ripple: subtle (Material 3 default)
```

**Screen Transition (LazyColumn items):**
```
Duration: 300ms
Fade: 0 → 1
Offset: translateY(+32dp) → 0
Stagger: 50ms per item
```

### 7. Mobile Responsiveness

**Breakpoints:**
- Small screens (<360dp): padding 12dp (vs 16dp)
- Calendar day cells: 48dp minimum (currently 40dp)
- Bottom nav: 64dp height (standard)
- All interactive: 48dp touch target minimum

**Adaptive:**
- Energy selector: responsive width = (screenWidth - 32) / 5
- Cards: fillMaxWidth with horizontal padding
- Buttons: fillMaxWidth with padding

### 8. Focus & Accessibility

**Focus States (keyboard navigation):**
- Outline: 2dp Primary
- Stroke: rounded matching component (radius + 2dp)
- Visible on tab/focus
- High contrast indicator

**Color Contrast:**
- Text on Primary: white (verified ✓)
- Text on surface: TextPrimary dark (verified ✓)
- Error text: Error red (verify)

### 9. Typography (existing, verified)

- **Headlines:** 16-32sp, SemiBold/Bold
- **Body:** 12-16sp, Regular/Medium
- **Labels:** 11-14sp, Medium
- Line height: consistent (1.4-1.5)

## Implementation Priority

1. **Phase 1 - Foundation:**
   - Update Color.kt (add Success color if missing)
   - Update Theme.kt card shadows/elevation
   - Create Spacing object constants
   
2. **Phase 2 - Components:**
   - Refactor button styles (Primary + Secondary)
   - Improve chip styles (unified, consistent)
   - Fix energy selector (56dp boxes)
   - Fix flow selection (unified chips)
   - Update cancel button (bordered)

3. **Phase 3 - Screens:**
   - HomeScreen: card cascades, spacing grid
   - DailyTrackingScreen: component refinements
   - CalendarScreen: color theme, cell sizing
   - ProfileScreen: cascade animations
   - InsightsScreen: visual polish

4. **Phase 4 - Interactions:**
   - Button animations (press effects)
   - Chip animations (selection scale)
   - Screen transitions (stagger, fade-in)

## Files to Modify

```
app/src/main/java/com/athaura/app/
├── ui/theme/
│   ├── Color.kt (add Success, verify all)
│   ├── Theme.kt (elevation, shadows)
│   └── Spacing.kt (NEW: constants)
├── core/components/
│   ├── AthauraButton.kt (NEW: unified button system)
│   ├── AthauraCh
ips.kt (NEW: unified chips)
│   ├── EnergySelector.kt (REFACTOR: 56dp boxes)
│   ├── FlowSelector.kt (REFACTOR: unified chips)
│   └── (existing animated components - update cascade)
└── feature/
    ├── home/HomeScreen.kt (REFACTOR: spacing, cascades)
    ├── tracking/DailyTrackingScreen.kt (REFACTOR: components)
    ├── calendar/CalendarScreen.kt (UPDATE: colors, sizing)
    ├── profile/ProfileScreen.kt (UPDATE: animations)
    └── insights/InsightsScreen.kt (Polish)
```

---

**Start Phase 1: Foundation (colors, spacing, elevation)**
