package com.nexus.launcher.feature.appdrawer

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.common.SearchMatcher
import com.nexus.launcher.core.data.AppCategory
import com.nexus.launcher.core.data.DrawerSortOrder
import com.nexus.launcher.core.data.LaunchableApp
import com.nexus.launcher.core.data.LauncherSettings
import com.nexus.launcher.core.data.SmartSearchKind
import com.nexus.launcher.core.data.SmartSearchResult
import com.nexus.launcher.core.design.NexusCloseButton
import com.nexus.launcher.core.design.NexusMonoStyle
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.theme.LocalNexusThemeSpec

@Composable
fun AppDrawerOverlay(
    visible: Boolean,
    apps: List<LaunchableApp>,
    settings: LauncherSettings,
    searchQuery: String,
    selectedCategory: AppCategory,
    showHiddenOnly: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onCategoryChange: (AppCategory) -> Unit,
    onSortChange: (DrawerSortOrder) -> Unit,
    onToggleShowHidden: () -> Unit,
    onLoadIcon: suspend (String) -> ImageBitmap?,
    onGetCachedIcon: (String) -> ImageBitmap? = { null },
    onLaunchApp: (LaunchableApp) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleDock: (String) -> Unit,
    onToggleHidden: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    smartSearchResults: List<SmartSearchResult> = emptyList(),
    onSmartResultClick: (SmartSearchResult) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var contextApp by remember { mutableStateOf<LaunchableApp?>(null) }

    val visibleApps = remember(
        apps,
        searchQuery,
        selectedCategory,
        showHiddenOnly,
        settings.hiddenPackages,
        settings.sortOrder,
        settings.recentLaunchedPackages,
        settings.favoritePackages
    ) {
        val pool = if (showHiddenOnly) {
            apps.filter { it.packageName in settings.hiddenPackages }
        } else {
            apps.filterNot { it.packageName in settings.hiddenPackages }
        }

        val byCategory = if (selectedCategory == AppCategory.ALL) {
            pool
        } else {
            pool.filter { it.category == selectedCategory }
        }

        val sorted = when (settings.sortOrder) {
            DrawerSortOrder.ALPHA -> byCategory.sortedBy { it.label.lowercase() }
            DrawerSortOrder.CATEGORY -> byCategory.sortedWith(
                compareBy<LaunchableApp> { it.category.label }.thenBy { it.label.lowercase() }
            )
            DrawerSortOrder.RECENT -> {
                val recentIndex = settings.recentLaunchedPackages
                    .withIndex()
                    .associate { (idx, pkg) -> pkg to idx }
                byCategory.sortedWith(
                    compareBy<LaunchableApp> { recentIndex[it.packageName] ?: Int.MAX_VALUE }
                        .thenBy { it.label.lowercase() }
                )
            }
        }

        SearchMatcher.filterAndRank(sorted, searchQuery, settings.favoritePackages)
    }

    val recentApps = remember(apps, settings.recentLaunchedPackages, settings.favoritePackages, settings.hiddenPackages) {
        val byPkg = apps.associateBy { it.packageName }
        val fromRecent = settings.recentLaunchedPackages
            .filterNot { it in settings.hiddenPackages }
            .mapNotNull { byPkg[it] }
        val fallbackFavs = apps.filter {
            it.packageName in settings.favoritePackages && it.packageName !in settings.hiddenPackages
        }
        (if (fromRecent.isNotEmpty()) fromRecent else fallbackFavs).take(4)
    }

    val suggestions = remember(apps, searchQuery, settings.recentSearches) {
        SearchMatcher.buildSuggestions(apps, searchQuery, settings.recentSearches)
    }

    val motion = LocalNexusMotion.current
    val theme = LocalNexusThemeSpec.current
    val borderColor = NexusTokens.borderColor(theme)
    val innerFill = NexusTokens.innerCardFill(theme)
    val searchCardBrush = remember(theme) { NexusTokens.cardSurfaceBrush(theme, 0.84f) }
    val searchBorderBrush = remember(theme, searchQuery.isNotEmpty()) {
        NexusTokens.glassBorderBrush(theme, accentTint = searchQuery.isNotEmpty())
    }
    val activeChipBrush = remember(theme) { NexusTokens.activeTileBrush(theme) }
    val activeChipBorderBrush = remember(theme) { NexusTokens.glassBorderBrush(theme, accentTint = true) }

    AnimatedVisibility(
        visible = visible,
        enter = MotionEngine.drawerEnter(motion.config, motion.systemScale),
        exit = MotionEngine.drawerExit(motion.config, motion.systemScale),
        modifier = modifier
    ) {
        val backdropAlpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.93f else 0.97f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NexusTokens.drawerBackground(theme, backdropAlpha))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .imePadding()
                    .padding(horizontal = NexusTokens.HorizontalPadding)
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                // Header matching demo-drawer-open.png
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (showHiddenOnly) "Hidden Applications" else "Applications",
                            style = MaterialTheme.typography.titleLarge,
                            color = theme.textPrimary
                        )
                        Text(
                            text = "${visibleApps.size} of ${apps.size} installed",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textSecondary
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (settings.hiddenPackages.isNotEmpty() || showHiddenOnly) {
                            IconButton(onClick = onToggleShowHidden, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = if (showHiddenOnly) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (showHiddenOnly) "Show drawer apps" else "View hidden apps",
                                    tint = if (showHiddenOnly) theme.primary else theme.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        NexusCloseButton(onClick = onClose, contentDescription = "Close app drawer")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Floating Search Field (Vietnamese diacritic-insensitive)
                val searchShape = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(searchShape)
                        .background(searchCardBrush)
                        .border(1.dp, searchBorderBrush, searchShape)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = theme.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search apps, packages, shortcuts...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = theme.textPrimary),
                            cursorBrush = SolidColor(theme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    onSubmitSearch(searchQuery)
                                    visibleApps.firstOrNull()?.let { onLaunchApp(it) }
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = theme.textSecondary,
                            modifier = Modifier
                                .size(17.dp)
                                .clickable { onSearchQueryChange("") }
                        )
                    } else {
                        Text(
                            text = "/",
                            style = NexusMonoStyle,
                            color = theme.textSecondary.copy(alpha = 0.65f)
                        )
                    }
                }

                // Suggestions & Recent Searches
                if (suggestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(
                            items = suggestions,
                            key = { "sug_$it" },
                            contentType = { "suggestion_chip" }
                        ) { label ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(NexusTokens.ChipCornerRadius))
                                    .background(innerFill)
                                    .border(1.dp, borderColor, RoundedCornerShape(NexusTokens.ChipCornerRadius))
                                    .clickable {
                                        onSearchQueryChange(label)
                                        onSubmitSearch(label)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = theme.textSecondary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.textPrimary
                                )
                            }
                        }
                        if (searchQuery.isEmpty() && settings.recentSearches.isNotEmpty()) {
                            item {
                                TextButton(onClick = onClearSearchHistory) {
                                    Text(
                                        text = "Clear",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = theme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Smart Search Quick Matches (Settings, Shortcuts, opt-in Contacts)
                val nonAppResults = remember(smartSearchResults, searchQuery) {
                    if (searchQuery.isBlank()) emptyList()
                    else smartSearchResults.filter {
                        it.kind == SmartSearchKind.SHORTCUT ||
                            it.kind == SmartSearchKind.SETTING ||
                            it.kind == SmartSearchKind.CONTACT
                    }.take(4)
                }
                if (nonAppResults.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            items = nonAppResults,
                            key = { it.id },
                            contentType = { "smart_result" }
                        ) { res ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NexusTokens.glassSurface(theme, 0.85f))
                                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                                    .clickable { onSmartResultClick(res) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "${res.kind.label} · ${res.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = theme.primary,
                                    maxLines = 1
                                )
                                Text(
                                    text = res.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Compact Category Tabs + Sort Toggle matching demo-drawer-open.png
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(
                        items = AppCategory.entries,
                        key = { it.name },
                        contentType = { "category_tab" }
                    ) { category ->
                        val active = category == selectedCategory
                        val tabShape = RoundedCornerShape(NexusTokens.ChipCornerRadius)
                        Box(
                            modifier = Modifier
                                .clip(tabShape)
                                .then(
                                    if (active) Modifier.background(activeChipBrush)
                                    else Modifier.background(innerFill)
                                )
                                .then(
                                    if (active) Modifier.border(1.dp, activeChipBorderBrush, tabShape)
                                    else Modifier.border(1.dp, borderColor, tabShape)
                                )
                                .clickable { onCategoryChange(category) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) theme.primary else theme.textSecondary
                            )
                        }
                    }
                    item {
                        val nextSort = when (settings.sortOrder) {
                            DrawerSortOrder.ALPHA -> DrawerSortOrder.RECENT
                            DrawerSortOrder.RECENT -> DrawerSortOrder.CATEGORY
                            DrawerSortOrder.CATEGORY -> DrawerSortOrder.ALPHA
                        }
                        val sortShape = RoundedCornerShape(NexusTokens.ChipCornerRadius)
                        Box(
                            modifier = Modifier
                                .clip(sortShape)
                                .border(1.dp, borderColor, sortShape)
                                .clickable { onSortChange(nextSort) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Sort: ${settings.sortOrder.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.textPrimary
                            )
                        }
                    }
                }

                // Recent 4-column strip separated by hairline divider matching demo-drawer-open.png
                if (recentApps.isNotEmpty() && searchQuery.isEmpty() && selectedCategory == AppCategory.ALL && !showHiddenOnly) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (settings.recentLaunchedPackages.isNotEmpty()) "Recent" else "Favorites",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentApps.forEach { app ->
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                DrawerAppItem(
                                    app = app,
                                    iconSizeDp = settings.drawerIconSizeDp,
                                    showLabel = settings.showDrawerLabels,
                                    onGetCachedIcon = onGetCachedIcon,
                                    onLoadIcon = onLoadIcon,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { contextApp = app }
                                )
                            }
                        }
                        repeat((4 - recentApps.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(thickness = 1.dp, color = borderColor)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Responsive Lazy Application Grid
                if (visibleApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (showHiddenOnly) "No hidden applications" else "No matching applications",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary
                            )
                            Text(
                                text = if (showHiddenOnly) {
                                    "Long-press any app in the drawer to hide it without uninstalling."
                                } else {
                                    "Try another name or reset your search filter."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(settings.drawerColumns.coerceIn(4, 5)),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(
                            items = visibleApps,
                            key = { it.packageName },
                            contentType = { "drawer_app" }
                        ) { app ->
                            DrawerAppItem(
                                app = app,
                                iconSizeDp = settings.drawerIconSizeDp,
                                showLabel = settings.showDrawerLabels,
                                onGetCachedIcon = onGetCachedIcon,
                                onLoadIcon = onLoadIcon,
                                onClick = {
                                    if (searchQuery.isNotBlank()) onSubmitSearch(searchQuery)
                                    onLaunchApp(app)
                                },
                                onLongClick = { contextApp = app }
                            )
                        }
                    }
                }
            }

            // Long-press Context Menu Overlay
            contextApp?.let { target ->
                val isFav = target.packageName in settings.favoritePackages
                val isPinned = target.packageName in settings.dockPackagesOrdered
                val isHidden = target.packageName in settings.hiddenPackages

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NexusTokens.scrimColor(theme))
                        .clickable { contextApp = null },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(NexusTokens.panelBackground(theme, 0.96f))
                            .border(1.dp, borderColor, RoundedCornerShape(24.dp))
                            .clickable(enabled = false) {}
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = target.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.textPrimary
                        )
                        Text(
                            text = "${target.category.label} · ${target.packageName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        ContextActionRow(
                            icon = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            label = if (isFav) "Remove from favorites" else "Add to favorites",
                            onClick = {
                                onToggleFavorite(target.packageName)
                                contextApp = null
                            }
                        )
                        ContextActionRow(
                            icon = Icons.Rounded.PushPin,
                            label = if (isPinned) "Remove from dock" else "Pin to dock",
                            onClick = {
                                onToggleDock(target.packageName)
                                contextApp = null
                            }
                        )
                        ContextActionRow(
                            icon = if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            label = if (isHidden) "Restore to drawer" else "Hide from drawer",
                            onClick = {
                                onToggleHidden(target.packageName)
                                contextApp = null
                            }
                        )
                        ContextActionRow(
                            icon = Icons.Rounded.Info,
                            label = "Application info",
                            onClick = {
                                onOpenAppInfo(target.packageName)
                                contextApp = null
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppItem(
    app: LaunchableApp,
    iconSizeDp: Int,
    showLabel: Boolean,
    onGetCachedIcon: (String) -> ImageBitmap?,
    onLoadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    var icon by remember(app.packageName) { mutableStateOf(onGetCachedIcon(app.packageName)) }
    LaunchedEffect(app.packageName) {
        if (icon == null) {
            icon = onLoadIcon(app.packageName)
        }
    }

    val shape = RoundedCornerShape((iconSizeDp * 0.30f).dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconSizeDp.dp)
                .clip(shape)
                .background(NexusTokens.innerCardFill(theme))
                .border(1.dp, NexusTokens.borderColor(theme), shape),
            contentAlignment = Alignment.Center
        ) {
            val loadedIcon = icon
            if (loadedIcon != null) {
                Image(
                    bitmap = loadedIcon,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = app.label.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary
                )
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelSmall,
                color = theme.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ContextActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NexusTokens.innerCardFill(theme))
            .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(NexusTokens.activeTileFill(theme)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = theme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = theme.textPrimary
        )
    }
}
