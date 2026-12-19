package com.example.presentation.identity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.components.BadgeTone
import com.example.core.components.PharmaCard
import com.example.core.components.SectionHeader
import com.example.core.components.StatusBadge
import com.example.designsystem.theme.PharmaTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignIdentityScreen(modifier: Modifier = Modifier) {
    val spacing = PharmaTheme.spacing
    val colors = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = spacing.maxContentWidth)
                .testTag("identity_screen_list"),
            contentPadding = PaddingValues(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.identity_screen_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.onBackground
                    )
                    Text(
                        text = stringResource(R.string.identity_screen_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            item(key = "palette") {
                SectionHeader(
                    title = stringResource(R.string.identity_colors_title),
                    subtitle = stringResource(R.string.identity_colors_subtitle),
                    icon = Icons.Filled.Palette
                )
                Spacer(modifier = Modifier.height(spacing.sm))

                PharmaCard(modifier = Modifier.fillMaxWidth()) {
                    ColorSwatchRow(
                        label = stringResource(R.string.identity_color_primary),
                        hex = "#0F5132",
                        color = colors.primary
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = spacing.xs), color = extended.divider)
                    ColorSwatchRow(
                        label = stringResource(R.string.identity_color_secondary),
                        hex = "#2E7D5B",
                        color = colors.secondary
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = spacing.xs), color = extended.divider)
                    ColorSwatchRow(
                        label = stringResource(R.string.identity_color_surface),
                        hex = "#FFFFFF",
                        color = extended.cardSurface,
                        bordered = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = spacing.xs), color = extended.divider)
                    ColorSwatchRow(
                        label = stringResource(R.string.identity_color_surface_variant),
                        hex = "#DCE3DE",
                        color = extended.divider,
                        bordered = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = spacing.xs), color = extended.divider)
                    ColorSwatchRow(
                        label = stringResource(R.string.identity_color_warning),
                        hex = "#D97706",
                        color = extended.warning
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = spacing.xs), color = extended.divider)
                    ColorSwatchRow(
                        label = stringResource(R.string.identity_color_error),
                        hex = "#C62828",
                        color = extended.critical
                    )
                }
            }

            item(key = "typography") {
                SectionHeader(
                    title = stringResource(R.string.identity_typography_title),
                    subtitle = stringResource(R.string.identity_typography_subtitle),
                    icon = Icons.Filled.TextFields
                )
                Spacer(modifier = Modifier.height(spacing.sm))

                PharmaCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.identity_type_headline),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = spacing.sm), color = extended.divider)
                    Text(
                        text = stringResource(R.string.identity_type_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primary
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = spacing.sm), color = extended.divider)
                    Text(
                        text = stringResource(R.string.identity_type_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = spacing.sm), color = extended.divider)
                    Text(
                        text = stringResource(R.string.identity_type_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.secondary
                    )
                }
            }

            item(key = "badges") {
                SectionHeader(
                    title = stringResource(R.string.identity_badges_title),
                    icon = Icons.Filled.Verified
                )
                Spacer(modifier = Modifier.height(spacing.sm))

                PharmaCard(modifier = Modifier.fillMaxWidth()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        StatusBadge(
                            label = stringResource(R.string.identity_badge_normal),
                            tone = BadgeTone.SUCCESS,
                            icon = Icons.Filled.CheckCircle
                        )
                        StatusBadge(
                            label = stringResource(R.string.identity_badge_warning),
                            tone = BadgeTone.WARNING,
                            icon = Icons.Filled.WarningAmber
                        )
                        StatusBadge(
                            label = stringResource(R.string.identity_badge_error),
                            tone = BadgeTone.CRITICAL,
                            icon = Icons.Filled.ErrorOutline
                        )
                        StatusBadge(
                            label = stringResource(R.string.identity_badge_neutral),
                            tone = BadgeTone.NEUTRAL
                        )
                    }
                }
            }

            item(key = "bottom_space") {
                Spacer(modifier = Modifier.height(spacing.sm))
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    hex: String,
    color: Color,
    bordered: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PharmaTheme.spacing.sm)
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(10.dp),
            color = color,
            border = if (bordered) BorderStroke(1.dp, PharmaTheme.extendedColors.divider) else null
        ) {}
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = hex,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
