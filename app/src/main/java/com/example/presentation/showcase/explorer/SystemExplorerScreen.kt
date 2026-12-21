package com.example.presentation.showcase.explorer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.components.DemoDataBanner
import com.example.core.components.PharmaCard
import com.example.core.components.SectionExplorerCard
import com.example.core.components.SectionHeader
import com.example.data.showcase.ShowcaseDemoDataSource
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.ShowcaseSectionGroup

@Composable
fun SystemExplorerScreen(
    exploredSectionIds: Set<String>,
    onOpenSection: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing
    var selectedGroupKey by rememberSaveable { mutableStateOf(ShowcaseSectionGroup.ALL.id) }
    val selectedGroup = ShowcaseSectionGroup.entries.firstOrNull { it.id == selectedGroupKey }
        ?: ShowcaseSectionGroup.ALL

    val allSections = ShowcaseDemoDataSource.sections
    val filteredSections = if (selectedGroup == ShowcaseSectionGroup.ALL) {
        allSections
    } else {
        allSections.filter { it.group == selectedGroup }
    }
    val visitedCount = allSections.count { it.id in exploredSectionIds }
    val progress = visitedCount.toFloat() / allSections.size.coerceAtLeast(1).toFloat()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = spacing.maxContentWidth)
                .testTag("explorer_screen_list"),
            contentPadding = PaddingValues(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    SectionHeader(
                        title = stringResource(R.string.explorer_screen_title),
                        subtitle = stringResource(R.string.explorer_screen_subtitle),
                        icon = Icons.Filled.GridView
                    )
                    DemoDataBanner(text = stringResource(R.string.explorer_preview_phase_note))
                }
            }

            // Exploration progress card
            item {
                PharmaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.explorer_progress_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.explorer_progress_format, visitedCount, allSections.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = PharmaTheme.extendedColors.subtleSurface
                    )
                }
            }

            // Group filter chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ShowcaseSectionGroup.entries, key = { it.id }) { group ->
                        val selected = selectedGroup == group
                        FilterChip(
                            selected = selected,
                            onClick = { selectedGroupKey = group.id },
                            label = {
                                Text(
                                    text = stringResource(ShowcaseDemoDataSource.groupLabelResId(group)),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PharmaTheme.extendedColors.successContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("explorer_filter_${group.id}")
                        )
                    }
                }
            }

            // Visually varied list (featured full-width + balanced pairs on wide widths)
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useTwoColumns = maxWidth >= 600.dp
                    val featured = filteredSections.filter { it.isFeatured }
                    val regular = filteredSections.filterNot { it.isFeatured }

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        featured.forEach { section ->
                            SectionExplorerCard(
                                section = section,
                                isExplored = section.id in exploredSectionIds,
                                featuredStyle = true,
                                onClick = { onOpenSection(section.id) },
                                modifier = Modifier.testTag("explorer_card_${section.id}")
                            )
                        }

                        if (useTwoColumns) {
                            regular.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                                ) {
                                    pair.forEach { section ->
                                        SectionExplorerCard(
                                            section = section,
                                            isExplored = section.id in exploredSectionIds,
                                            featuredStyle = false,
                                            onClick = { onOpenSection(section.id) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("explorer_card_${section.id}")
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            regular.forEach { section ->
                                SectionExplorerCard(
                                    section = section,
                                    isExplored = section.id in exploredSectionIds,
                                    featuredStyle = false,
                                    onClick = { onOpenSection(section.id) },
                                    modifier = Modifier.testTag("explorer_card_${section.id}")
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(spacing.xs)) }
        }
    }
}
