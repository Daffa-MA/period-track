package com.athaura.app.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.athaura.app.R
import com.athaura.app.ui.theme.Palette
import com.athaura.app.ui.theme.Radius
import com.athaura.app.ui.theme.Spacing
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * The one date picker in the app.
 *
 * Material's `DatePicker` is not used on purpose: it always reserves six week rows, so a five-row
 * month left a blank band above the buttons, and it needs 360dp of width, which is exactly the
 * width of a common phone — any side padding clipped the Saturday column. This grid draws only the
 * rows a month needs, uses the app's own colours, and keeps its buttons inside the same card.
 */
@Composable
fun AthauraDatePickerDialog(
    title: String,
    helper: String,
    initial: LocalDate?,
    onDismiss: () -> Unit,
    onPick: (LocalDate) -> Unit,
    latestSelectable: LocalDate = LocalDate.now()
) {
    var selected by rememberSaveable { mutableStateOf(initial ?: latestSelectable) }
    var month by rememberSaveable { mutableStateOf(YearMonth.from(selected)) }

    val earliestMonth = YearMonth.from(latestSelectable).minusMonths(36)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(Radius.sheet),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(Spacing.lg)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.ink()
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = helper,
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )

                Spacer(Modifier.height(Spacing.md))
                MonthHeader(
                    month = month,
                    canGoForward = month.isBefore(YearMonth.from(latestSelectable)),
                    canGoBack = month.isAfter(earliestMonth),
                    onPrevious = { month = month.minusMonths(1) },
                    onNext = { month = month.plusMonths(1) }
                )
                Spacer(Modifier.height(Spacing.sm))
                MonthGrid(
                    month = month,
                    selected = selected,
                    today = LocalDate.now(),
                    latestSelectable = latestSelectable,
                    onSelect = { selected = it }
                )

                Spacer(Modifier.height(Spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.inkMuted()) }
                    Spacer(Modifier.width(Spacing.xs))
                    androidx.compose.material3.Button(
                        onClick = { onPick(selected) },
                        shape = RoundedCornerShape(Radius.pill),
                        modifier = Modifier.height(44.dp),
                        // The theme's primary is the lighter brand rose: white on it is 2.97:1.
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = Palette.roseInk(),
                            contentColor = androidx.compose.ui.graphics.Color.White
                        )
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(
    month: YearMonth,
    canGoForward: Boolean,
    canGoBack: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    // Arrows sit next to the month they change, not pinned to the far edge: at the sheet's
    // width the old arrangement left them floating alone on the right.
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
            style = MaterialTheme.typography.titleSmall,
            color = Palette.ink()
        )
        // One segmented control instead of two floating icons: with a gap they read as separate
        // buttons even when they are 4dp apart, because each keeps 12dp of internal padding.
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(Radius.pill))
                .border(1.dp, Palette.cardBorder(), RoundedCornerShape(Radius.pill)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArrowButton(
                drawable = R.drawable.ic_nav_arrow_left,
                label = "Previous month",
                enabled = canGoBack,
                onClick = onPrevious
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(Palette.hairline())
            )
            ArrowButton(
                drawable = R.drawable.ic_nav_arrow_right,
                label = "Next month",
                enabled = canGoForward,
                onClick = onNext
            )
        }
    }
}

@Composable
private fun ArrowButton(
    drawable: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(drawable),
            contentDescription = label,
            tint = if (enabled) Palette.roseInk() else Palette.cardBorder(),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selected: LocalDate,
    today: LocalDate,
    latestSelectable: LocalDate,
    onSelect: (LocalDate) -> Unit
) {
    // Sunday-first, matching the Calendar tab.
    val leadingBlanks = month.atDay(1).dayOfWeek.value % 7
    val days = month.lengthOfMonth()
    val cells = leadingBlanks + days
    val rows = (cells + 6) / 7

    val weekLabels = listOf("S", "M", "T", "W", "T", "F", "S")
    Row(modifier = Modifier.fillMaxWidth()) {
        weekLabels.forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Palette.inkMuted(),
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
    Spacer(Modifier.height(Spacing.xs))

    Column {
        repeat(rows) { row ->
            // Fixed row height keeps the sheet compact: square cells made the final, mostly empty
            // row look like a blank band above the buttons.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(7) { column ->
                    val dayIndex = row * 7 + column - leadingBlanks + 1
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (dayIndex in 1..days) {
                            val date = month.atDay(dayIndex)
                            DayCell(
                                date = date,
                                isSelected = date == selected,
                                isToday = date == today,
                                enabled = !date.isAfter(latestSelectable),
                                onClick = { onSelect(date) }
                            )
                        } else {
                            Spacer(Modifier.height(40.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val fill = when {
        isSelected -> Palette.roseSolid()
        else -> androidx.compose.ui.graphics.Color.Transparent
    }
    val textColor = when {
        isSelected -> Palette.onRoseSolid()
        !enabled -> Palette.inkMuted().copy(alpha = 0.65f)
        else -> Palette.ink()
    }
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(fill)
                .then(
                    if (isToday && !isSelected) {
                        Modifier.border(1.dp, Palette.roseInk(), CircleShape)
                    } else {
                        Modifier
                    }
                )
                .clickable(enabled = enabled, onClickLabel = "Choose $date", onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = textColor,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}
