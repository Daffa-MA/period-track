import io

# ---- 1. amber tokens for the ovulation phase ----
p = 'app/src/main/java/com/athaura/app/ui/theme/Pastels.kt'
s = io.open(p, encoding='utf-8').read()
s = s.replace('''    val sageInk: Color
)''', '''    val sageInk: Color,
    val amberSoft: Color,
    val amberInk: Color
)''', 1)
s = s.replace('''    sageInk = SageInk
)''', '''    sageInk = SageInk,
    amberSoft = Color(0xFFFBEFD9),
    amberInk = Color(0xFF8A5A15)
)''', 1)
s = s.replace('''    sageInk = Color(0xFFBFD8C3)
)''', '''    sageInk = Color(0xFFBFD8C3),
    amberSoft = Color(0xFF3A3020),
    amberInk = Color(0xFFEBC98A)
)''', 1)
s = s.replace('''    fun sageInk(): Color = LocalPastels.current.sageInk''', '''    fun sageInk(): Color = LocalPastels.current.sageInk

    fun amberSoft(): Color = LocalPastels.current.amberSoft

    fun amberInk(): Color = LocalPastels.current.amberInk''')
io.open(p, 'w', encoding='utf-8').write(s)

# ---- 2. Home phase card ----
p = 'app/src/main/java/com/athaura/app/feature/home/HomeScreen.kt'
s = io.open(p, encoding='utf-8').read()

s = s.replace('''                    StaggerIn(3) { PhaseCard(phase = cycle.cyclePhaseName) }''',
              '''                    StaggerIn(3) { PhaseCard(phase = cycle.phase) }''')

start = s.index('@Composable\nprivate fun PhaseCard(')
end = s.index('private fun phaseDescription(')
old = s[start:end]

new = '''@Composable
private fun PhaseCard(phase: PhaseInfo) {
    val soft = phaseSoftColor(phase.phase)
    val ink = phaseInkColor(phase.phase)

    AthauraCard(contentPadding = PaddingValues(16.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .background(soft, RoundedCornerShape(Radius.lg)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(phaseIcon(phase.phase)),
                        contentDescription = null,
                        tint = ink,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Eyebrow("Your phase · estimated")
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = phase.label,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Palette.ink()
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = phaseDescription(phase.phase),
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted(),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Day ${phase.dayInPhase} of ${phase.totalDays}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = ink
                )
                Text(
                    text = if (phase.daysLeft == 0) {
                        "Last day"
                    } else {
                        "ends ${phase.endsOn.format(PhaseDate)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.inkMuted()
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(soft)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(phase.progress.coerceIn(0f, 1f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(ink)
                )
            }
        }
    }
}

private val PhaseDate = DateTimeFormatter.ofPattern("d MMM")

private fun phaseIcon(phase: CyclePhase): Int = when (phase) {
    CyclePhase.Menstrual -> R.drawable.ic_droplet
    CyclePhase.Follicular -> R.drawable.ic_leaf
    CyclePhase.Ovulation -> R.drawable.ic_sun_light
    CyclePhase.Luteal -> R.drawable.ic_half_moon
}

private fun phaseSoftColor(phase: CyclePhase): androidx.compose.ui.graphics.Color = when (phase) {
    CyclePhase.Menstrual -> Palette.surfacePink()
    CyclePhase.Follicular -> Palette.sageSoft()
    CyclePhase.Ovulation -> Palette.amberSoft()
    CyclePhase.Luteal -> Palette.surfaceLavender()
}

private fun phaseInkColor(phase: CyclePhase): androidx.compose.ui.graphics.Color = when (phase) {
    CyclePhase.Menstrual -> Palette.roseInk()
    CyclePhase.Follicular -> Palette.sageInk()
    CyclePhase.Ovulation -> Palette.amberInk()
    CyclePhase.Luteal -> Palette.lavenderInk()
}

'''
s = s.replace(old, new, 1)

# description now takes the enum
d_start = s.index('private fun phaseDescription(phase: String)')
d_end = s.index('@Composable\nprivate fun TodayFeelings(')
desc_old = s[d_start:d_end]
desc_new = '''private fun phaseDescription(phase: CyclePhase): String = when (phase) {
    CyclePhase.Menstrual -> "Rest and warmth. Iron-rich food and gentle movement help."
    CyclePhase.Follicular -> "Energy may be rising. A lovely time to plan, create, and move."
    CyclePhase.Ovulation -> "Peak energy and confidence. Good days for big conversations."
    CyclePhase.Luteal -> "Slow down gently. Sleep, magnesium, and steady routines help."
}

'''
s = s.replace(desc_old, desc_new, 1)

# imports
s = s.replace('import com.athaura.app.core.animation.Motion',
              'import com.athaura.app.core.animation.Motion\nimport com.athaura.app.domain.usecase.CyclePhase\nimport com.athaura.app.domain.usecase.PhaseInfo', 1)
if 'import java.time.format.DateTimeFormatter' not in s:
    s = s.replace('import com.athaura.app.ui.theme.Palette',
                  'import com.athaura.app.domain.usecase.CyclePhase\nimport com.athaura.app.domain.usecase.PhaseInfo\nimport com.athaura.app.ui.theme.Palette\nimport java.time.format.DateTimeFormatter', 1)
if 'import androidx.compose.foundation.layout.height' in s and 'import androidx.compose.ui.draw.clip' not in s:
    s = s.replace('import androidx.compose.ui.Alignment', 'import androidx.compose.ui.Alignment\nimport androidx.compose.ui.draw.clip', 1)
if 'import androidx.compose.foundation.layout.fillMaxWidth' not in s:
    s = s.replace('import androidx.compose.foundation.layout.fillMaxSize',
                  'import androidx.compose.foundation.layout.fillMaxSize\nimport androidx.compose.foundation.layout.fillMaxWidth', 1)

io.open(p, 'w', encoding='utf-8').write(s)
print('phase card rewritten')
