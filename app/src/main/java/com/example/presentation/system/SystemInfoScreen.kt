package com.example.presentation.system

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schema
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.components.BadgeTone
import com.example.core.components.InfoKeyValueRow
import com.example.core.components.PharmaCard
import com.example.core.components.SectionHeader
import com.example.core.components.StatusBadge
import com.example.core.di.AppContainer
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.ArchitectureLayerInfo
import com.example.domain.model.LayerStatus

@Composable
fun SystemInfoRoute(appContainer: AppContainer) {
    val viewModel: SystemInfoViewModel = viewModel(
        factory = SystemInfoViewModel.Factory(
            initializeFoundation = appContainer.initializeFoundationUseCase,
            observeFoundationStatus = appContainer.observeFoundationStatusUseCase
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SystemInfoScreen(
        uiState = uiState,
        onRefresh = viewModel::refreshDatabaseStatus
    )
}

@Composable
fun SystemInfoScreen(
    uiState: SystemInfoUiState,
    onRefresh: () -> Unit,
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
                .testTag("system_screen_list"),
            contentPadding = PaddingValues(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.system_screen_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.system_screen_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("system_refresh_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_status),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            when (uiState) {
                SystemInfoUiState.Loading -> {
                    item(key = "loading") {
                        PharmaCard(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                is SystemInfoUiState.Error -> {
                    item(key = "error") {
                        PharmaCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = PharmaTheme.extendedColors.criticalContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = PharmaTheme.extendedColors.critical
                                )
                                Text(
                                    text = stringResource(R.string.error_generic_prefix, uiState.message),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PharmaTheme.extendedColors.onCriticalContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(spacing.sm))
                            OutlinedButton(onClick = onRefresh) {
                                Text(text = stringResource(R.string.action_retry))
                            }
                        }
                    }
                }

                is SystemInfoUiState.Ready -> {
                    item(key = "room_db_card") {
                        PharmaCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.system_db_card_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                StatusBadge(
                                    label = if (uiState.snapshot.isDatabaseReady) "نشطة" else "قيد التهيئة",
                                    tone = if (uiState.snapshot.isDatabaseReady) BadgeTone.SUCCESS else BadgeTone.WARNING,
                                    icon = Icons.Filled.CheckCircle
                                )
                            }
                            Spacer(modifier = Modifier.height(spacing.md))

                            InfoKeyValueRow(
                                label = stringResource(R.string.system_db_name_label),
                                value = uiState.snapshot.databaseName,
                                icon = Icons.Filled.Storage
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = spacing.sm),
                                color = PharmaTheme.extendedColors.divider
                            )
                            InfoKeyValueRow(
                                label = stringResource(R.string.system_db_journal_label),
                                value = stringResource(R.string.system_db_journal_value),
                                icon = Icons.Filled.DataObject
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = spacing.sm),
                                color = PharmaTheme.extendedColors.divider
                            )
                            InfoKeyValueRow(
                                label = stringResource(R.string.system_db_migration_label),
                                value = stringResource(R.string.system_db_migration_value),
                                icon = Icons.Filled.Schema
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = spacing.sm),
                                color = PharmaTheme.extendedColors.divider
                            )
                            InfoKeyValueRow(
                                label = stringResource(R.string.system_db_tables_label),
                                value = stringResource(R.string.system_db_tables_value),
                                icon = Icons.Filled.TableChart
                            )
                        }
                    }

                    item(key = "offline_policy") {
                        SectionHeader(
                            title = stringResource(R.string.system_policy_section_title),
                            icon = Icons.Filled.Security
                        )
                        Spacer(modifier = Modifier.height(spacing.sm))
                        PharmaCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = PharmaTheme.extendedColors.successContainer,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudOff,
                                    contentDescription = stringResource(R.string.cd_offline_status),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(R.string.system_policy_offline_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PharmaTheme.extendedColors.onSuccessContainer
                                    )
                                    Text(
                                        text = stringResource(R.string.system_policy_offline_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PharmaTheme.extendedColors.onSuccessContainer
                                    )
                                }
                            }
                        }
                    }

                    item(key = "layers_header") {
                        SectionHeader(
                            title = stringResource(R.string.system_layers_section_title),
                            subtitle = stringResource(R.string.system_layers_section_subtitle),
                            icon = Icons.Filled.AccountTree
                        )
                    }

                    items(items = uiState.layers, key = { it.id }) { layer ->
                        ArchitectureLayerCard(layer = layer)
                    }

                    item(key = "metadata_header") {
                        SectionHeader(
                            title = stringResource(R.string.system_metadata_section_title),
                            icon = Icons.Filled.DataObject
                        )
                    }

                    item(key = "metadata_entries") {
                        PharmaCard(modifier = Modifier.fillMaxWidth()) {
                            if (uiState.snapshot.metadataEntries.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.system_metadata_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                uiState.snapshot.metadataEntries.forEachIndexed { index, entry ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = spacing.xs),
                                            color = PharmaTheme.extendedColors.divider
                                        )
                                    }
                                    InfoKeyValueRow(
                                        label = entry.key,
                                        value = entry.value
                                    )
                                }
                            }
                        }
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
private fun ArchitectureLayerCard(layer: ArchitectureLayerInfo) {
    val badgeTone = when (layer.status) {
        LayerStatus.ACTIVE -> BadgeTone.SUCCESS
        LayerStatus.READY_FOR_SCHEMA -> BadgeTone.WARNING
    }
    val badgeLabel = when (layer.status) {
        LayerStatus.ACTIVE -> "مفعّلة"
        LayerStatus.READY_FOR_SCHEMA -> "جاهزة للمخطط"
    }

    PharmaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = layer.titleAr,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            StatusBadge(label = badgeLabel, tone = badgeTone)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = layer.packageName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = layer.responsibilityAr,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
