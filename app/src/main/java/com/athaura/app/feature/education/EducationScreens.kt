package com.athaura.app.feature.education

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.athaura.app.R
import com.athaura.app.core.components.StaggerIn
import com.athaura.app.core.components.AthauraCard
import com.athaura.app.core.components.Eyebrow
import com.athaura.app.core.components.Pill
import com.athaura.app.core.components.PrimaryButton
import com.athaura.app.core.components.SecondaryButton
import com.athaura.app.core.components.SectionHeader
import com.athaura.app.data.education.Article
import com.athaura.app.data.education.Articles
import com.athaura.app.data.education.EducationStore
import com.athaura.app.ui.theme.Palette
import com.athaura.app.ui.theme.Radius
import com.athaura.app.ui.theme.Spacing

@Composable
fun EducationScreen(
    onBack: () -> Unit,
    onOpenArticle: (String) -> Unit
) {
    val savedIds by EducationStore.bookmarks.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }

    val results = remember(query, filter, savedIds) {
        val base = Articles.search(query, if (filter == "Saved") "All" else filter)
        if (filter == "Saved") base.filter { it.id in savedIds } else base
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                end = Spacing.lg,
                top = Spacing.sm,
                bottom = Spacing.xxl
            )
        ) {
            item {
                EducationHeader(onBack = onBack)
            }

            item {
                SearchField(query = query, onQueryChange = { query = it })
            }

            item {
                CategoryRow(
                    selected = filter,
                    savedCount = savedIds.size,
                    onSelect = { filter = it }
                )
            }

            if (results.isEmpty()) {
                item {
                    NoResults(query = query, filter = filter) {
                        query = ""
                        filter = "All"
                    }
                }
            } else {
                items(results, key = { it.id }) { article ->
                    ArticleCard(
                        article = article,
                        saved = article.id in savedIds,
                        onClick = { onOpenArticle(article.id) },
                        onToggleSave = { EducationStore.toggle(article.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EducationHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border(1.dp, Palette.cardBorder(), CircleShape)
                .clickable(onClickLabel = "Back", onClick = onBack),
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
        Column {
            Text(
                text = "Learn",
                style = MaterialTheme.typography.headlineSmall,
                color = Palette.ink()
            )
            Text(
                text = "General information, not medical advice",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = { onQueryChange(it.take(60)) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        singleLine = true,
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = Palette.inkMuted(),
                modifier = Modifier.size(18.dp)
            )
        },
        placeholder = {
            Text(
                text = "Search: iron, pain, ovulation…",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
        },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedIndicatorColor = Palette.roseInk(),
            unfocusedIndicatorColor = Palette.cardBorder()
        ),
        textStyle = MaterialTheme.typography.bodyMedium,
        shape = RoundedCornerShape(Radius.sm)
    )
}

@Composable
private fun CategoryRow(selected: String, savedCount: Int, onSelect: (String) -> Unit) {
    val options = listOf("All", "Saved") + Articles.categories.drop(1)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        options.forEach { option ->
            val active = option == selected
            val label = if (option == "Saved") {
                if (savedCount > 0) "Saved ($savedCount)" else "Saved"
            } else {
                option
            }
            Box(
                modifier = Modifier
                    .background(
                        color = if (active) Palette.roseSolid() else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(999.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = if (active) Color.Transparent else Palette.cardBorder(),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .clickable(onClickLabel = "Filter $option") { onSelect(option) }
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) Palette.onRoseSolid() else Palette.ink(),
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun ArticleCard(
    article: Article,
    saved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit
) {
    AthauraCard(onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    text = article.category,
                    container = Palette.surfaceLavender(),
                    content = Palette.lavenderInk()
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${article.readMinutes} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.inkMuted()
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (saved) Palette.roseFaint() else Color.Transparent,
                            CircleShape
                        )
                        .clickable(
                            onClickLabel = if (saved) "Remove bookmark" else "Save article",
                            onClick = onToggleSave
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(
                            if (saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark
                        ),
                        contentDescription = if (saved) "Saved" else "Not saved",
                        tint = if (saved) Palette.roseInk() else Palette.inkMuted(),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = article.title,
                style = MaterialTheme.typography.titleMedium,
                color = Palette.ink()
            )
            Text(
                text = article.summary,
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
        }
    }
}

@Composable
private fun NoResults(query: String, filter: String, onClear: () -> Unit) {
    AthauraCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = if (filter == "Saved") "Nothing saved yet" else "No article matches that",
                style = MaterialTheme.typography.titleMedium,
                color = Palette.ink()
            )
            Text(
                text = if (filter == "Saved") {
                    "Tap the bookmark on any article and it will show up here."
                } else {
                    "Nothing in the library mentions \"${query.trim()}\". Try a symptom, a phase, or a word like iron."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Palette.inkMuted()
            )
            SecondaryButton(text = "Show all articles", onClick = onClear)
        }
    }
}

@Composable
fun ArticleScreen(article: Article, onBack: () -> Unit) {
    val savedIds by EducationStore.bookmarks.collectAsStateWithLifecycle()
    val saved = article.id in savedIds

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg)
                .padding(top = Spacing.sm, bottom = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            StaggerIn(0) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .border(1.dp, Palette.cardBorder(), CircleShape)
                            .clickable(onClickLabel = "Back", onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_nav_arrow_left),
                            contentDescription = "Back",
                            tint = Palette.ink(),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    BookmarkButton(saved = saved) { EducationStore.toggle(article.id) }
                }
            }

            StaggerIn(1) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Pill(
                            text = article.category,
                            container = Palette.surfaceLavender(),
                            content = Palette.lavenderInk()
                        )
                        Spacer(modifier = Modifier.width(Spacing.sm))
                        Text(
                            text = "${article.readMinutes} min read",
                            style = MaterialTheme.typography.labelSmall,
                            color = Palette.inkMuted()
                        )
                    }
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Palette.ink()
                    )
                    Text(
                        text = article.summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Palette.inkMuted()
                    )
                }
            }

            article.sections.forEachIndexed { index, section ->
                StaggerIn(index + 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionHeader(section.heading)
                        section.paragraphs.forEach { paragraph ->
                            Text(
                                text = paragraph,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Palette.ink()
                            )
                        }
                        if (section.bullets.isNotEmpty()) {
                            section.bullets.forEach { bullet ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 7.dp)
                                            .size(5.dp)
                                            .background(Palette.roseInk(), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(Spacing.sm))
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Palette.ink(),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            StaggerIn(article.sections.size + 2) {
                AthauraCard {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Eyebrow("Not medical advice")
                        Text(
                            text = "This library is general information. It cannot diagnose you, and it does not replace a clinician who knows your history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Palette.inkMuted()
                        )
                    }
                }
            }

            StaggerIn(article.sections.size + 3) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("Keep it")
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    Text(
                        text = if (saved) "Saved to your account" else "Not saved",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted()
                    )
                }
            }
        }

        Box(modifier = Modifier.navigationBarsPadding().padding(Spacing.lg)) {
            PrimaryButton(
                text = if (saved) "Remove from saved" else "Save article",
                onClick = { EducationStore.toggle(article.id) }
            )
        }
    }
}

@Composable
private fun BookmarkButton(saved: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .background(
                if (saved) Palette.roseFaint() else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(999.dp)
            )
            .border(1.dp, Palette.cardBorder(), RoundedCornerShape(999.dp))
            .clickable(onClickLabel = if (saved) "Remove bookmark" else "Save article", onClick = onToggle)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(
                if (saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark
            ),
            contentDescription = null,
            tint = if (saved) Palette.roseInk() else Palette.inkMuted(),
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (saved) "Saved" else "Save",
            style = MaterialTheme.typography.labelMedium,
            color = if (saved) Palette.roseInk() else Palette.ink()
        )
    }
}
