package com.athaura.app.feature.plus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.athaura.app.core.components.AthauraCard
import com.athaura.app.core.components.Eyebrow
import com.athaura.app.core.components.PrimaryButton
import com.athaura.app.core.components.SecondaryButton
import com.athaura.app.ui.theme.Palette
import com.athaura.app.ui.theme.Spacing

/**
 * The offer, stated plainly: what is free forever, what Plus adds, what it costs, and what it does not
 * do. No countdowns, no pre-ticked boxes, no "only today" theatre.
 */
@Composable
fun PlusScreen(
    isPlus: Boolean,
    billingState: com.athaura.app.data.billing.BillingState,
    onBack: () -> Unit,
    onSubscribe: (com.athaura.app.data.plus.PlusPlan) -> Unit,
    onRestore: () -> Unit
) {
    val plans = (billingState as? com.athaura.app.data.billing.BillingState.Ready)?.plans.orEmpty()
    val monthlyPrice = plans.firstOrNull { it.plan == com.athaura.app.data.plus.PlusPlan.Monthly }
        ?.priceText?.takeIf { it.isNotBlank() } ?: "Rp 19.000"
    val yearlyPrice = plans.firstOrNull { it.plan == com.athaura.app.data.plus.PlusPlan.Yearly }
        ?.priceText?.takeIf { it.isNotBlank() } ?: "Rp 149.000"
    val billingReady = plans.isNotEmpty()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.lg, vertical = Spacing.lg)
            // Edge-to-edge with no tab bar here: without this the last paragraph hides behind the
            // gesture navigation pill.
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        BackRow(onBack = onBack)

        Eyebrow("Athaura Plus")
        Text(
            text = if (isPlus) "You are on Plus." else "Understand your own pattern.",
            style = MaterialTheme.typography.headlineSmall,
            color = Palette.ink()
        )
        Text(
            text = if (isPlus) {
                "Everything below is unlocked on this device."
            } else {
                "Plus reads the cycles you already logged and tells you what repeats — with the " +
                    "numbers behind every claim."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.inkMuted()
        )

        AthauraCard {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = "Free, always",
                    style = MaterialTheme.typography.titleSmall,
                    color = Palette.ink()
                )
                Bullet("Logging, calendar, phase estimate, reminders")
                Bullet("Your entries and CSV export — never locked")
                Bullet("Basic counts: days logged, flow days, averages")
                Bullet("Analysis of your last 90 days")
            }
        }

        AthauraCard {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = "With Plus",
                    style = MaterialTheme.typography.titleSmall,
                    color = Palette.ink()
                )
                Bullet("Your full history analysed, not just 90 days")
                Bullet("Cycle length as a range, with how sure the app is")
                Bullet("Symptoms that repeat in the same phase")
                Bullet("Your own pre-period window, from your own data")
                Bullet("Custom symptom tags")
            }
        }

        PlanCard(
            title = "Monthly",
            price = monthlyPrice,
            period = "per month",
            note = "Cancel any time in Google Play.",
            onClick = if (billingReady && !isPlus) {
                { onSubscribe(com.athaura.app.data.plus.PlusPlan.Monthly) }
            } else {
                null
            }
        )
        PlanCard(
            title = "Yearly",
            price = yearlyPrice,
            period = "per year",
            note = "7-day free trial, then the yearly price.",
            highlighted = true,
            onClick = if (billingReady && !isPlus) {
                { onSubscribe(com.athaura.app.data.plus.PlusPlan.Yearly) }
            } else {
                null
            }
        )

        PrimaryButton(
            text = if (isPlus) "You already have Plus" else "Subscribe",
            onClick = {
                if (billingReady) onSubscribe(com.athaura.app.data.plus.PlusPlan.Yearly)
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = billingReady && !isPlus
        )
        Text(
            // Whatever Play replied is shown word for word; a disabled button always has a reason.
            text = when (val state = billingState) {
                is com.athaura.app.data.billing.BillingState.Ready ->
                    "Play shows the local price at checkout, including tax. Athaura never sees your card."
                is com.athaura.app.data.billing.BillingState.Connecting ->
                    "Asking Google Play for your local prices…"
                is com.athaura.app.data.billing.BillingState.Unavailable -> state.reason
                com.athaura.app.data.billing.BillingState.Idle ->
                    "Checking Google Play…"
            },
            style = MaterialTheme.typography.bodySmall,
            color = Palette.inkMuted(),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        SecondaryButton(
            text = "Restore purchase",
            onClick = onRestore,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "What Plus does not do: it does not diagnose anything, does not replace a " +
                "clinician, and does not send your entries anywhere. All analysis happens on this " +
                "phone.",
            style = MaterialTheme.typography.bodySmall,
            color = Palette.inkMuted()
        )

        Spacer(modifier = Modifier.height(Spacing.lg))
    }
}

@Composable
private fun PlanCard(
    title: String,
    price: String,
    period: String,
    note: String,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClickLabel = "Subscribe to $title", onClick = onClick)
                } else {
                    Modifier
                }
            )
            .background(
                color = if (highlighted) Palette.surfacePink() else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp)
            )
            .border(
                width = if (highlighted) 1.5.dp else 1.dp,
                color = if (highlighted) Palette.roseInk() else Palette.cardBorder(),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(Spacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Palette.ink()
                )
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = price,
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.roseInk()
                )
                Text(
                    text = period,
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.inkMuted()
                )
            }
        }
    }
}

@Composable
private fun Bullet(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(5.dp)
                .background(Palette.roseInk(), CircleShape)
        )
        Spacer(modifier = Modifier.width(Spacing.sm))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = Palette.inkMuted()
        )
    }
}

@Composable
private fun BackRow(onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border(1.dp, Palette.cardBorder(), CircleShape)
                .clickable(onClickLabel = "Back", onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(com.athaura.app.R.drawable.ic_nav_arrow_left),
                contentDescription = "Back",
                tint = Palette.ink(),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
