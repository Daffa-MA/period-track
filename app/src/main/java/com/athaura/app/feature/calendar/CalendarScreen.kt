package com.athaura.app.feature.calendar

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.athaura.app.R
import androidx.compose.animation.togetherWith
import com.athaura.app.core.animation.Motion
import com.athaura.app.core.components.AthauraCard
import com.athaura.app.core.components.Eyebrow
import com.athaura.app.domain.usecase.CalendarDayState
import com.athaura.app.ui.theme.Palette
import com.athaura.app.ui.theme.Spacing
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = viewModel(),
    onDateSelected: (LocalDate) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val monthLabel = uiState.currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    val weekDays = listOf("S", "M", "T", "W", "T", "F", "S")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            top = Spacing.md,
            bottom = Spacing.xxl
        )
    ) {
        item {
            CalendarHeader(onAddLog = { onDateSelected(LocalDate.now()) })
        }

        // With no baseline the summary card disappears, which left a bare grid with a legend but
        // no explanation of why nothing is coloured.
        if (uiState.cycleState == null) {
            item { NoBaselineHint() }
        }

        item {
            uiState.cycleState?.let { cycle ->
                TodaySummaryCard(
                    cycleState = cycle,
                    needsCycleSetup = uiState.needsCycleSetup,
                    onLogToday = { onDateSelected(LocalDate.now()) }
                )
            }
        }

        item {
            CalendarCard(
                month = uiState.currentMonth,
                days = uiState.days,
                weekDays = weekDays,
                onPrevious = { viewModel.previousMonth() },
                onNext = { viewModel.nextMonth() },
                onToday = { viewModel.jumpToToday() },
                onDateSelected = { date ->
                    viewModel.selectDate(date)
                    onDateSelected(date)
                }
            )
        }

        item {
            MonthSummaryCard(
                monthLabel = monthLabel,
                logged = uiState.loggedThisMonth,
                periodDays = uiState.periodDaysLogged,
                ovulation = uiState.ovulationDate,
                fertileStart = uiState.fertileStart,
                fertileEnd = uiState.fertileEnd
            )
        }
    }
}

@Composable
private fun CalendarHeader(onAddLog: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Eyebrow("Your cycle")
            Text(
                text = "Calendar",
                style = MaterialTheme.typography.headlineSmall,
                color = Palette.ink()
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Palette.roseFaint())
                .clickable(onClickLabel = "Log today", onClick = onAddLog),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_plus),
                contentDescription = "Log today",
                tint = Palette.roseInk(),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun TodaySummaryCard(
    cycleState: com.athaura.app.domain.model.CycleState,
    needsCycleSetup: Boolean,
    onLogToday: () -> Unit
) {
    val daysToPeriod = ChronoUnit.DAYS.between(LocalDate.now(), cycleState.nextPeriodDate).toInt()
    val periodText = when {
        daysToPeriod > 1 -> "in $daysToPeriod days"
        daysToPeriod == 1 -> "tomorrow"
        daysToPeriod == 0 -> "today"
        else -> "${-daysToPeriod} days late"
    }

    AthauraCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Eyebrow("Next period")
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (needsCycleSetup) {
                        "Set your last period"
                    } else {
                        cycleState.nextPeriodDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d"))
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.ink()
                )
                Text(
                    // Dates below are predictions; without a start date they would be invented.
                    text = if (needsCycleSetup) {
                        "Predictions need a start date"
                    } else {
                        "$periodText · day ${cycleState.currentCycleDay} of cycle"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Palette.surfacePink())
                    .clickable(onClickLabel = "Log today", onClick = onLogToday)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Log",
                    style = MaterialTheme.typography.labelMedium,
                    color = Palette.roseInk()
                )
            }
        }
    }
}

@Composable
private fun CalendarCard(
    month: YearMonth,
    isCurrentMonth: Boolean = month == YearMonth.now(),
    days: List<CalendarDayState>,
    weekDays: List<String>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onDateSelected: (LocalDate) -> Unit
) {
    val monthLabel = month.format(DateTimeFormatter.ofPattern("MMMM yyyy"))

    AthauraCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonthArrow(drawable = R.drawable.ic_nav_arrow_left, label = "Previous month", onClick = onPrevious)
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.ink(),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                MonthArrow(drawable = R.drawable.ic_nav_arrow_right, label = "Next month", onClick = onNext)
            }

            if (!isCurrentMonth) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(Palette.roseFaint())
                        .clickable(onClickLabel = "Back to this month", onClick = onToday)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Back to this month",
                        style = MaterialTheme.typography.labelSmall,
                        color = Palette.roseInk()
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                weekDays.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f),
                        color = Palette.inkMuted(),
                        textAlign = TextAlign.Center
                    )
                }
            }

            androidx.compose.animation.AnimatedContent(
                targetState = month,
                transitionSpec = {
                    val forward = targetState.isAfter(initialState)
                    val offset = { full: Int -> if (forward) full / 8 else -full / 8 }
                    (androidx.compose.animation.slideInHorizontally(
                        animationSpec = androidx.compose.animation.core.tween(Motion.TabMs, easing = Motion.Easing),
                        initialOffsetX = { offset(it) }
                    ) + androidx.compose.animation.fadeIn(
                        animationSpec = androidx.compose.animation.core.tween(Motion.TabMs, easing = Motion.Easing)
                    )).togetherWith(
                        androidx.compose.animation.slideOutHorizontally(
                            animationSpec = androidx.compose.animation.core.tween(Motion.TabMs, easing = Motion.Easing),
                            targetOffsetX = { -offset(it) }
                        ) + androidx.compose.animation.fadeOut(
                            animationSpec = androidx.compose.animation.core.tween(Motion.TabMs, easing = Motion.Easing)
                        )
                    )
                },
                label = "calendarMonth"
            ) { animatedMonth ->
                // Keyed on the animated month so entering and leaving content keep their own grid
                // identity during the slide, instead of sharing one.
                val gridDays = androidx.compose.runtime.remember(animatedMonth) { days }
                gridDays.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            if (day.dayOfMonth > 0) {
                                CalendarDayCell(
                                    dayState = day,
                                    onClick = { onDateSelected(day.date) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        repeat(7 - week.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Palette.hairline())
            )

            LegendGrid()
        }
    }
}

@Composable
private fun MonthArrow(
    drawable: Int,
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(drawable),
            contentDescription = label,
            tint = Palette.roseInk(),
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Legend sits inside the same card as the grid so colours are always explained in place. */
@Composable
private fun LegendGrid() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem("Logged flow", fill = Palette.roseSolid(), modifier = Modifier.weight(1f))
            LegendItem("Predicted", fill = Palette.roseFaint(), outlined = true, modifier = Modifier.weight(1f))
            LegendItem("Fertile", fill = Palette.sageSoft(), modifier = Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem("Ovulation", fill = Palette.surfaceLavender(), modifier = Modifier.weight(1f))
            LegendItem(
                label = "Today ring",
                fill = Palette.surfacePink(),
                ring = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.weight(1f))
        }
        Text(
            text = "Solid rose = logged flow · dot = any saved entry",
            style = MaterialTheme.typography.labelSmall,
            color = Palette.inkMuted()
        )
    }
}

@Composable
private fun LegendItem(
    label: String,
    fill: Color,
    modifier: Modifier = Modifier,
    outlined: Boolean = false,
    ring: Boolean = false,
    dotOnly: Boolean = false
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val swatch = Modifier
            .size(if (dotOnly) 6.dp else 11.dp)
            .clip(CircleShape)
            .then(
                when {
                    ring -> Modifier
                        .background(fill)
                        .border(2.dp, Palette.ink(), CircleShape)
                    outlined -> Modifier
                        .background(fill)
                        .border(1.dp, Palette.roseLight(), CircleShape)
                    else -> Modifier.background(fill)
                }
            )
        Box(modifier = swatch)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Palette.inkMuted(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CalendarDayCell(
    dayState: CalendarDayState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isToday = dayState.isToday

    var circleModifier = Modifier.size(38.dp)

    circleModifier = when {
        dayState.isPeriodDay -> circleModifier.background(Palette.roseSolid(), CircleShape)
        dayState.isOvulationDay -> circleModifier
            .background(Palette.surfaceLavender(), CircleShape)
            .border(1.dp, Palette.lavenderInk().copy(alpha = 0.35f), CircleShape)
        dayState.isFertileDay -> circleModifier.background(Palette.sageSoft(), CircleShape)
        dayState.isPredictedPeriodDay -> circleModifier
            .background(Palette.roseFaint(), CircleShape)
            .border(1.dp, Palette.roseLight(), CircleShape)
        else -> circleModifier
    }

    if (isToday) {
        circleModifier = circleModifier.border(2.dp, Palette.ink(), CircleShape)
    }

    val textColor = when {
        dayState.isPeriodDay -> Palette.onRoseSolid()
        dayState.isOvulationDay -> Palette.lavenderInk()
        dayState.isFertileDay -> Palette.sageInk()
        dayState.isPredictedPeriodDay -> Palette.roseInk()
        else -> Palette.ink()
    }

    Box(
        modifier = modifier
            .height(44.dp)
            .clickable(onClickLabel = "Open ${dayState.date}", onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = circleModifier, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = dayState.dayOfMonth.toString(),
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    fontSize = 12.sp
                )
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(3.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !dayState.hasTracking -> Color.Transparent
                                dayState.isPeriodDay -> Palette.onRoseSolid()
                                else -> Palette.roseInk()
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun MonthSummaryCard(
    monthLabel: String,
    logged: Int,
    periodDays: Int,
    ovulation: LocalDate?,
    fertileStart: LocalDate?,
    fertileEnd: LocalDate?
) {
    AthauraCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = monthLabel.substringBefore(" "),
                style = MaterialTheme.typography.titleSmall,
                color = Palette.ink()
            )
            SummaryRow("Days logged", daysText(logged, "None yet"))
            SummaryRow("Period days", daysText(periodDays, "None logged"))
            SummaryRow(
                "Fertile window",
                if (fertileStart != null && fertileEnd != null) {
                    "${fertileStart.format(DateTimeFormatter.ofPattern("MMM d"))} – " +
                        fertileEnd.format(DateTimeFormatter.ofPattern("MMM d"))
                } else {
                    "No data"
                }
            )
            SummaryRow(
                "Ovulation",
                ovulation?.format(DateTimeFormatter.ofPattern("MMM d")) ?: "No data"
            )
            Text(
                text = "Predictions shift as you log. Ovulation dates are estimates.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
        }
    }
}

@Composable
private fun daysText(count: Int, empty: String): String = when (count) {
    0 -> empty
    1 -> "1 day"
    else -> "$count days"
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Palette.inkMuted())
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = Palette.ink()
        )
    }
}

/** Explains an uncoloured calendar instead of letting the legend imply missing data. */
@Composable
private fun NoBaselineHint() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Palette.roseFaint(), RoundedCornerShape(com.athaura.app.ui.theme.Radius.lg))
            .padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(com.athaura.app.R.drawable.ic_droplet),
            contentDescription = null,
            tint = Palette.roseInk(),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "Log a period day, or add your last period in Settings, to see predictions here.",
            style = MaterialTheme.typography.bodySmall,
            color = Palette.ink()
        )
    }
}
