package com.athaura.app.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.athaura.app.R
import com.athaura.app.core.animation.Motion
import com.athaura.app.core.components.PrimaryButton
import com.athaura.app.data.local.LocalProfileStore
import com.athaura.app.data.local.OnboardingState
import com.athaura.app.domain.usecase.CyclePhaseCalculator
import com.athaura.app.ui.theme.Palette
import com.athaura.app.ui.theme.Radius
import com.athaura.app.ui.theme.Spacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Two quick questions before the tracker opens, because every prediction depends on them.
 * Skippable: an app that blocks the user behind a date field is worse than an honest prompt.
 */
@Composable
fun OnboardingFlow() {
    // rememberSaveable, not remember: a rotation used to throw the user back to step 1
    // and silently drop the date they had just picked.
    var step by rememberSaveable { mutableIntStateOf(0) }
    var lastPeriodEpoch by rememberSaveable { mutableStateOf<Long?>(null) }
    var cycleLength by rememberSaveable { mutableIntStateOf(28) }
    var periodDuration by rememberSaveable { mutableIntStateOf(5) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val lastPeriod = lastPeriodEpoch?.let(LocalDate::ofEpochDay)

    BackHandler(enabled = step > 0) { step -= 1 }

    if (showPicker) {
        LastPeriodPickerDialog(
            initial = lastPeriod,
            onDismiss = { showPicker = false },
            onPick = {
                lastPeriodEpoch = it.toEpochDay()
                showPicker = false
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.xl)
        ) {
            Spacer(Modifier.height(Spacing.lg))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepDots(current = step, total = 2)
                Text(
                    text = "Skip for now",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.inkMuted(),
                    modifier = Modifier.clickable {
                        OnboardingState.setSkipped(true)
                    }
                )
            }

            Spacer(Modifier.height(Spacing.xxl))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(Motion.DetailMs)) + slideInHorizontally(tween(Motion.DetailMs)) { it / 10 * dir })
                        .togetherWith(
                            fadeOut(tween(Motion.TabMs)) +
                                slideOutHorizontally(tween(Motion.DetailMs)) { -it / 10 * dir }
                        )
                },
                label = "onboardingSteps"
            ) { current ->
                if (current == 0) {
                    StepWhen(lastPeriod = lastPeriod, onPickDate = { showPicker = true })
                } else {
                    StepRhythm(
                        lastPeriod = lastPeriod,
                        cycleLength = cycleLength,
                        periodDuration = periodDuration,
                        onCycleChange = { cycleLength = it },
                        onPeriodChange = { periodDuration = it }
                    )
                }
            }

            Spacer(Modifier.height(Spacing.xxl))

            PrimaryButton(
                text = if (step == 0) "Continue" else "Start tracking",
                onClick = {
                    if (step == 0) {
                        if (lastPeriod != null) step = 1
                    } else {
                        val start = lastPeriod
                        if (start != null) {
                            LocalProfileStore.setLastPeriodStart(start)
                        }
                        LocalProfileStore.setCycleLength(cycleLength)
                        LocalProfileStore.setPeriodDuration(periodDuration)
                    }
                },
                enabled = step == 1 || lastPeriod != null
            )
            Spacer(Modifier.height(Spacing.lg))
            Text(
                text = if (step == 0) {
                    "Everything is estimated from this date, so it is worth getting right. You can change it later in Settings."
                } else {
                    "Not sure? Leave the defaults. You can edit both in Settings."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
            Spacer(Modifier.height(Spacing.xxl))
        }
    }
}

@Composable
private fun StepDots(current: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .size(width = if (index == current) 22.dp else 8.dp, height = 8.dp)
                    .background(
                        if (index == current) Palette.roseInk() else Palette.cardBorder(),
                        CircleShape
                    )
            )
        }
    }
}

@Composable
private fun StepWhen(lastPeriod: LocalDate?, onPickDate: () -> Unit) {
    Column {
        Text(
            text = "Let's set your baseline",
            style = MaterialTheme.typography.headlineMedium,
            color = Palette.ink()
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = "When did your last period start? The first day counts, even if it was light.",
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.inkMuted()
        )
        Spacer(Modifier.height(Spacing.xl))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Palette.roseFaint(), RoundedCornerShape(Radius.lg))
                .clickable(onClick = onPickDate)
                .padding(Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape),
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
                    text = "First day of last period",
                    style = MaterialTheme.typography.labelMedium,
                    color = Palette.inkMuted()
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = lastPeriod?.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy"))
                        ?: "Tap to choose a date",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (lastPeriod == null) Palette.inkSoft() else Palette.ink()
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_nav_arrow_right),
                contentDescription = null,
                tint = Palette.inkMuted(),
                modifier = Modifier.size(16.dp)
            )
        }

        if (lastPeriod != null) {
            Spacer(Modifier.height(Spacing.md))
            val daysAgo = ChronoUnit.DAYS.between(lastPeriod, LocalDate.now()).toInt()
            Text(
                text = if (daysAgo == 0) "That was today — cycle day 1." else "$daysAgo days ago.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.sageInk()
            )
        }
    }
}

@Composable
private fun StepRhythm(
    lastPeriod: LocalDate?,
    cycleLength: Int,
    periodDuration: Int,
    onCycleChange: (Int) -> Unit,
    onPeriodChange: (Int) -> Unit
) {
    Column {
        Text(
            text = "Your usual rhythm",
            style = MaterialTheme.typography.headlineMedium,
            color = Palette.ink()
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = "Rough numbers are fine. Athaura keeps learning as you log.",
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.inkMuted()
        )
        Spacer(Modifier.height(Spacing.xl))

        StepperRow(
            title = "Cycle length",
            helper = "First day to the day before the next one",
            value = cycleLength,
            suffix = "days",
            onChange = onCycleChange,
            range = 21..40
        )
        Spacer(Modifier.height(Spacing.md))
        StepperRow(
            title = "Period length",
            helper = "How many days you usually bleed",
            value = periodDuration,
            suffix = "days",
            onChange = onPeriodChange,
            range = 1..10
        )

        Spacer(Modifier.height(Spacing.lg))
        if (lastPeriod != null) {
            val ovulation = CyclePhaseCalculator.ovulationDay(cycleLength)
            val nextStart = lastPeriod.plusDays(cycleLength.toLong())
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Palette.surfaceLavender(), RoundedCornerShape(Radius.md))
                    .padding(Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_sparks),
                    contentDescription = null,
                    tint = Palette.lavenderInk(),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Estimated next period: ${nextStart.format(DateTimeFormatter.ofPattern("d MMM"))}. " +
                        "Ovulation around ${lastPeriod.plusDays(ovulation.toLong()).format(DateTimeFormatter.ofPattern("d MMM"))}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.lavenderInk()
                )
            }
        }
    }
}

@Composable
private fun StepperRow(
    title: String,
    helper: String,
    value: Int,
    suffix: String,
    onChange: (Int) -> Unit,
    range: IntRange
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(Radius.md))
            .padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = Palette.ink())
            Text(text = helper, style = MaterialTheme.typography.bodySmall, color = Palette.inkMuted())
        }
        StepButton(
            icon = R.drawable.ic_minus,
            description = "Decrease $title",
            enabled = value > range.first,
            onClick = { onChange((value - 1).coerceIn(range)) }
        )
        Text(
            text = "$value $suffix",
            style = MaterialTheme.typography.titleSmall,
            color = Palette.ink(),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        StepButton(
            icon = R.drawable.ic_plus,
            description = "Increase $title",
            enabled = value < range.last,
            onClick = { onChange((value + 1).coerceIn(range)) }
        )
    }
}

@Composable
private fun StepButton(
    icon: Int,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .background(
                if (enabled) Palette.roseFaint() else Color.Transparent,
                CircleShape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = if (enabled) Palette.roseInk() else Palette.cardBorder(),
            modifier = Modifier.size(15.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LastPeriodPickerDialog(
    initial: LocalDate?,
    onDismiss: () -> Unit,
    onPick: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: today).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis <= today.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()

            override fun isSelectableYear(year: Int): Boolean = year <= today.year
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = state.selectedDateMillis
                if (millis != null) {
                    onPick(LocalDate.ofEpochDay(millis / 86_400_000L))
                } else {
                    onDismiss()
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(state = state, title = { Text("First day of your last period") })
    }
}
