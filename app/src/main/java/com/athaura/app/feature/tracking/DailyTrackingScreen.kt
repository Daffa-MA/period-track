package com.athaura.app.feature.tracking

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.athaura.app.R
import com.athaura.app.core.animation.Motion
import com.athaura.app.core.components.AthauraCard
import com.athaura.app.core.components.EnergySelector
import com.athaura.app.core.components.ErrorMessage
import com.athaura.app.core.components.FlowSelector
import com.athaura.app.core.components.PrimaryButton
import com.athaura.app.core.components.StaggerIn
import com.athaura.app.core.ui.AppSnackbar
import com.athaura.app.ui.theme.Palette
import com.athaura.app.ui.theme.Radius
import com.athaura.app.ui.theme.Spacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DailyTrackingScreen(
    viewModel: DailyTrackingViewModel = viewModel(),
    dateIso: String? = null,
    onSave: () -> Unit = {},
    onCancel: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            scope.launch {
                AppSnackbar.hostState.showSnackbar("Saved entry", duration = SnackbarDuration.Short)
            }
            delay(1100)
            onSave()
        }
    }

    LaunchedEffect(dateIso) {
        if (dateIso != null) {
            runCatching { LocalDate.parse(dateIso) }.getOrNull()?.let(viewModel::setDate)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(MaterialTheme.colorScheme.background)
    ) {
    LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            top = Spacing.sm,
            bottom = Spacing.lg
        )
    ) {
        item {
            StaggerIn(0) {
                TrackingHeader(
                    date = uiState.date,
                    hasSavedEntry = uiState.hasSavedEntry,
                    onBack = onCancel
                )
            }
        }

        item {
            StaggerIn(1) {
                CompletionStrip(
                    filled = uiState.filledSections,
                    total = uiState.totalSections
                )
            }
        }

        if (uiState.error != null) {
            item {
                ErrorMessage(message = uiState.error.orEmpty())
            }
        }

        item {
            StaggerIn(2) {
                LogSection(
                    title = "How are you feeling?",
                    helper = uiState.selectedMood ?: "Pick one",
                    filled = uiState.selectedMood != null
                ) {
                    MoodChips(
                        selectedMood = uiState.selectedMood,
                        options = viewModel.moodOptions,
                        onSelect = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setMood(it)
                        }
                    )
                }
            }
        }

        item {
            val count = uiState.selectedSymptoms.size
            StaggerIn(3) {
                LogSection(
                    title = "Any symptoms?",
                    helper = if (count > 0) "$count selected" else "Select any",
                    filled = count > 0
                ) {
                    SymptomChips(
                        selectedSymptoms = uiState.selectedSymptoms,
                        options = viewModel.symptomOptions,
                        onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.toggleSymptom(it)
                        }
                    )
                }
            }
        }

        item {
            StaggerIn(4) {
                LogSection(
                    title = "Menstrual flow",
                    helper = uiState.selectedFlow ?: "Pick one",
                    filled = uiState.selectedFlow != null
                ) {
                    FlowSelector(
                        selectedFlow = uiState.selectedFlow,
                        options = viewModel.flowOptions,
                        onSelect = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setFlow(it)
                        }
                    )
                }
            }
        }

        item {
            StaggerIn(5) {
                LogSection(
                    title = "Pain level",
                    helper = if (uiState.painTouched) painWord(uiState.painIntensity) else "0 – 10",
                    filled = uiState.painTouched
                ) {
                    PainSlider(
                        intensity = uiState.painIntensity,
                        onChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setPainIntensity(it)
                        }
                    )
                }
            }
        }

        item {
            StaggerIn(6) {
                LogSection(
                    title = "Energy level",
                    helper = if (uiState.energyTouched) "${uiState.energyLevel} / 5" else "1 – 5",
                    filled = uiState.energyTouched
                ) {
                    EnergySelector(
                        // Untouched energy would still draw three bars and read "Moderate",
                        // which looks like a value the user chose. Show an empty scale instead.
                        level = if (uiState.energyTouched) uiState.energyLevel else 0,
                        onChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setEnergyLevel(it)
                        }
                    )
                }
            }
        }

        item {
            StaggerIn(7) {
                LogSection(
                    title = "Notes",
                    helper = "${uiState.notes.length} / 280",
                    filled = uiState.notes.isNotBlank()
                ) {
                    NotesField(notes = uiState.notes, onChange = { viewModel.setNotes(it) })
                }
            }
        }

    }

        // Fixed footer: saving one mood should never require scrolling through the form.
        SaveBar(
            canSave = uiState.canSave,
            saveLabel = if (uiState.hasSavedEntry) "Update log" else "Save log",
            onSave = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.saveTracking()
            }
        )
    }
}

@Composable
private fun TrackingHeader(date: LocalDate, hasSavedEntry: Boolean, onBack: () -> Unit) {
    val today = LocalDate.now()
    val relativeLabel = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        today.plusDays(1) -> "Tomorrow"
        else -> if (date.isBefore(today)) "Backdated" else "Upcoming"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border(1.dp, Palette.cardBorder(), CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_nav_arrow_left),
                contentDescription = "Back",
                tint = Palette.ink(),
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Daily Log",
                style = MaterialTheme.typography.headlineSmall,
                color = Palette.ink()
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")),
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Box(
                modifier = Modifier
                    .background(Palette.roseFaint(), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = relativeLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.roseInk()
                )
            }
            if (hasSavedEntry) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Saved entry",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = Palette.inkMuted()
                )
            }
        }
    }
}

/** Six small bars that fill as sections get a value: instant sense of progress. */
@Composable
private fun CompletionStrip(filled: Int, total: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (filled == 0) {
                    "Nothing added yet"
                } else {
                    "$filled of $total details added"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (filled == 0) Palette.inkMuted() else Palette.roseInk(),
                fontWeight = if (filled == 0) FontWeight.Normal else FontWeight.SemiBold
            )
            if (filled > 0) {
                Text(
                    text = if (com.athaura.app.data.cloud.CloudSync.backupActive()) {
                        "Private to you"
                    } else {
                        "Private to this device"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = Palette.inkMuted()
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(total) { index ->
                val on = index < filled
                val color by animateColorAsState(
                    targetValue = if (on) Palette.roseInk() else Palette.hairline(),
                    animationSpec = tween(Motion.ChipMs, easing = Motion.Easing),
                    label = "segmentColor$index"
                )
                val grow by animateFloatAsState(
                    targetValue = if (on) 1f else 0.6f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "segmentScale$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .graphicsLayer { scaleX = grow }
                        .clip(RoundedCornerShape(999.dp))
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun LogSection(
    title: String,
    helper: String,
    filled: Boolean,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledDot(filled = filled)
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Palette.ink()
                )
            }
            Text(
                text = helper,
                style = MaterialTheme.typography.labelSmall,
                color = if (filled) Palette.sageInk() else Palette.inkMuted(),
                fontWeight = if (filled) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        AthauraCard(contentPadding = PaddingValues(14.dp)) {
            content()
        }
    }
}

@Composable
private fun FilledDot(filled: Boolean) {
    val color by animateColorAsState(
        targetValue = if (filled) Palette.sageInk() else Palette.hairline(),
        animationSpec = tween(Motion.ChipMs, easing = Motion.Easing),
        label = "sectionDot"
    )
    val scale by animateFloatAsState(
        targetValue = if (filled) 1f else 0.75f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "sectionDotScale"
    )
    Box(
        modifier = Modifier
            .size(7.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(color, CircleShape)
    )
}

@Composable
private fun MoodChips(
    selectedMood: String?,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    ChipRows(options = options, perRow = 4) { mood ->
        TrackChip(
            label = mood,
            selected = selectedMood == mood,
            onClick = { onSelect(mood) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SymptomChips(
    selectedSymptoms: Set<String>,
    options: List<String>,
    onToggle: (String) -> Unit
) {
    ChipRows(options = options, perRow = 2) { symptom ->
        TrackChip(
            label = symptom,
            selected = selectedSymptoms.contains(symptom),
            onClick = { onToggle(symptom) },
            modifier = Modifier.weight(1f)
        )
    }
}

/** Rows that always fill the card width, so a short last row still looks even. */
@Composable
private fun ChipRows(
    options: List<String>,
    perRow: Int,
    chip: @Composable androidx.compose.foundation.layout.RowScope.(String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(perRow).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { chip(it) }
                repeat(perRow - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PainSlider(intensity: Int, onChange: (Int) -> Unit) {
    val shown by animateIntAsState(
        targetValue = intensity,
        animationSpec = tween(Motion.NumberMs, easing = Motion.Easing),
        label = "painValue"
    )
    val severityBg by animateColorAsState(
        targetValue = painBackground(intensity),
        animationSpec = tween(Motion.ChipMs, easing = Motion.Easing),
        label = "severityBackground"
    )
    val severityFg by animateColorAsState(
        targetValue = painForeground(intensity),
        animationSpec = tween(Motion.ChipMs, easing = Motion.Easing),
        label = "severityForeground"
    )

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .background(severityBg, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = painWord(intensity),
                    style = MaterialTheme.typography.labelSmall,
                    color = severityFg,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = shown.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = severityFg
            )
        }
        Slider(
            value = intensity.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..10f,
            steps = 9,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            colors = SliderDefaults.colors(
                thumbColor = Palette.roseInk(),
                activeTrackColor = Palette.roseInk(),
                inactiveTrackColor = Palette.hairline(),
                activeTickColor = Palette.roseLight(),
                inactiveTickColor = Palette.cardBorder()
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Barely there",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = Palette.inkMuted()
            )
            Text(
                text = "Worst",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = Palette.inkMuted()
            )
        }
    }
}

private fun painWord(intensity: Int): String = when (intensity) {
    0 -> "No pain"
    in 1..3 -> "Mild"
    in 4..6 -> "Moderate"
    in 7..8 -> "Strong"
    else -> "Severe"
}

@Composable
private fun painBackground(intensity: Int): Color = when (intensity) {
    0 -> Palette.sageSoft()
    in 1..3 -> Palette.sageSoft()
    in 4..6 -> Palette.butter()
    in 7..8 -> Palette.surfacePink()
    else -> Palette.roseFaint()
}

@Composable
private fun painForeground(intensity: Int): Color = when (intensity) {
    0, 1, 2, 3 -> Palette.sageInk()
    in 4..6 -> Palette.amberInk()
    else -> Palette.roseInk()
}

@Composable
private fun NotesField(notes: String, onChange: (String) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val container by animateColorAsState(
        targetValue = if (focused) Palette.surfaceLavender() else MaterialTheme.colorScheme.surface,
        animationSpec = tween(Motion.ChipMs, easing = Motion.Easing),
        label = "notesContainer"
    )

    TextField(
        value = notes,
        onValueChange = { if (it.length <= 280) onChange(it) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp),
        interactionSource = interaction,
        placeholder = {
            Text(
                text = "Cravings, sleep, meds, anything you want to remember…",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
        },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = container,
            unfocusedContainerColor = container,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        textStyle = MaterialTheme.typography.bodyMedium,
        shape = RoundedCornerShape(Radius.sm)
    )
}

@Composable
private fun SaveBar(
    canSave: Boolean,
    saveLabel: String,
    onSave: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = Palette.cardBorder())
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                PrimaryButton(
                    text = saveLabel,
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = canSave
                )
                Text(
                    text = if (canSave) {
                        if (com.athaura.app.data.cloud.CloudSync.backupActive()) {
                            "Saved here and to your Google account"
                        } else {
                            "Saved on this device only"
                        }
                    } else {
                        "Add at least one detail to save"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.inkMuted(),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun TrackChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(999.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) Palette.surfaceLavender() else MaterialTheme.colorScheme.surface,
        animationSpec = tween(Motion.ChipMs, easing = Motion.Easing),
        label = "chipBackground"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Palette.lavenderInk() else Palette.cardBorder(),
        animationSpec = tween(Motion.ChipMs, easing = Motion.Easing),
        label = "chipBorder"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.97f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "chipScale"
    )
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .background(color = bg, shape = shape)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(tween(Motion.ChipMs)) + scaleIn(
                    initialScale = 0.4f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ),
                exit = fadeOut(tween(Motion.ChipMs)) + scaleOut(targetScale = 0.4f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = Palette.lavenderInk(),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) Palette.lavenderInk() else Palette.inkMuted(),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
