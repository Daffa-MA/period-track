package com.athaura.app.core.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.athaura.app.ui.theme.Palette
import com.athaura.app.ui.theme.RoseInk
import com.athaura.app.ui.theme.CardBorder
import com.athaura.app.ui.theme.Spacing

@Composable
fun EnergySelector(
    level: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = listOf("Very Low", "Low", "Moderate", "High", "Very High")

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(5) { index ->
                EnergySelectorBox(
                    isSelected = index < level,
                    onClick = { onChange(index + 1) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Text(
            text = if (level > 0) labels[level - 1] else "Not set",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun EnergySelectorBox(
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) Palette.roseInk() else MaterialTheme.colorScheme.surfaceVariant,
        label = "energy box bg"
    )

    Box(
        modifier = modifier
            .height(56.dp)
            .background(
                color = backgroundColor,
                shape = RoundedCornerShape(12.dp)
            )
            .border(1.dp, Palette.cardBorder(), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    )
}
