package com.rootmypoco.munch.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuOpen
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private fun M3Destination.selectedIcon(): ImageVector = when (this) {
    M3Destination.SESSION -> Icons.Rounded.Bolt
    M3Destination.DIAGNOSTICS -> Icons.Rounded.VerifiedUser
    M3Destination.HISTORY -> Icons.Rounded.History
    M3Destination.SETTINGS -> Icons.Rounded.Settings
}

private fun M3Destination.unselectedIcon(): ImageVector = when (this) {
    M3Destination.SESSION -> Icons.Outlined.Bolt
    M3Destination.DIAGNOSTICS -> Icons.Outlined.VerifiedUser
    M3Destination.HISTORY -> Icons.Outlined.History
    M3Destination.SETTINGS -> Icons.Outlined.Settings
}

data class CanonicalFabState(
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean,
    val loading: Boolean,
    val destructive: Boolean,
    val onClick: () -> Unit,
)

/**
 * Single root Material 3 Adaptive Scaffold guaranteeing zero overlap across Compact, Medium, and Expanded viewports.
 * Hosts one TopAppBar (with global Search), one adaptive NavigationBar/NavigationRail, one ExtendedFAB, and one SnackbarHost.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RootMyPocoScaffold(
    destination: M3Destination,
    onSelectDestination: (M3Destination) -> Unit,
    fabState: CanonicalFabState,
    snackbarHostState: SnackbarHostState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchResults: List<M3SearchResult>,
    onSearchResultClick: (M3SearchResult) -> Unit,
    sessionBadgeActive: Boolean,
    flaggedChecksCount: Int,
    canRefreshDiagnostics: Boolean,
    diagnosticsLoading: Boolean,
    onRefreshDiagnostics: () -> Unit,
    onSaveScreenshot: () -> Unit,
    deviceStatusLabel: String,
    content: @Composable (WindowWidthClass, PaddingValues) -> Unit,
) {
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var railExpanded by rememberSaveable { mutableStateOf(true) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        val widthClass = WindowWidthClass.fromWidthDp(maxWidth.value.toInt())
        val chrome = navChromeFor(widthClass, railExpanded)
        val railWidth by animateDpAsState(
            targetValue = if (chrome == NavChromeKind.EXPANDED_RAIL) 224.dp else 80.dp,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "railWidth",
        )

        Row(modifier = Modifier.fillMaxSize()) {
            if (chrome != NavChromeKind.BOTTOM_BAR) {
                AdaptiveNavigationRail(
                    destination = destination,
                    expanded = chrome == NavChromeKind.EXPANDED_RAIL,
                    canToggleExpand = widthClass == WindowWidthClass.EXPANDED,
                    onToggleExpand = { railExpanded = !railExpanded },
                    onSelectDestination = onSelectDestination,
                    fabState = fabState,
                    sessionBadgeActive = sessionBadgeActive,
                    flaggedChecksCount = flaggedChecksCount,
                    modifier = Modifier
                        .width(railWidth)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    if (searchOpen) {
                        M3InlineSearchBar(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            onClose = {
                                onSearchQueryChange("")
                                searchOpen = false
                            },
                        )
                    } else {
                        TopAppBar(
                            title = {
                                Text(
                                    text = destination.topBarTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            actions = {
                                if (destination == M3Destination.DIAGNOSTICS) {
                                    IconButton(
                                        onClick = onRefreshDiagnostics,
                                        enabled = canRefreshDiagnostics && !diagnosticsLoading,
                                    ) {
                                        if (diagnosticsLoading) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh diagnostics")
                                        }
                                    }
                                }
                                IconButton(onClick = onSaveScreenshot) {
                                    Icon(Icons.Rounded.PhotoCamera, contentDescription = "Save long screenshot")
                                }
                                IconButton(onClick = { searchOpen = true }) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Search")
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(end = 12.dp),
                                ) {
                                    Text(
                                        text = deviceStatusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                titleContentColor = MaterialTheme.colorScheme.onSurface,
                                actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                },
                bottomBar = {
                    if (chrome == NavChromeKind.BOTTOM_BAR) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 0.dp,
                        ) {
                            M3Destination.entries.forEach { item ->
                                val selected = item == destination
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectDestination(item) },
                                    icon = {
                                        NavItemIconWithBadge(item, selected, sessionBadgeActive, flaggedChecksCount)
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (chrome == NavChromeKind.BOTTOM_BAR && destination != M3Destination.SETTINGS) {
                        CanonicalExtendedFab(fabState = fabState, expanded = true)
                    }
                },
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = MaterialTheme.shapes.medium,
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            actionColor = MaterialTheme.colorScheme.inversePrimary,
                        )
                    }
                },
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    content(widthClass, innerPadding)

                    androidx.compose.animation.AnimatedVisibility(
                        visible = searchOpen && searchQuery.isNotBlank(),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            if (searchResults.isEmpty()) {
                                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.TopCenter) {
                                    Text(
                                        text = "No matches for \"$searchQuery\"",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(searchResults, key = { it.id }) { hit ->
                                        Surface(
                                            onClick = {
                                                onSearchResultClick(hit)
                                                onSearchQueryChange("")
                                                searchOpen = false
                                            },
                                            shape = MaterialTheme.shapes.large,
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                        ) {
                                            ListItem(
                                                headlineContent = { Text(hit.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                supportingContent = { Text(hit.subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                                                trailingContent = {
                                                    Text(
                                                        text = hit.destination.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                },
                                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdaptiveNavigationRail(
    destination: M3Destination,
    expanded: Boolean,
    canToggleExpand: Boolean,
    onToggleExpand: () -> Unit,
    onSelectDestination: (M3Destination) -> Unit,
    fabState: CanonicalFabState,
    sessionBadgeActive: Boolean,
    flaggedChecksCount: Int,
    modifier: Modifier = Modifier,
) {
    if (!expanded) {
        NavigationRail(
            modifier = modifier.windowInsetsPadding(WindowInsets.safeDrawing),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            header = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                ) {
                    if (canToggleExpand) {
                        IconButton(onClick = onToggleExpand) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Expand navigation")
                        }
                    }
                    CanonicalExtendedFab(fabState = fabState, expanded = false)
                }
            },
        ) {
            M3Destination.entries.forEach { item ->
                val selected = item == destination
                NavigationRailItem(
                    selected = selected,
                    onClick = { onSelectDestination(item) },
                    icon = { NavItemIconWithBadge(item, selected, sessionBadgeActive, flaggedChecksCount) },
                    label = { Text(item.label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleExpand) {
                    Icon(Icons.Rounded.MenuOpen, contentDescription = "Collapse navigation")
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "RootMyPoco",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
            Box(Modifier.padding(vertical = 4.dp)) {
                CanonicalExtendedFab(fabState = fabState, expanded = true, modifier = Modifier.fillMaxWidth())
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 4.dp))
            M3Destination.entries.forEach { item ->
                val selected = item == destination
                Surface(
                    onClick = { onSelectDestination(item) },
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        NavItemIconWithBadge(item, selected, sessionBadgeActive, flaggedChecksCount)
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavItemIconWithBadge(
    destination: M3Destination,
    selected: Boolean,
    sessionBadgeActive: Boolean,
    flaggedChecksCount: Int,
) {
    val icon = if (selected) destination.selectedIcon() else destination.unselectedIcon()
    when {
        destination == M3Destination.SESSION && sessionBadgeActive -> BadgedBox(badge = { Badge() }) {
            Icon(icon, contentDescription = destination.label)
        }
        destination == M3Destination.DIAGNOSTICS && flaggedChecksCount > 0 -> BadgedBox(
            badge = { Badge { Text(flaggedChecksCount.toString()) } },
        ) {
            Icon(icon, contentDescription = destination.label)
        }
        else -> Icon(icon, contentDescription = destination.label)
    }
}

@Composable
private fun CanonicalExtendedFab(
    fabState: CanonicalFabState,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor = when {
        !fabState.enabled -> MaterialTheme.colorScheme.surfaceContainerHighest
        fabState.destructive -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = when {
        !fabState.enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        fabState.destructive -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val iconContent: @Composable () -> Unit = {
        if (fabState.loading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = contentColor)
        } else {
            Icon(fabState.icon, contentDescription = fabState.label)
        }
    }
    if (expanded) {
        ExtendedFloatingActionButton(
            onClick = { if (!fabState.loading) fabState.onClick() },
            modifier = modifier,
            containerColor = containerColor,
            contentColor = contentColor,
            icon = iconContent,
            text = { Text(fabState.label, maxLines = 1) },
        )
    } else {
        FloatingActionButton(
            onClick = { if (!fabState.loading) fabState.onClick() },
            modifier = modifier,
            containerColor = containerColor,
            contentColor = contentColor,
            content = iconContent,
        )
    }
}

@Composable
private fun M3InlineSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .height(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Close search")
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search checks, actions, logs, settings…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                }
            }
        }
    }
}

fun buildCanonicalFabState(
    running: Boolean,
    sessionVerified: Boolean,
    compatible: Boolean,
    bridgeGranted: Boolean,
    onRequestRun: () -> Unit,
    onRequestReboot: () -> Unit,
    onBlockedHint: () -> Unit,
): CanonicalFabState = when {
    running -> CanonicalFabState(
        label = "Running…",
        icon = Icons.Rounded.Bolt,
        enabled = false,
        loading = true,
        destructive = false,
        onClick = {},
    )
    sessionVerified -> CanonicalFabState(
        label = "Reboot",
        icon = Icons.Rounded.RestartAlt,
        enabled = bridgeGranted,
        loading = false,
        destructive = true,
        onClick = if (bridgeGranted) onRequestReboot else onBlockedHint,
    )
    else -> CanonicalFabState(
        label = "Run root",
        icon = Icons.Rounded.PlayArrow,
        enabled = compatible && bridgeGranted,
        loading = false,
        destructive = false,
        onClick = if (compatible && bridgeGranted) onRequestRun else onBlockedHint,
    )
}
