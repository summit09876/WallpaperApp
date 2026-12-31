package com.luminawall.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.luminawall.app.model.FamousCategories
import com.luminawall.app.model.WallpaperCategory
import com.luminawall.app.model.WallpaperItem
import com.luminawall.app.model.WallpaperSource
import com.luminawall.app.ui.LuminaUiState
import com.luminawall.app.ui.components.EmptyFeedState
import com.luminawall.app.ui.components.ShimmerWallpaperCard
import com.luminawall.app.ui.components.WallpaperMasonryCard
import com.luminawall.app.ui.components.categoryIcon
import com.luminawall.app.ui.components.parseHexOrDefault
import com.luminawall.app.ui.theme.LuminaColors
import kotlin.math.absoluteValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    state: LuminaUiState,
    onSelectCategory: (WallpaperCategory) -> Unit,
    onSelectSourceFilter: (WallpaperSource?) -> Unit,
    onOpenSourcesManager: () -> Unit,
    onOpenFilters: () -> Unit,
    onResetFilters: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchInput: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    onSurprise: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenPreview: (WallpaperItem, List<WallpaperItem>) -> Unit,
    onToggleFavorite: (WallpaperItem) -> Unit
) {
    val gridState = rememberLazyStaggeredGridState()
    val pullState = rememberPullToRefreshState()
    val focusManager = LocalFocusManager.current
    val favoriteIds = remember(state.favorites) { state.favorites.map { it.id }.toSet() }
    val activeSourceCount = remember(state.sourceSettings) {
        WallpaperSource.entries.count { state.sourceSettings.isEffectivelyEnabled(it) }
    }

    // Smooth ambient background glow tinted to current spotlight or selected category
    val ambientAccent = remember(state.selectedCategory, state.heroItems) {
        state.heroItems.firstOrNull()?.colors?.firstOrNull()?.let {
            parseHexOrDefault(it, state.selectedCategory.accentStart)
        } ?: state.selectedCategory.accentStart
    }

    // Automatic infinite scroll pagination when nearing bottom
    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItems = gridState.layoutInfo.totalItemsCount
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 6 && lastVisible >= totalItems - 5
        }
    }
    LaunchedEffect(shouldLoadMore, state.hasMore, state.isLoadingMore, state.isLoading) {
        if (shouldLoadMore && state.hasMore && !state.isLoadingMore && !state.isLoading) {
            onLoadMore()
        }
    }

    val quickSearchSuggestions = remember {
        listOf("Tokyo Night", "AMOLED Minimal", "Mountains", "Porsche", "Nebula", "Rainy City", "Neon Samurai")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LuminaColors.VoidBlack)
    ) {
        // Subtle ambient top aura
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to ambientAccent.copy(alpha = 0.24f),
                        0.55f to ambientAccent.copy(alpha = 0.06f),
                        1.0f to Color.Transparent
                    )
                )
        )

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            state = pullState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = state.isRefreshing,
                    color = LuminaColors.AuroraCyan,
                    containerColor = LuminaColors.SurfaceElevated,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                )
            },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyVerticalStaggeredGrid(
                state = gridState,
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 114.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalItemSpacing = 11.dp
            ) {
                // Editorial Top Bar
                item(span = StaggeredGridItemSpan.FullLine, key = "header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(top = 12.dp, bottom = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "LuminaWall",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = Color.White
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = LuminaColors.AuroraViolet.copy(alpha = 0.2f),
                                        border = BorderStroke(0.75.dp, LuminaColors.AuroraViolet.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "8K",
                                            color = LuminaColors.AuroraCyan,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "$activeSourceCount sources live · ${state.deviceInfo.widthPx}×${state.deviceInfo.heightPx} tuned",
                                    color = LuminaColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                HeaderIconButton(
                                    icon = if (state.isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                                    contentDescription = "Search wallpapers",
                                    highlighted = state.isSearchActive || state.activeSearchQuery.isNotBlank(),
                                    onClick = { onToggleSearch(!state.isSearchActive) }
                                )
                                Box {
                                    HeaderIconButton(
                                        icon = Icons.Rounded.Tune,
                                        contentDescription = "Filter & Sort",
                                        highlighted = state.activeFilterCount > 0,
                                        onClick = onOpenFilters
                                    )
                                    if (state.activeFilterCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(LuminaColors.AuroraCyan),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = state.activeFilterCount.toString(),
                                                color = Color.Black,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                                HeaderIconButton(
                                    icon = Icons.Rounded.Public,
                                    contentDescription = "Sources",
                                    highlighted = false,
                                    onClick = onOpenSourcesManager
                                )
                            }
                        }

                        // Expandable Search Bar + Quick Suggestions
                        AnimatedVisibility(
                            visible = state.isSearchActive,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.searchQuery,
                                    onValueChange = onSearchInput,
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            "Search cyberpunk, Tokyo, moon, Porsche…",
                                            color = LuminaColors.TextTertiary,
                                            fontSize = 13.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = LuminaColors.AuroraCyan)
                                    },
                                    trailingIcon = {
                                        if (state.searchQuery.isNotBlank()) {
                                            IconButton(onClick = { onSearchInput("") }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = LuminaColors.TextSecondary)
                                            }
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            focusManager.clearFocus()
                                            onSubmitSearch(state.searchQuery)
                                        }
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = LuminaColors.AuroraCyan,
                                        unfocusedBorderColor = LuminaColors.CardBorderStrong,
                                        focusedContainerColor = LuminaColors.SurfaceElevated,
                                        unfocusedContainerColor = LuminaColors.SurfaceElevated,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    items(quickSearchSuggestions) { term ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = LuminaColors.SurfaceGlassLight,
                                            border = BorderStroke(0.75.dp, LuminaColors.CardBorder),
                                            modifier = Modifier.clickable {
                                                focusManager.clearFocus()
                                                onSubmitSearch(term)
                                            }
                                        ) {
                                            Text(
                                                text = term,
                                                color = LuminaColors.TextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Cinematic Spotlight Carousel (hidden while actively searching)
                if (state.activeSearchQuery.isBlank() && state.colorFilter == null && state.heroItems.isNotEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "hero_carousel") {
                        SpotlightCarousel(
                            items = state.heroItems,
                            onPreview = { item -> onOpenPreview(item, state.heroItems + state.wallpapers.filterNot { w -> state.heroItems.any { it.id == w.id } }) }
                        )
                    }
                }

                // Clean Icon-Backed Category Rail
                item(span = StaggeredGridItemSpan.FullLine, key = "category_rail") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(FamousCategories.all, key = { it.id }) { cat ->
                            val selected = state.activeSearchQuery.isBlank() && cat.id == state.selectedCategory.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) cat.accentStart else LuminaColors.SurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) cat.accentEnd.copy(alpha = 0.85f) else LuminaColors.CardBorder
                                ),
                                modifier = Modifier.clickable { onSelectCategory(cat) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(cat.id),
                                        contentDescription = null,
                                        tint = if (selected) Color.White else LuminaColors.TextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = cat.title,
                                        color = if (selected) Color.White else LuminaColors.TextPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact Feed Context Row (Active Status + Source Pills + Surprise Button)
                item(span = StaggeredGridItemSpan.FullLine, key = "feed_controls") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item(key = "src_all") {
                                CompactSourceChip(
                                    label = "All Sites",
                                    selected = state.selectedSourceFilter == null,
                                    onClick = { onSelectSourceFilter(null) }
                                )
                            }
                            items(WallpaperSource.entries, key = { it.id }) { src ->
                                val locked = src.requiresKey && !state.sourceSettings.isEffectivelyEnabled(src)
                                CompactSourceChip(
                                    label = if (locked) "${src.badge} +" else src.badge,
                                    selected = state.selectedSourceFilter == src,
                                    onClick = { onSelectSourceFilter(src) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LuminaColors.AuroraViolet.copy(alpha = 0.2f),
                            border = BorderStroke(0.75.dp, LuminaColors.AuroraViolet.copy(alpha = 0.6f)),
                            modifier = Modifier.clickable(onClick = onSurprise)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Casino,
                                    contentDescription = "Surprise me",
                                    tint = LuminaColors.AuroraCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Fresh",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Active search/filter banner
                if (state.activeSearchQuery.isNotBlank() || state.colorFilter != null) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "active_filter_banner") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(LuminaColors.SurfaceElevated)
                                .border(1.dp, LuminaColors.CardBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = buildString {
                                    if (state.activeSearchQuery.isNotBlank()) append("Results for \"${state.activeSearchQuery}\"")
                                    else append(state.selectedCategory.title)
                                    if (state.colorFilter != null) append(" · ${state.colorFilter.label}")
                                    append(" · ${state.sortOrder.label}")
                                },
                                color = LuminaColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Clear",
                                color = LuminaColors.AuroraCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable(onClick = onResetFilters)
                                    .padding(start = 10.dp)
                            )
                        }
                    }
                }

                // Loading Shimmer Skeletons / Error / Masonry Content
                when {
                    state.isLoading -> {
                        val ratios = listOf(0.62f, 0.80f, 0.72f, 0.58f, 0.85f, 0.66f)
                        items(6) { idx ->
                            ShimmerWallpaperCard(aspectRatio = ratios[idx % ratios.size])
                        }
                    }

                    state.wallpapers.isEmpty() -> {
                        item(span = StaggeredGridItemSpan.FullLine, key = "empty") {
                            EmptyFeedState(
                                message = state.errorMessage ?: "Pull down or tap Retry to load fresh wallpapers.",
                                onRetry = onRetry,
                                onResetFilters = if (state.activeFilterCount > 0 || state.activeSearchQuery.isNotBlank()) {
                                    onResetFilters
                                } else null
                            )
                        }
                    }

                    else -> {
                        staggeredItems(
                            items = state.wallpapers,
                            key = { it.id }
                        ) { item ->
                            WallpaperMasonryCard(
                                wallpaper = item,
                                isFavorite = favoriteIds.contains(item.id),
                                onClick = { onOpenPreview(item, state.wallpapers) },
                                onToggleFavorite = { onToggleFavorite(item) }
                            )
                        }

                        if (state.isLoadingMore) {
                            item(span = StaggeredGridItemSpan.FullLine, key = "loading_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 22.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = LuminaColors.AuroraCyan,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Loading more fresh 4K drops…",
                                            color = LuminaColors.TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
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

@Composable
private fun SpotlightCarousel(
    items: List<WallpaperItem>,
    onPreview: (WallpaperItem) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            contentPadding = PaddingValues(end = 28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp)
        ) { page ->
            val wallpaper = items[page]
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
            val scale = 1f - (pageOffset.coerceIn(0f, 1f) * 0.04f)
            val glow = remember(wallpaper.colors) {
                parseHexOrDefault(wallpaper.colors.firstOrNull(), LuminaColors.AuroraViolet)
            }

            Surface(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, glow.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clickable { onPreview(wallpaper) }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(wallpaper.thumbUrl)
                            .crossfade(350)
                            .build(),
                        contentDescription = wallpaper.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.14f),
                                    0.45f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.88f)
                                )
                            )
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xAA070A12),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = LuminaColors.AuroraCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "SPOTLIGHT · ${wallpaper.qualityBadge}",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = wallpaper.title.ifBlank { wallpaper.categoryName },
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${wallpaper.source.badge} · ${wallpaper.resolutionText}",
                                color = Color.White.copy(alpha = 0.80f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LuminaColors.AuroraViolet
                        ) {
                            Text(
                                text = "Preview",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Sleek carousel page indicators
        if (items.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { i ->
                    val active = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(4.dp)
                            .width(if (active) 22.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) LuminaColors.AuroraCyan else Color.White.copy(alpha = 0.25f))
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = if (highlighted) LuminaColors.AuroraViolet.copy(alpha = 0.25f) else LuminaColors.SurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (highlighted) LuminaColors.AuroraCyan.copy(alpha = 0.65f) else LuminaColors.CardBorder
        ),
        modifier = Modifier
            .size(40.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) LuminaColors.AuroraCyan else Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun CompactSourceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) LuminaColors.AuroraCyan.copy(alpha = 0.18f) else Color.Transparent,
        border = BorderStroke(
            0.8.dp,
            if (selected) LuminaColors.AuroraCyan.copy(alpha = 0.75f) else LuminaColors.CardBorder
        ),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) LuminaColors.AuroraCyan else LuminaColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
