# Daily Log Screen Design

## Overview
Daily Log screen accessible from bottom navigation menu (Edit icon).
Direct access to daily tracking without going through Calendar.

## Layout Structure

```
┌─────────────────────────────────┐
│ Daily Log                       │
│ Today - Nov 19, 2026            │
├─────────────────────────────────┤
│ ┌───────────────────────────────┐│
│ │ Current Status                 ││
│ │ Day 15 • Follicular Phase      ││
│ │ Next period in 13 days         ││
│ └───────────────────────────────┘│
├─────────────────────────────────┤
│ How are you feeling?             │
│ [Happy] [Calm] [Sad] ...        │
│ [Anxious] [Irritable] [Stress]  │
├─────────────────────────────────┤
│ Any symptoms?                    │
│ [Cramps] [Headache] [Bloating]  │
│ [Acne] [Fatigue] [Tenderness]  │
│ [Nausea] [Back pain]            │
├─────────────────────────────────┤
│ Menstrual flow                   │
│ ○ Spotting  ○ Light             │
│ ○ Medium    ○ Heavy             │
├─────────────────────────────────┤
│ Pain level (0-10): ━━━━━ 5      │
├─────────────────────────────────┤
│ Energy: ■ ■ ■ ░ ░               │
├─────────────────────────────────┤
│ Notes (optional)                 │
│ [Text field - 120dp height]      │
├─────────────────────────────────┤
│ [Save Tracking]                 │
│ [Cancel]                        │
├─────────────────────────────────┤
│ Previous Logs                    │
│ Nov 18: Happy, Cramps, Light   │
│ Nov 17: Calm, Fatigue, Medium  │
│ Nov 16: Stressed, Multiple ... │
└─────────────────────────────────┘
```

## Key Features

### 1. Current Status Card
- Shows today's cycle day
- Current phase (Menstruation/Follicular/Ovulation/Luteal)
- Days until next period
- Color-coded phase indicator

### 2. Quick Input Section
- All tracking options from DailyTrackingScreen
- Mood: 7 options (2 rows)
- Symptoms: 8 multi-select chips (2 per row)
- Flow: 4 radio options
- Pain slider: 0-10
- Energy: 5-tap bar
- Notes: Free text

### 3. Previous Logs
- Quick view of last 3 logged days
- Tap to view full details or edit
- Shows mood + primary symptoms + flow

### 4. Actions
- Save button (Primary pink, animated)
- Cancel button (Secondary gray)

## Design System Applied

**Colors:**
- Status card: Primary pink (#F472B6) accent
- Selected chips: Primary pink + white text
- Unselected: Surface variant
- Text: On-surface colors per hierarchy

**Spacing:**
- 16dp horizontal padding
- 12dp between sections
- 8dp between chips

**Typography:**
- Title: Headline Small
- Labels: Title Medium
- Body: Body Medium
- Section headers: consistent with other screens

**Components Used:**
- AnimatedAthauraCard (status card with 0ms delay)
- AnimatedPrimaryButton (for save)
- FilterChip (mood/symptoms)
- Slider (pain)
- Bar chart visualization (energy)
- TextField (notes)

## Interactions

### Entry Point
- Tap "Log" in bottom nav (Edit icon)
- Opens today's log (auto-filled if already logged)
- Or blank form if first log of the day

### Form Behavior
- All fields optional except date
- Real-time form state in ViewModel
- Validation on save

### Post-Save
- Show confirmation toast
- Option to add another day's log
- Navigate back to Home or stay in Log screen

## Animations (G2 Phase 1)
- Status card: Fade + slide up (100ms delay)
- Input sections: Fade + slide (150ms each, staggered)
- Save button: 0.98x scale on press
- Previous logs: Staggered entrance

## Future Enhancements (G3+)
- Swipe between dates
- Edit previous logs
- Export logs
- Share logs with healthcare provider
- Pattern analysis
- Reminders for tracking
