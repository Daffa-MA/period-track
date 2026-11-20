package com.athaura.app.core.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.athaura.app.core.animation.Motion
import com.athaura.app.ui.theme.Palette
import com.athaura.app.R
import com.athaura.app.ui.theme.CardBorder
import com.athaura.app.ui.theme.Plum
import com.athaura.app.ui.theme.Radius
import com.athaura.app.ui.theme.RoseFaint
import com.athaura.app.ui.theme.RoseInk
import com.athaura.app.ui.theme.RoseLight
import com.athaura.app.ui.theme.Spacing

@Composable
fun FlowSelector(
    selectedFlow: String?,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        options.forEach { flow ->
            FlowOptionChip(
                label = flow,
                isSelected = selectedFlow == flow,
                onClick = { onSelect(flow) }
            )
        }
    }
}

@Composable
private fun FlowOptionChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(Radius.md)
    val bg by animateColorAsState(
        targetValue = if (isSelected) Palette.roseFaint() else MaterialTheme.colorScheme.surface,
        animationSpec = tween(Motion.ChipMs, easing = Motion.Easing),
        label = "flowRowBackground"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(color = bg, shape = shape)
            .border(
                width = 1.dp,
                color = if (isSelected) Palette.roseLight() else Palette.cardBorder(),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (isSelected) Palette.roseInk() else Palette.ink()
        )
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(
                    color = if (isSelected) Palette.roseLight() else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(Radius.pill)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_droplet),
                contentDescription = null,
                tint = if (isSelected) Palette.roseInk() else Palette.ink().copy(alpha = 0.55f),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}
