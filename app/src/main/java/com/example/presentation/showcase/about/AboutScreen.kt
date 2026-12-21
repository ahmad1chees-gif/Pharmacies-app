package com.example.presentation.showcase.about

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.components.BadgeTone
import com.example.core.components.InfoKeyValueRow
import com.example.core.components.PharmaCard
import com.example.core.components.SectionHeader
import com.example.core.components.StatusBadge
import com.example.data.showcase.ShowcaseDemoDataSource
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.ThemePreference

@Composable
fun AboutScreen(
    themePreference: ThemePreference,
    exploredCount: Int,
    onSelectTheme: (ThemePreference) -> Unit,
    onResetExploration: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing
    val totalSections = ShowcaseDemoDataSource.sections.size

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
                .testTag("about_screen_list"),
            contentPadding = PaddingValues(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                SectionHeader(
                    title = stringResource(R.string.about_screen_title),
                    subtitle = stringResource(R.string.about_screen_subtitle),
                    icon = Icons.Filled.Info
                )
            }

            // Identity banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusBadge(
                            label = stringResource(R.string.showcase_edition_badge),
                            tone = BadgeTone.SUCCESS
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = stringResource(R.string.about_core_idea_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.90f)
                        )
                    }
                }
            }

            // Vision & Goal
            item {
                PharmaCard(modifier = Modifier.fillMaxWidth()) {
                    InfoKeyValueRow(
                        label = stringResource(R.string.about_vision_title),
                        value = stringResource(R.string.about_vision_desc),
                        icon = Icons.Filled.Visibility
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    InfoKeyValueRow(
                        label = stringResource(R.string.about_goal_title),
                        value = stringResource(R.string.about_goal_desc),
                        icon = Icons.Filled.Info
                    )
                }
            }

            // Target audiences
            item {
                PharmaCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = stringResource(R.string.about_audiences_title),
                        icon = Icons.Filled.Groups
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ShowcaseDemoDataSource.targetAudiences.forEach { audience ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small,
                                color = PharmaTheme.extendedColors.subtleSurface
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = audience.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = audience.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Future Vision Roadmap
            item {
                PharmaCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = stringResource(R.string.about_roadmap_title),
                        subtitle = stringResource(R.string.about_roadmap_subtitle),
                        icon = Icons.Filled.Route
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ShowcaseDemoDataSource.roadmapPhases.forEach { phase ->
                            val dotColor = when {
                                phase.isCurrent -> MaterialTheme.colorScheme.primary
                                phase.isCompleted -> MaterialTheme.colorScheme.secondary
                                else -> PharmaTheme.extendedColors.divider
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${phase.phaseCode} — ${phase.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = if (phase.isCurrent) FontWeight.Bold else FontWeight.SemiBold
                                        )
                                        if (phase.isCurrent) {
                                            StatusBadge(
                                                label = stringResource(R.string.about_phase_current_badge),
                                                tone = BadgeTone.SUCCESS
                                            )
                                        }
                                    }
                                    Text(
                                        text = phase.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Lightweight local display preferences (DataStore Preferences)
            item {
                PharmaCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.about_prefs_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.about_prefs_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeChoiceChip(
                            label = stringResource(R.string.theme_system),
                            icon = Icons.Filled.SettingsBrightness,
                            selected = themePreference == ThemePreference.SYSTEM,
                            onClick = { onSelectTheme(ThemePreference.SYSTEM) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("about_theme_system")
                        )
                        ThemeChoiceChip(
                            label = stringResource(R.string.theme_light),
                            icon = Icons.Filled.LightMode,
                            selected = themePreference == ThemePreference.LIGHT,
                            onClick = { onSelectTheme(ThemePreference.LIGHT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("about_theme_light")
                        )
                        ThemeChoiceChip(
                            label = stringResource(R.string.theme_dark),
                            icon = Icons.Filled.DarkMode,
                            selected = themePreference == ThemePreference.DARK,
                            onClick = { onSelectTheme(ThemePreference.DARK) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("about_theme_dark")
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                R.string.explorer_progress_format,
                                exploredCount,
                                totalSections
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onResetExploration,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, PharmaTheme.extendedColors.divider),
                            modifier = Modifier.testTag("about_reset_progress_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.about_reset_progress_action),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // Explicit offline & promotional disclaimer
            item {
                PharmaCard(
                    containerColor = PharmaTheme.extendedColors.warningContainer.copy(alpha = 0.45f),
                    borderColor = PharmaTheme.extendedColors.warning.copy(alpha = 0.30f)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PharmaTheme.extendedColors.cardSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = PharmaTheme.extendedColors.warning,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.about_disclaimer_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.about_disclaimer_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(spacing.xs))
            }
        }
    }
}

@Composable
private fun ThemeChoiceChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = PharmaTheme.extendedColors.successContainer,
            selectedLabelColor = MaterialTheme.colorScheme.primary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
        ),
        modifier = modifier
    )
}
