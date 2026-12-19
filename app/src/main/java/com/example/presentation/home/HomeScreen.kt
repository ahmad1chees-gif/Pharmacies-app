package com.example.presentation.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.components.ActionNavigationCard
import com.example.core.components.BadgeTone
import com.example.core.components.InfoKeyValueRow
import com.example.core.components.PharmaCard
import com.example.core.components.SectionHeader
import com.example.core.components.StatusBadge
import com.example.core.di.AppContainer
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.FoundationSnapshot
import com.example.domain.model.FutureDomainSlot

@Composable
fun HomeRoute(
    appContainer: AppContainer,
    onNavigateToSystem: () -> Unit,
    onNavigateToIdentity: () -> Unit
) {
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            initializeFoundation = appContainer.initializeFoundationUseCase,
            observeFoundationStatus = appContainer.observeFoundationStatusUseCase
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreen(
        uiState = uiState,
        onRetry = viewModel::retry,
        onNavigateToSystem = onNavigateToSystem,
        onNavigateToIdentity = onNavigateToIdentity
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onRetry: () -> Unit,
    onNavigateToSystem: () -> Unit,
    onNavigateToIdentity: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing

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
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item(key = "hero_welcome") {
                HeroWelcomeCard()
            }

            item(key = "foundation_status") {
                SectionHeader(
                    title = stringResource(R.string.home_foundation_section_title),
                    subtitle = stringResource(R.string.home_foundation_section_subtitle),
                    icon = Icons.Filled.Storage
                )
                Spacer(modifier = Modifier.height(spacing.sm))

                AnimatedContent(
                    targetState = uiState,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "foundation_status_transition"
                ) { state ->
                    when (state) {
                        HomeUiState.Loading -> LoadingFoundationCard()
                        is HomeUiState.Ready -> ReadyFoundationCard(snapshot = state.snapshot)
                        is HomeUiState.Error -> ErrorFoundationCard(
                            message = state.message,
                            onRetry = onRetry
                        )
                    }
                }
            }

            item(key = "navigation_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    ActionNavigationCard(
                        title = stringResource(R.string.home_open_system_action),
                        subtitle = stringResource(R.string.system_screen_subtitle),
                        icon = Icons.Filled.AccountTree,
                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = onNavigateToSystem,
                        modifier = Modifier.testTag("home_open_system_button")
                    )
                    ActionNavigationCard(
                        title = stringResource(R.string.home_open_identity_action),
                        subtitle = stringResource(R.string.identity_screen_subtitle),
                        icon = Icons.Filled.Palette,
                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = onNavigateToIdentity,
                        modifier = Modifier.testTag("home_open_identity_button")
                    )
                }
            }

            item(key = "phase_notice") {
                PhaseNoticeBanner()
            }

            if (uiState is HomeUiState.Ready) {
                item(key = "modules_header") {
                    SectionHeader(
                        title = stringResource(R.string.home_modules_section_title),
                        subtitle = stringResource(R.string.home_modules_section_subtitle),
                        icon = Icons.Filled.Layers
                    )
                }

                item(key = "modules_grid") {
                    FutureDomainsGrid(slots = uiState.futureDomainSlots)
                }
            }

            item(key = "bottom_space") {
                Spacer(modifier = Modifier.height(spacing.sm))
            }
        }
    }
}

@Composable
private fun HeroWelcomeCard() {
    val spacing = PharmaTheme.spacing
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_hero_card"),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, PharmaTheme.extendedColors.divider),
        tonalElevation = 0.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_pharma_hero),
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                ),
                                startY = 80f
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_pharma_launcher_fg_1797659518255),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle_ar),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        label = stringResource(R.string.home_offline_pill),
                        tone = BadgeTone.SUCCESS,
                        icon = Icons.Filled.CloudOff
                    )
                    StatusBadge(
                        label = stringResource(R.string.home_rtl_pill),
                        tone = BadgeTone.NEUTRAL,
                        icon = Icons.Filled.Translate
                    )
                }

                Text(
                    text = stringResource(R.string.home_welcome_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = stringResource(R.string.home_welcome_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "${stringResource(R.string.app_phase_badge)}  •  ${stringResource(R.string.app_version_label)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun LoadingFoundationCard() {
    PharmaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PharmaTheme.spacing.sm)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.home_status_initializing),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReadyFoundationCard(snapshot: FoundationSnapshot) {
    val spacing = PharmaTheme.spacing
    PharmaCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_foundation_ready_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StatusBadge(
                label = stringResource(R.string.home_status_ready),
                tone = if (snapshot.isDatabaseReady) BadgeTone.SUCCESS else BadgeTone.WARNING,
                icon = Icons.Filled.CheckCircle
            )
            Text(
                text = stringResource(R.string.system_db_journal_value).substringAfter("(").removeSuffix(")"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(spacing.md))

        InfoKeyValueRow(
            label = stringResource(R.string.home_db_engine_label),
            value = stringResource(R.string.home_db_engine_value),
            icon = Icons.Filled.Storage
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = spacing.sm),
            color = PharmaTheme.extendedColors.divider
        )
        InfoKeyValueRow(
            label = stringResource(R.string.home_schema_version_label),
            value = stringResource(R.string.home_schema_version_format, snapshot.schemaVersion),
            icon = Icons.Filled.AccountTree
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = spacing.sm),
            color = PharmaTheme.extendedColors.divider
        )
        InfoKeyValueRow(
            label = stringResource(R.string.home_cloud_dependency_label),
            value = stringResource(R.string.home_cloud_dependency_value),
            icon = Icons.Filled.Security
        )
    }
}

@Composable
private fun ErrorFoundationCard(
    message: String,
    onRetry: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    PharmaCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = extended.criticalContainer,
        borderColor = extended.critical.copy(alpha = 0.35f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PharmaTheme.spacing.xs)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = extended.critical
            )
            Text(
                text = stringResource(R.string.home_status_error),
                style = MaterialTheme.typography.titleSmall,
                color = extended.onCriticalContainer
            )
        }
        Spacer(modifier = Modifier.height(PharmaTheme.spacing.xs))
        Text(
            text = stringResource(R.string.error_generic_prefix, message),
            style = MaterialTheme.typography.bodySmall,
            color = extended.onCriticalContainer
        )
        Spacer(modifier = Modifier.height(PharmaTheme.spacing.sm))
        Button(
            onClick = onRetry,
            modifier = Modifier.testTag("home_retry_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(text = stringResource(R.string.action_retry))
        }
    }
}

@Composable
private fun PhaseNoticeBanner() {
    val extended = PharmaTheme.extendedColors
    PharmaCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = extended.warningContainer,
        borderColor = extended.warning.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(PharmaTheme.spacing.sm)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = extended.warning,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Text(
                text = stringResource(R.string.home_module_notice),
                style = MaterialTheme.typography.bodySmall,
                color = extended.onWarningContainer,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FutureDomainsGrid(slots: List<FutureDomainSlot>) {
    val spacing = PharmaTheme.spacing
    val rows = slots.chunked(2)

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                pair.forEach { slot ->
                    DomainSlotCard(
                        slot = slot,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DomainSlotCard(
    slot: FutureDomainSlot,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing
    PharmaCard(
        modifier = modifier,
        contentPadding = PaddingValues(spacing.sm),
        containerColor = PharmaTheme.extendedColors.cardSurface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PharmaTheme.extendedColors.subtleSurface),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = slot.orderNumber.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(
                label = stringResource(R.string.home_module_status_reserved),
                tone = BadgeTone.NEUTRAL
            )
        }
        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = slot.titleAr,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = slot.noteAr,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
