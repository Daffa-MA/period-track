package com.athaura.app.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.athaura.app.ui.theme.Palette
import com.athaura.app.core.animation.Motion
import com.athaura.app.domain.usecase.CyclePhase
import com.athaura.app.domain.usecase.PhaseInfo
import com.athaura.app.core.components.StaggerIn
import com.athaura.app.core.components.AthauraCard
import com.athaura.app.core.components.CycleRing
import com.athaura.app.core.components.Eyebrow
import com.athaura.app.core.components.Pill
import com.athaura.app.core.components.PrimaryButton
import com.athaura.app.core.components.SectionHeader
import com.athaura.app.domain.model.CycleState
import com.athaura.app.domain.model.DailyTracking
import com.athaura.app.R
import com.athaura.app.ui.theme.CardBorder
import com.athaura.app.ui.theme.Lavender
import com.athaura.app.ui.theme.LavenderInk
import com.athaura.app.ui.theme.LavenderLight
import com.athaura.app.ui.theme.Plum
import com.athaura.app.ui.theme.PlumMuted
import com.athaura.app.ui.theme.Radius
import com.athaura.app.ui.theme.Rose
import com.athaura.app.ui.theme.RoseFaint
import com.athaura.app.ui.theme.RoseInk
import com.athaura.app.ui.theme.SageInk
import com.athaura.app.ui.theme.Spacing
import com.athaura.app.ui.theme.SurfaceLavender
import com.athaura.app.ui.theme.Butter
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onQuickLogClick: () -> Unit = {},
    onCalendarClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    if (uiState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Palette.roseInk())
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            verticalArrangement = Arrangement.spacedBy(Spacing.md + 2.dp),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                end = Spacing.lg,
                top = Spacing.md,
                bottom = Spacing.md
            )
        ) {
            item {
                StaggerIn(0) {
                    HomeHeader(
                        greeting = viewModel.getGreeting(),
                        onProfileClick = onProfileClick
                    )
                }
            }

            item {
                uiState.cycleState?.let { cycle ->
                    StaggerIn(1) { CycleHeroCard(cycleState = cycle, dayKnown = !uiState.needsCycleSetup) }
                }
            }

            item {
                StaggerIn(2) {
                    PrimaryButton(
                        text = "Log period",
                        onClick = onQuickLogClick,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_plus),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            item {
                if (uiState.needsCycleSetup) {
                    StaggerIn(3) { CycleSetupPrompt(onClick = onProfileClick) }
                }
            }

            item {
                uiState.cycleState?.let { cycle ->
                    // A phase is meaningless without a start date; the setup card above says why.
                    if (!uiState.needsCycleSetup) {
                        StaggerIn(4) { PhaseCard(phase = cycle.phase) }
                    }
                }
            }

            item {
                StaggerIn(5) {
                    WeekStrip(
                        trackedDates = uiState.trackedDates,
                        onDayClick = { onQuickLogClick() }
                    )
                }
            }

            item {
                StaggerIn(6) {
                    TodayFeelings(
                        tracking = uiState.todayTracking,
                        onOpenLog = onQuickLogClick
                    )
                }
            }

            item {
                if (uiState.dailyTip.isNotEmpty()) {
                    StaggerIn(7) { TipRow(tip = uiState.dailyTip) }
                }
            }

            item {
                StaggerIn(8) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Text(
                            text = "Predictions are estimates based on your logged cycles, not medical advice.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Palette.inkMuted()
                        )
                        Spacer(modifier = Modifier.height(Spacing.xs))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(greeting: String, onProfileClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Eyebrow(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d")))
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Palette.lavenderLight())
                .clickable(
                    onClickLabel = "Open profile settings",
                    onClick = onProfileClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_leaf),
                contentDescription = "Profile and settings",
                tint = Palette.lavenderInk(),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun CycleHeroCard(cycleState: CycleState, dayKnown: Boolean = true) {
    AthauraCard(contentPadding = PaddingValues(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Pill(
                    text = "Current cycle",
                    container = Palette.roseFaint(),
                    content = Palette.roseInk(),
                    leading = {
                        Icon(
                            painter = painterResource(R.drawable.ic_droplet),
                            contentDescription = null,
                            tint = Palette.roseInk(),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "DAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = Palette.inkMuted(),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        // Without a start date there is no cycle day. Showing a number here
                        // would be invented data dressed up as fact.
                        text = if (dayKnown) cycleState.currentCycleDay.toString() else "–",
                        style = MaterialTheme.typography.displayMedium,
                        color = Palette.ink()
                    )
                }
                Text(
                    text = if (dayKnown) {
                        "of your typical ${cycleState.cycleLength}-day cycle"
                    } else {
                        "Set your last period to see your cycle day"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Rose, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Next period",
                            style = MaterialTheme.typography.labelMedium,
                            color = Palette.ink()
                        )
                        Text(
                            text = if (dayKnown) {
                                "Estimated " + cycleState.nextPeriodDate.format(
                                    DateTimeFormatter.ofPattern("MMM d")
                                )
                            } else {
                                "Not set yet"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Palette.inkMuted()
                        )
                    }
                }
            }

            CycleRing(
                progress = cycleState.cycleProgress,
                size = 108.dp,
                strokeWidth = 8.dp
            )
        }
    }
}

@Composable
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

@Composable
private fun phaseSoftColor(phase: CyclePhase): androidx.compose.ui.graphics.Color = when (phase) {
    CyclePhase.Menstrual -> Palette.surfacePink()
    CyclePhase.Follicular -> Palette.sageSoft()
    CyclePhase.Ovulation -> Palette.amberSoft()
    CyclePhase.Luteal -> Palette.surfaceLavender()
}

@Composable
private fun phaseInkColor(phase: CyclePhase): androidx.compose.ui.graphics.Color = when (phase) {
    CyclePhase.Menstrual -> Palette.roseInk()
    CyclePhase.Follicular -> Palette.sageInk()
    CyclePhase.Ovulation -> Palette.amberInk()
    CyclePhase.Luteal -> Palette.lavenderInk()
}

@Composable
private fun CycleSetupPrompt(onClick: () -> Unit) {
    AthauraCard(
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(Palette.roseFaint(), RoundedCornerShape(Radius.md)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_calendar),
                    contentDescription = null,
                    tint = Palette.roseInk(),
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Set your last period",
                    style = MaterialTheme.typography.titleSmall,
                    color = Palette.ink()
                )
                Text(
                    text = "Predictions stay off until you add it. Nothing here is guessed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_nav_arrow_right),
                contentDescription = null,
                tint = Palette.inkMuted(),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private fun phaseDescription(phase: CyclePhase): String = when (phase) {
    CyclePhase.Menstrual -> "Rest and warmth. Iron-rich food and gentle movement help."
    CyclePhase.Follicular -> "Energy may be rising. A lovely time to plan, create, and move."
    CyclePhase.Ovulation -> "Peak energy and confidence. Good days for big conversations."
    CyclePhase.Luteal -> "Slow down gently. Sleep, magnesium, and steady routines help."
}

@Composable
private fun TodayFeelings(
    tracking: DailyTracking?,
    onOpenLog: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(
            title = "How are you feeling?",
            eyebrow = "Today",
            trailing = {
                TextButton(onClick = onOpenLog) {
                    Text(
                        text = "Add details",
                        style = MaterialTheme.typography.labelMedium,
                        color = Palette.roseInk()
                    )
                }
            }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            FeelingChip("Calm", R.drawable.ic_leaf, Palette.lavenderLight(), Palette.lavenderInk(), selected = tracking?.mood == "Calm", onClick = onOpenLog)
            FeelingChip("Energetic", R.drawable.ic_sparks, Palette.butter(), Palette.sageInk(), selected = tracking?.mood == "Happy", onClick = onOpenLog)
            FeelingChip("Tender", R.drawable.ic_heart, Palette.roseFaint(), Palette.roseInk(), selected = tracking?.mood == "Sad", onClick = onOpenLog)
            FeelingChip("Tired", R.drawable.ic_half_moon, Palette.sageSoft(), Palette.sageInk(), selected = tracking?.mood == "Fatigued", onClick = onOpenLog)
        }
    }
}


@Composable
private fun WeekStrip(trackedDates: Set<java.time.LocalDate>, onDayClick: () -> Unit) {
    val today = LocalDate.now()
    val startOfWeek = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val days = (0L..6L).map { startOfWeek.plusDays(it) }
    val loggedThisWeek = days.count { it in trackedDates }

    AthauraCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Eyebrow("This week")
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$loggedThisWeek of 7 days logged",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted()
                    )
                }
                TextButton(onClick = onDayClick) {
                    Text(
                        text = "Log",
                        style = MaterialTheme.typography.labelMedium,
                        color = Palette.roseInk()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEach { day ->
                    DayDot(
                        day = day,
                        isLogged = day in trackedDates,
                        isToday = day == today
                    )
                }
            }
        }
    }
}

@Composable
private fun DayDot(day: LocalDate, isLogged: Boolean, isToday: Boolean) {
    val fill by androidx.compose.animation.animateColorAsState(
        targetValue = if (isLogged) Palette.roseSolid() else Palette.roseFaint().copy(alpha = 0.5f),
        animationSpec = androidx.compose.animation.core.tween(Motion.ChipMs, easing = Motion.Easing),
        label = "weekDotFill"
    )
    val textColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (isLogged) Palette.onRoseSolid() else Palette.inkMuted(),
        animationSpec = androidx.compose.animation.core.tween(Motion.ChipMs, easing = Motion.Easing),
        label = "weekDotText"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = day.dayOfWeek.name.take(1),
            style = MaterialTheme.typography.labelSmall,
            color = if (isToday) Palette.ink() else Palette.inkMuted()
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (isLogged) Rose else Palette.roseFaint().copy(alpha = 0.5f))
                .then(
                    if (isToday) Modifier.border(2.dp, Palette.ink(), CircleShape) else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = textColor
            )
        }
    }
}

@Composable
private fun FeelingChip(
    label: String,
    @DrawableRes iconRes: Int,
    iconBackground: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(80.dp)
            .background(
                if (selected) Palette.surfaceLavender() else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = if (selected) Lavender else Palette.cardBorder(),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(vertical = 9.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(iconBackground, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Palette.ink() else Palette.inkMuted()
        )
    }
}

@Composable
private fun TipRow(tip: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Palette.roseFaint(), RoundedCornerShape(Radius.sm))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_light_bulb),
            contentDescription = null,
            tint = Palette.roseInk(),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = tip,
            style = MaterialTheme.typography.bodySmall,
            color = Palette.ink()
        )
    }
}
