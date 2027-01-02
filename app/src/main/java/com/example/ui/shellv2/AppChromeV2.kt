package com.example.ui.shellv2

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaTheme
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.PharmaCountPill

/**
 * Unified top status bar for PharmacyShellV2.
 * Surfaces active track/destination, live shift status, demo environment indicator,
 * active demo user switcher, global search, and live notifications bell.
 */
@Composable
fun UnifiedStatusBarV2(
    currentDestination: PharmacyDestination,
    shellUiState: PharmacyShellUiState,
    isCompact: Boolean,
    isExpanded: Boolean,
    onLeadingAction: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenShifts: () -> Unit,
    onOpenSessionSwitcher: () -> Unit,
    onOpenEnvironmentControls: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    Surface(
        color = extended.elevatedSurface,
        tonalElevation = PharmaTheme.elevation.flat,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .testTag("v2_top_status_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .padding(horizontal = if (isCompact) 4.dp else 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 6.dp)
            ) {
                IconButton(
                    onClick = onLeadingAction,
                    modifier = Modifier.testTag("v2_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = if (isExpanded) "طي أو توسيع القائمة الجانبية" else "فتح قائمة المسارات",
                        tint = scheme.onSurface
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp)
                ) {
                    Text(
                        text = currentDestination.track.titleAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isCompact) currentDestination.shortTitleAr else currentDestination.titleAr,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isCompact) {
                    Surface(
                        onClick = onOpenShifts,
                        shape = PharmaTheme.shapes.small,
                        color = if (shellUiState.hasActiveShift) extended.successContainer else extended.warningContainer,
                        border = BorderStroke(
                            PharmaTheme.elevation.hairlineWidth,
                            if (shellUiState.hasActiveShift) scheme.primary.copy(alpha = 0.25f) else extended.warning.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("v2_shift_status_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = if (shellUiState.hasActiveShift) scheme.primary else extended.warning,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = shellUiState.shiftSummaryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (shellUiState.hasActiveShift) extended.onSuccessContainer else extended.onWarningContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Environment / demo badge (keeps ws_demo_badge testTag for V1 contract continuity)
                Surface(
                    onClick = onOpenEnvironmentControls,
                    shape = PharmaTheme.shapes.extraLarge,
                    color = extended.warningContainer,
                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.warning.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 32.dp)
                        .testTag("ws_demo_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (isCompact) 8.dp else 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(extended.warning)
                        )
                        Text(
                            text = if (isCompact) "تجريبي" else "بيئة تجريبية",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = extended.onWarningContainer,
                            maxLines = 1
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("v2_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "البحث العام",
                        tint = scheme.onSurface
                    )
                }

                IconButton(
                    onClick = onOpenAlerts,
                    modifier = Modifier.testTag("v2_alerts_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (shellUiState.alerts.isNotEmpty()) {
                                Badge(containerColor = scheme.error, contentColor = scheme.onError) {
                                    Text(shellUiState.alerts.size.toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "مركز الإشعارات",
                            tint = scheme.onSurface
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSessionSwitcher,
                    modifier = Modifier.testTag("v2_session_user_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountCircle,
                        contentDescription = "تبديل المستخدم النشط: ${shellUiState.activeActorName}",
                        tint = scheme.primary
                    )
                }
            }
            HorizontalDivider(color = extended.divider)
        }
    }
}

/**
 * Horizontal pill bar showing sibling destinations inside the active track
 * so pharmacists experience one connected operating environment.
 */
@Composable
fun TrackDestinationStrip(
    track: PharmacyTrack,
    currentDestination: PharmacyDestination,
    badgeCountFor: (PharmacyDestination) -> Int,
    onSelectDestination: (PharmacyDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val destinations = remember(track) { track.destinations }
    if (destinations.size <= 1) return
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    Surface(
        color = scheme.background,
        modifier = modifier
            .fillMaxWidth()
            .testTag("v2_track_subnav_strip")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEach { dest ->
                    val selected = dest == currentDestination
                    val badge = badgeCountFor(dest)
                    Surface(
                        onClick = { onSelectDestination(dest) },
                        shape = PharmaTheme.shapes.extraLarge,
                        color = if (selected) extended.successContainer else extended.cardSurface,
                        border = BorderStroke(
                            width = if (selected) 1.dp else PharmaTheme.elevation.hairlineWidth,
                            color = if (selected) scheme.primary.copy(alpha = 0.45f) else extended.divider
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 38.dp)
                            .testTag(dest.testTag)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = null,
                                tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = dest.shortTitleAr,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) scheme.primary else scheme.onSurface,
                                maxLines = 1
                            )
                            if (badge > 0) {
                                PharmaCountPill(
                                    text = badge.toString(),
                                    tone = if (selected) BusinessStatusTone.SUCCESS else BusinessStatusTone.INFO
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = extended.divider.copy(alpha = 0.65f))
        }
    }
}

/**
 * Compact (<600dp) bottom navigation bar anchored to the 4 approved tracks + "All".
 */
@Composable
fun CompactTrackBottomBar(
    currentTrack: PharmacyTrack,
    badgeCountFor: (PharmacyTrack) -> Int,
    onSelectTrack: (PharmacyTrack) -> Unit,
    onOpenAllDestinations: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    NavigationBar(
        containerColor = extended.elevatedSurface,
        tonalElevation = PharmaTheme.elevation.flat,
        windowInsets = WindowInsets.navigationBars,
        modifier = modifier.testTag("v2_compact_bottom_bar")
    ) {
        PharmacyTrack.entries.forEach { track ->
            val selected = currentTrack == track
            val badge = badgeCountFor(track)
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTrack(track) },
                icon = {
                    BadgedBox(
                        badge = {
                            if (badge > 0) {
                                Badge { Text(badge.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (selected) track.selectedIcon else track.unselectedIcon,
                            contentDescription = track.titleAr,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                label = {
                    Text(
                        text = track.shortTitleAr,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = scheme.primary,
                    selectedTextColor = scheme.primary,
                    indicatorColor = extended.successContainer,
                    unselectedIconColor = scheme.onSurfaceVariant,
                    unselectedTextColor = scheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag(track.testTag)
            )
        }
        NavigationBarItem(
            selected = false,
            onClick = onOpenAllDestinations,
            icon = {
                Icon(
                    imageVector = Icons.Filled.Apps,
                    contentDescription = "كل الوجهات والمسارات",
                    modifier = Modifier.size(22.dp)
                )
            },
            label = { Text("الكل", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = scheme.primary,
                selectedTextColor = scheme.primary,
                indicatorColor = extended.successContainer,
                unselectedIconColor = scheme.onSurfaceVariant,
                unselectedTextColor = scheme.onSurfaceVariant
            ),
            modifier = Modifier.testTag("v2_bottom_all_button")
        )
    }
}

/**
 * Medium (600–839dp) RTL navigation rail anchored to the 4 approved tracks + "All".
 */
@Composable
fun MediumTrackRail(
    currentTrack: PharmacyTrack,
    badgeCountFor: (PharmacyTrack) -> Int,
    onSelectTrack: (PharmacyTrack) -> Unit,
    onOpenAllDestinations: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    NavigationRail(
        containerColor = extended.cardSurface,
        modifier = modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("v2_medium_rail")
    ) {
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(PharmaTheme.shapes.small)
                .background(scheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.LocalPharmacy,
                contentDescription = "Pharmacy OS",
                tint = scheme.onPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        PharmacyTrack.entries.forEach { track ->
            val selected = currentTrack == track
            val badge = badgeCountFor(track)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTrack(track) },
                icon = {
                    BadgedBox(
                        badge = {
                            if (badge > 0) {
                                Badge { Text(badge.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (selected) track.selectedIcon else track.unselectedIcon,
                            contentDescription = track.titleAr,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                label = {
                    Text(
                        text = track.shortTitleAr,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = scheme.primary,
                    selectedTextColor = scheme.primary,
                    indicatorColor = extended.successContainer,
                    unselectedIconColor = scheme.onSurfaceVariant,
                    unselectedTextColor = scheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag(track.testTag)
            )
        }
        Spacer(Modifier.height(8.dp))
        NavigationRailItem(
            selected = false,
            onClick = onOpenAllDestinations,
            icon = { Icon(Icons.Filled.Apps, contentDescription = "كل الوجهات والمسارات") },
            label = { Text("الكل", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = scheme.primary,
                selectedTextColor = scheme.primary,
                indicatorColor = extended.successContainer,
                unselectedIconColor = scheme.onSurfaceVariant,
                unselectedTextColor = scheme.onSurfaceVariant
            ),
            modifier = Modifier.testTag("v2_rail_all_button")
        )
    }
}

/**
 * Expanded (>=840dp) persistent collapsible RTL sidebar grouped cleanly by the 4 approved tracks.
 */
@Composable
fun ExpandedTrackSidebar(
    currentDestination: PharmacyDestination,
    expanded: Boolean,
    shellUiState: PharmacyShellUiState,
    badgeCountFor: (PharmacyDestination) -> Int,
    onSelectDestination: (PharmacyDestination) -> Unit,
    onOpenSessionSwitcher: () -> Unit,
    onSwitchSystem: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .width(if (expanded) 260.dp else 78.dp)
            .fillMaxHeight()
            .background(extended.cardSurface)
            .animateContentSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("v2_expanded_sidebar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(PharmaTheme.shapes.small)
                    .background(scheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalPharmacy,
                    contentDescription = "شعار Pharmacy OS",
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (expanded) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pharmacy OS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "نظام التشغيل المتكامل للصيدلية",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        HorizontalDivider(color = extended.divider)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            PharmacyTrack.entries.forEach { track ->
                if (expanded) {
                    Text(
                        text = track.titleAr,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                } else {
                    Spacer(Modifier.height(6.dp))
                }
                track.destinations.forEach { dest ->
                    SidebarDestinationItemV2(
                        destination = dest,
                        selected = currentDestination == dest,
                        expanded = expanded,
                        badgeCount = badgeCountFor(dest),
                        fallbackTagPrefix = "v2_sidebar",
                        onClick = { onSelectDestination(dest) }
                    )
                }
            }
        }

        HorizontalDivider(color = extended.divider)
        Surface(
            onClick = onOpenSessionSwitcher,
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("v2_sidebar_user_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountCircle,
                    contentDescription = "تبديل المستخدم النشط",
                    tint = scheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                if (expanded) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = shellUiState.activeActorName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${shellUiState.activeActorRole} • محاكاة محلية",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (onSwitchSystem != null) {
            HorizontalDivider(color = extended.divider)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                OutlinedButton(
                    onClick = onSwitchSystem,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ws_sidebar_switch_system")
                ) {
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    if (expanded) {
                        Spacer(Modifier.width(6.dp))
                        Text("تبديل النظام", maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * Full track-grouped drawer content for Compact & Medium screens.
 */
@Composable
fun TrackDrawerContent(
    currentDestination: PharmacyDestination,
    shellUiState: PharmacyShellUiState,
    badgeCountFor: (PharmacyDestination) -> Int,
    onSelectDestination: (PharmacyDestination) -> Unit,
    onOpenSessionSwitcher: () -> Unit,
    onSwitchSystem: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(PharmaTheme.shapes.small)
                    .background(scheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalPharmacy,
                    contentDescription = "Pharmacy OS",
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pharmacy OS",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary
                )
                Text(
                    text = "نظام التشغيل المتكامل للصيدلية",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
        Surface(
            onClick = onOpenSessionSwitcher,
            shape = PharmaTheme.shapes.small,
            color = extended.cardSurface,
            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("v2_drawer_user_card")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = scheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(shellUiState.activeActorName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${shellUiState.activeActorRole} • بدون مصادقة حقيقية", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        HorizontalDivider(color = extended.divider, modifier = Modifier.padding(vertical = 4.dp))

        PharmacyTrack.entries.forEach { track ->
            Text(
                text = track.titleAr,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
            track.destinations.forEach { dest ->
                SidebarDestinationItemV2(
                    destination = dest,
                    selected = currentDestination == dest,
                    expanded = true,
                    badgeCount = badgeCountFor(dest),
                    fallbackTagPrefix = "v2_drawer",
                    onClick = { onSelectDestination(dest) }
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        BusinessStatusChip(
            label = if (shellUiState.isDataConsistent) "البيانات الداخلية متسقة • ذاكرة محلية" else "يوجد ${shellUiState.invariantsViolations.size} ملاحظة اتساق",
            tone = if (shellUiState.isDataConsistent) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        if (onSwitchSystem != null) {
            HorizontalDivider(color = extended.divider, modifier = Modifier.padding(vertical = 6.dp))
            OutlinedButton(
                onClick = onSwitchSystem,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ws_drawer_switch_system")
            ) {
                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تبديل النظام (البوابة)", maxLines = 1)
            }
        }
    }
}

@Composable
private fun SidebarDestinationItemV2(
    destination: PharmacyDestination,
    selected: Boolean,
    expanded: Boolean,
    badgeCount: Int,
    fallbackTagPrefix: String,
    onClick: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bg by animateColorAsState(
        targetValue = when {
            selected -> extended.successContainer
            hovered -> extended.hoverSurface.copy(alpha = 0.7f)
            else -> Color.Transparent
        },
        animationSpec = tween(PharmaMotion.FAST_MS),
        label = "v2_nav_bg"
    )
    val fg = if (selected) scheme.primary else scheme.onSurfaceVariant

    Surface(
        shape = PharmaTheme.shapes.small,
        color = bg,
        border = if (selected) BorderStroke(1.dp, scheme.primary.copy(alpha = 0.22f)) else null,
        tonalElevation = PharmaTheme.elevation.flat,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(PharmaTheme.shapes.small)
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = ripple(), onClick = onClick)
            .testTag(destination.legacyNavTag ?: "${fallbackTagPrefix}_${destination.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center
        ) {
            if (selected && expanded) {
                Box(
                    modifier = Modifier
                        .width(PharmaTheme.elevation.activeIndicatorWidth)
                        .height(22.dp)
                        .background(scheme.primary, PharmaTheme.shapes.extraSmall)
                )
            }
            Icon(
                imageVector = destination.icon,
                contentDescription = destination.titleAr,
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
            if (expanded) {
                Text(
                    text = destination.shortTitleAr,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (badgeCount > 0) {
                    PharmaCountPill(
                        text = badgeCount.toString(),
                        tone = if (selected) BusinessStatusTone.SUCCESS else null
                    )
                }
            }
        }
    }
}
