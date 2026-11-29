package com.athaura.app.feature.insights

import androidx.compose.foundation.background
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.athaura.app.ui.theme.Palette
import com.athaura.app.R
import com.athaura.app.core.animation.Motion
import com.athaura.app.core.components.AthauraCard
import com.athaura.app.core.components.Eyebrow
import com.athaura.app.core.components.PrimaryButton
import com.athaura.app.core.components.SecondaryButton
import com.athaura.app.core.components.SectionHeader
import com.athaura.app.ui.theme.Butter
import com.athaura.app.ui.theme.CardBorder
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
import com.athaura.app.ui.theme.SurfacePink

@Composable
fun InsightsScreen(
    viewModel: InsightsViewModel = viewModel(),
    onOpenLog: () -> Unit = {},
    onOpenPlus: () -> Unit = {},
    onOpenEducation: () -> Unit = {}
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
        return
    }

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
        item { InsightsHeader(uiState = uiState) }

        if (!uiState.hasData) {
            item { EmptyInsightsCard(onOpenLog = onOpenLog) }
            item { CycleSettingsCard(uiState = uiState) }
        } else {
            item {
                StatGrid(uiState = uiState)
            }

            if (!uiState.isPlus) {
                item {
                    LockedPlusCard(
                        prediction = uiState.prediction,
                        onOpenPlus = onOpenPlus
                    )
                }
            } else {
                uiState.prediction?.let { prediction ->
                    item { PredictionCard(prediction = prediction) }
                }

                item { SectionHeader("Your patterns") }
                item {
                    PatternsSection(
                        patterns = uiState.patterns,
                        pmsWindow = uiState.pmsWindow,
                        trends = uiState.trends,
                        cyclesKnown = uiState.cyclesKnown
                    )
                }
            }

            item { SectionHeader("Patterns") }

            item { MoodPatternCard(uiState = uiState) }

            item { SymptomPatternCard(uiState = uiState) }

            item { SectionHeader("Your baseline") }

            item { CycleSettingsCard(uiState = uiState) }
        }

        item { SectionHeader("Learn") }

        item { LearnCard(onOpenEducation = onOpenEducation) }

        item {
            Text(
                text = "Insights are calculated only from days you logged on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
        }
    }
}

@Composable
private fun LearnCard(onOpenEducation: () -> Unit) {
    AthauraCard(onClick = onOpenEducation) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Palette.surfaceLavender(), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_notes),
                    contentDescription = null,
                    tint = Palette.lavenderInk(),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Read about your cycle",
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.ink()
                )
                Text(
                    text = "${com.athaura.app.data.education.Articles.all.size} short articles: phases, pain, PMS, iron, when to ask a clinician.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_nav_arrow_right),
                contentDescription = "Open library",
                tint = Palette.inkMuted(),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun InsightsHeader(uiState: InsightsUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Eyebrow("Patterns")
        Text(
            text = "Your cycle insights",
            style = MaterialTheme.typography.headlineSmall,
            color = Palette.ink()
        )
        Text(
            text = if (uiState.hasData) {
                val days = uiState.loggedDays
                "Based on $days logged ${if (days == 1) "day" else "days"} on this device."
            } else {
                "Numbers appear once you start logging."
            },
            style = MaterialTheme.typography.bodySmall,
            color = Palette.inkMuted()
        )
    }
}

@Composable
private fun EmptyInsightsCard(onOpenLog: () -> Unit) {
    AthauraCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(Palette.surfaceLavender(), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_graph_up),
                    contentDescription = null,
                    tint = Palette.lavenderInk(),
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = "Nothing to analyse yet",
                style = MaterialTheme.typography.titleMedium,
                color = Palette.ink()
            )
            Text(
                text = "Log a few days — mood, flow, energy — and this screen fills itself in. " +
                    "No sample numbers, only your data.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            PrimaryButton(
                text = "Log your day",
                onClick = onOpenLog,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = null,
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }
    }
}

/**
 * What a free user sees instead of the analysis. No blurred numbers and no fake values: it says what
 * is behind the lock, how much history is ready, and what Plus costs.
 */
@Composable
private fun LockedPlusCard(
    prediction: com.athaura.app.domain.insights.CyclePrediction?,
    onOpenPlus: () -> Unit
) {
    AthauraCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Analysis with Plus",
                    style = MaterialTheme.typography.titleSmall,
                    color = Palette.ink()
                )
                Text(
                    text = "Rp 19.000 / month",
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.roseInk()
                )
            }
            Text(
                text = "Cycle length as a range, symptoms that repeat in the same phase, and your " +
                    "own pre-period window — with the counts behind each one.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
            Text(
                text = when (val used = prediction?.cyclesUsed ?: 0) {
                    0 -> "You have no completed cycles yet. Logging two periods is what starts this."
                    1 -> "You have 1 completed cycle ready. Three make the patterns reliable."
                    else -> "You already have $used completed cycles — the analysis is ready to show."
                },
                style = MaterialTheme.typography.labelSmall,
                color = Palette.inkSoft()
            )
            SecondaryButton(
                text = "See what Plus adds",
                onClick = onOpenPlus,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Your entries, calendar, reminders and CSV export stay free.",
                style = MaterialTheme.typography.labelSmall,
                color = Palette.inkSoft()
            )
        }
    }
}

/**
 * The estimate the app would use, shown with its spread and how much history it came from.
 * A single number would read as certainty, which a prediction never is.
 */
@Composable
private fun PredictionCard(prediction: com.athaura.app.domain.insights.CyclePrediction) {
    val (confidenceLabel, confidenceColor) = when (prediction.confidence) {
        com.athaura.app.domain.insights.Confidence.High -> "high confidence" to Palette.sageInk()
        com.athaura.app.domain.insights.Confidence.Medium -> "medium confidence" to Palette.roseInk()
        com.athaura.app.domain.insights.Confidence.Low -> "low confidence" to Palette.inkMuted()
    }
    val sourceNote = when (prediction.source) {
        com.athaura.app.domain.insights.PredictionSource.Adaptive ->
            "Weighted towards your most recent cycles."
        com.athaura.app.domain.insights.PredictionSource.SimpleAverage ->
            "A plain average of your cycles — it predicted your recent cycles better."
        com.athaura.app.domain.insights.PredictionSource.Profile ->
            "Not enough completed cycles yet, so this is the length you set."
    }

    AthauraCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Next cycle length",
                    style = MaterialTheme.typography.titleSmall,
                    color = Palette.ink()
                )
                Text(
                    text = confidenceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = confidenceColor
                )
            }

            if (prediction.rangeLow == prediction.rangeHigh) {
                Text(
                    text = "${prediction.lengthDays} days",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Palette.roseInk()
                )
            } else {
                Text(
                    text = "${prediction.rangeLow}–${prediction.rangeHigh} days",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Palette.roseInk()
                )
                Text(
                    text = "Most likely ${prediction.lengthDays} days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }

            Text(
                text = sourceNote,
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )

            Text(
                text = when (prediction.cyclesUsed) {
                    0 -> "Log two full periods and this starts learning your rhythm."
                    1 -> "From 1 completed cycle. Two more make it steadier."
                    else -> "From ${prediction.cyclesUsed} completed ${if (prediction.cyclesUsed == 1) "cycle" else "cycles"}."
                },
                style = MaterialTheme.typography.labelSmall,
                color = Palette.inkSoft()
            )
        }
    }
}

/**
 * Every line here states its own evidence. A pattern card that says only "you get cramps in the
 * luteal phase" is a guess with a nice font; the counts are what make it checkable.
 */
@Composable
private fun PatternsSection(
    patterns: List<com.athaura.app.domain.insights.SymptomPattern>,
    pmsWindow: com.athaura.app.domain.insights.PmsWindow?,
    trends: List<com.athaura.app.domain.insights.CycleDayTrend>,
    cyclesKnown: Int
) {
    if (patterns.isEmpty() && pmsWindow == null && trends.isEmpty()) {
        AthauraCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "No pattern yet — and that is a real answer.",
                    style = MaterialTheme.typography.titleSmall,
                    color = Palette.ink()
                )
                Text(
                    text = if (cyclesKnown < 3) {
                        "Patterns need at least 3 completed cycles. You have $cyclesKnown so far."
                    } else {
                        "Your logged days do not separate into phases clearly enough to claim one. " +
                            "Keep logging and this stays honest rather than guessing."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        patterns.take(3).forEach { pattern ->
            AthauraCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${pattern.symptom} in your ${pattern.phase.label.lowercase()} phase",
                        style = MaterialTheme.typography.titleSmall,
                        color = Palette.ink()
                    )
                    Text(
                        text = "${pattern.insideOccurrences} of ${pattern.insideDays} days in this phase, " +
                            "against ${pattern.outsideOccurrences} of ${pattern.outsideDays} days elsewhere.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted()
                    )
                    Text(
                        text = "Chance of this being coincidence: " +
                            "${(pattern.pValue * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Palette.inkSoft()
                    )
                }
            }
        }

        pmsWindow?.let { window ->
            AthauraCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = window.symptom?.let { "$it builds up before your period" }
                            ?: "Symptoms build up before your period",
                        style = MaterialTheme.typography.titleSmall,
                        color = Palette.ink()
                    )
                    Text(
                        text = "Most common ${-window.fromOffset}–${-window.toOffset} days before, " +
                            "across ${window.cyclesUsed} cycles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted()
                    )
                }
            }
        }

        trends.firstOrNull()?.let { trend ->
            AthauraCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val rising = trend.slopePerDay > 0
                    Text(
                        text = if (trend.metric == "energy") {
                            if (rising) "Energy climbs through your cycle" else "Energy dips through your cycle"
                        } else {
                            if (rising) "Pain builds through your cycle" else "Pain eases through your cycle"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = Palette.ink()
                    )
                    Text(
                        text = "From ${trend.daysUsed} logged days. Steady direction, " +
                            "${(kotlin.math.abs(trend.correlation) * 100).toInt()}% consistent.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted()
                    )
                }
            }
        }
    }
}

@Composable
private fun StatGrid(uiState: InsightsUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                label = "Days logged",
                value = uiState.loggedDays.toString(),
                accent = Palette.surfacePink(),
                valueColor = Palette.roseInk(),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = "Flow days",
                value = uiState.periodDays.toString(),
                accent = Palette.roseFaint(),
                valueColor = Palette.roseInk(),
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                label = "Avg energy",
                value = uiState.averageEnergy?.let { formatOneDecimal(it) } ?: "—",
                suffix = if (uiState.averageEnergy != null) " / 5" else null,
                accent = Palette.surfaceLavender(),
                valueColor = Palette.lavenderInk(),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = "Avg pain",
                value = uiState.averagePain?.let { formatOneDecimal(it) } ?: "—",
                suffix = if (uiState.averagePain != null) " / 10" else null,
                accent = Palette.butter(),
                valueColor = Palette.sageInk(),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    accent: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val numeric = value.toFloatOrNull()
    val animated by androidx.compose.animation.core.animateFloatAsState(
        targetValue = numeric ?: 0f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = Motion.NumberMs,
            easing = Motion.Easing
        ),
        label = "statValue"
    )
    val shown = if (numeric == null) {
        value
    } else {
        formatOneDecimal(animated.toDouble())
    }

    Box(
        modifier = modifier
            .background(accent, RoundedCornerShape(Radius.md))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Palette.inkMuted()
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = shown,
                    style = MaterialTheme.typography.headlineMedium,
                    color = valueColor
                )
                if (suffix != null) {
                    Text(
                        text = suffix,
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted(),
                        modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MoodPatternCard(uiState: InsightsUiState) {
    AthauraCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Most common mood",
                style = MaterialTheme.typography.titleSmall,
                color = Palette.ink()
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = uiState.mostCommonMood ?: "No mood logged",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Palette.roseInk()
                )
                uiState.moodCounts.firstOrNull()?.let { (_, count) ->
                    Text(
                        text = "  $count ${if (count == 1) "day" else "days"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted(),
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
            }
            if (uiState.moodCounts.size > 1) {
                uiState.moodCounts.drop(1).forEach { (mood, count) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(mood, style = MaterialTheme.typography.bodySmall, color = Palette.inkMuted())
                        Text(
                            count.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Palette.ink()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SymptomPatternCard(uiState: InsightsUiState) {
    AthauraCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "What you report most",
                style = MaterialTheme.typography.titleSmall,
                color = Palette.ink()
            )
            if (uiState.symptomCounts.isEmpty()) {
                Text(
                    text = "No symptoms tagged yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            } else {
                uiState.symptomCounts.take(4).forEach { (symptom, count) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Rose, CircleShape)
                        )
                        Text(
                            text = symptom,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.ink(),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$count×",
                            style = MaterialTheme.typography.bodySmall,
                            color = Palette.inkMuted()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CycleSettingsCard(uiState: InsightsUiState) {
    AthauraCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Cycle settings",
                style = MaterialTheme.typography.titleSmall,
                color = Palette.ink()
            )
            BaselineRow("Cycle length", "${uiState.cycleLength} days")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Palette.cardBorder())
            )
            BaselineRow("Period length", "${uiState.periodDuration} days")
            Text(
                text = "Baseline values come from cycle settings, not from measurement yet.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
        }
    }
}

@Composable
private fun BaselineRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.inkMuted()
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = Palette.ink()
        )
    }
}

private fun formatOneDecimal(value: Double): String {
    val rounded = Math.round(value * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
}
