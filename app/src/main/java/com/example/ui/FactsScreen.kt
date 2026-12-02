package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BlogCategory
import com.example.model.CuratedScienceContent
import com.example.model.ScienceFact
import com.example.ui.theme.DevanagariFontFamily

@Composable
fun FactsScreen(
    selectedCategory: BlogCategory?,
    showSavedOnly: Boolean,
    bookmarkedIdsState: UiState<Set<String>>,
    onSelectCategory: (BlogCategory?) -> Unit,
    onToggleSavedOnly: (Boolean) -> Unit,
    onToggleBookmark: (factId: String, currentlyBookmarked: Boolean) -> Unit,
) {
    val bookmarkedIds = (bookmarkedIdsState as? UiState.Success)?.data ?: emptySet()
    val filteredFacts = remember(selectedCategory, showSavedOnly, bookmarkedIds) {
        CuratedScienceContent.facts.filter { fact ->
            val categoryOk = selectedCategory == null || fact.category == selectedCategory
            val savedOk = !showSavedOnly || fact.id in bookmarkedIds
            categoryOk && savedOk
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "💡 ${stringResource(id = R.string.facts_heading)}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = DevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(id = R.string.facts_subheading),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = DevanagariFontFamily,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = showSavedOnly,
                            onClick = { onToggleSavedOnly(!showSavedOnly) },
                            label = {
                                Text(
                                    text = "${stringResource(id = R.string.facts_saved_filter)} (${bookmarkedIds.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = DevanagariFontFamily,
                                    ),
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (showSavedOnly) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = null,
                                )
                            },
                            modifier = Modifier.testTag("facts_saved_filter_chip"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { onSelectCategory(null) },
                            label = {
                                Text(
                                    text = stringResource(id = R.string.facts_all_filter),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = DevanagariFontFamily,
                                    ),
                                )
                            },
                            modifier = Modifier.testTag("facts_category_all_chip"),
                        )
                    }
                    items(BlogCategory.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                onSelectCategory(if (selectedCategory == category) null else category)
                            },
                            label = {
                                Text(
                                    text = category.labelHi,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = DevanagariFontFamily,
                                    ),
                                )
                            },
                            modifier = Modifier.testTag("facts_category_${category.name.lowercase()}_chip"),
                        )
                    }
                }
            }

            if (filteredFacts.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "इस श्रेणी में अभी कोई सहेजा गया फैक्ट नहीं है।",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = DevanagariFontFamily,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(filteredFacts, key = { it.id }) { fact ->
                    ScienceFactCard(
                        fact = fact,
                        isBookmarked = fact.id in bookmarkedIds,
                        onToggleBookmark = {
                            onToggleBookmark(fact.id, fact.id in bookmarkedIds)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ScienceFactCard(
    fact: ScienceFact,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
) {
    var expanded by remember(fact.id) { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("fact_card_${fact.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                ) {
                    Text(
                        text = "${fact.category.labelHi} • ${fact.category.labelEn}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = DevanagariFontFamily,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bookmark_fact_${fact.id}"),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(id = R.string.cd_bookmark_toggle),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }

            Text(
                text = "${fact.emoji} ${fact.title}",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = DevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.primary,
            )

            Text(
                text = fact.summary,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = DevanagariFontFamily,
                ),
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )

            AnimatedVisibility(visible = expanded) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = fact.detail,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = DevanagariFontFamily,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }
    }
}
