package com.example.presentation.showcase.benefits

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.core.components.BenefitComparisonCard
import com.example.core.components.PharmaCard
import com.example.core.components.SectionHeader
import com.example.core.components.sectionIconFor
import com.example.core.components.showcaseToneColors
import com.example.data.showcase.ShowcaseDemoDataSource
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.BenefitCategory

@Composable
fun BenefitsScreen(
    onOpenSection: (String) -> Unit,
    onExploreAllSections: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing
    var selectedCategoryKey by rememberSaveable { mutableStateOf(BenefitCategory.ALL.id) }
    val selectedCategory = BenefitCategory.entries.firstOrNull { it.id == selectedCategoryKey }
        ?: BenefitCategory.ALL

    val benefits = if (selectedCategory == BenefitCategory.ALL) {
        ShowcaseDemoDataSource.benefitItems
    } else {
        ShowcaseDemoDataSource.benefitItems.filter { it.category == selectedCategory }
    }

    val comparisons = if (selectedCategory == BenefitCategory.ALL) {
        ShowcaseDemoDataSource.benefitComparisons
    } else {
        ShowcaseDemoDataSource.benefitComparisons.filter { it.category == selectedCategory }
    }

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
                .testTag("benefits_screen_list"),
            contentPadding = PaddingValues(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                SectionHeader(
                    title = stringResource(R.string.benefits_screen_title),
                    subtitle = stringResource(R.string.benefits_screen_subtitle),
                    icon = Icons.Filled.WorkspacePremium
                )
            }

            // Practical value summary banner (no fabricated ROI promises)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = PharmaTheme.extendedColors.successContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.md),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.benefits_summary_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.benefits_summary_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Angle filter chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(BenefitCategory.entries, key = { it.id }) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategoryKey = category.id },
                            label = {
                                Text(
                                    text = stringResource(ShowcaseDemoDataSource.benefitCategoryLabelResId(category)),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PharmaTheme.extendedColors.successContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("benefits_filter_${category.id}")
                        )
                    }
                }
            }

            // Practical benefit cards
            items(benefits, key = { it.id }) { benefit ->
                val (container, accent) = showcaseToneColors(benefit.accentTone)
                Surface(
                    onClick = { onOpenSection(benefit.relatedSectionId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("benefit_card_${benefit.id}"),
                    shape = MaterialTheme.shapes.large,
                    color = PharmaTheme.extendedColors.cardSurface,
                    border = BorderStroke(1.dp, PharmaTheme.extendedColors.divider),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.md),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(container),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = sectionIconFor(benefit.relatedSectionId),
                                contentDescription = benefit.title,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = benefit.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = benefit.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Before / After operational comparison
            if (comparisons.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = stringResource(R.string.benefits_comparison_title),
                        subtitle = stringResource(R.string.benefits_comparison_subtitle),
                        icon = Icons.AutoMirrored.Filled.CompareArrows
                    )
                }
                items(comparisons, key = { it.id }) { comparison ->
                    BenefitComparisonCard(comparison = comparison)
                }
            }

            // Explore CTA
            item {
                PharmaCard(
                    containerColor = PharmaTheme.extendedColors.subtleSurface,
                    borderColor = PharmaTheme.extendedColors.divider
                ) {
                    Text(
                        text = stringResource(R.string.benefits_cta_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.benefits_cta_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onExploreAllSections,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("benefits_explore_button"),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GridView,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.showcase_hero_cta_explore),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Spacer(modifier = Modifier.height(spacing.xs))
            }
        }
    }
}
