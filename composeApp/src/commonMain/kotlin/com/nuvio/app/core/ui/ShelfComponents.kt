package com.nuvio.app.core.ui
import androidx.compose.runtime.remember

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.home_view_all
import nuvio.composeapp.generated.resources.poster_logo_content_description
import org.jetbrains.compose.resources.stringResource

enum class CardBadgeType {
    NewEpisode,
    RecentlyAdded,
    ComingSoon,
}

enum class NuvioPosterShape {
    Poster,
    Square,
    Landscape,
}

enum class NuvioViewAllPillSize {
    Default,
    Compact,
}

private val LocalDesktopPosterMinWidthDp = compositionLocalOf { 0 }

@Composable
fun <T> NuvioShelfSection(
    title: String,
    entries: List<T>,
    modifier: Modifier = Modifier,
    headerHorizontalPadding: Dp = 0.dp,
    rowContentPadding: PaddingValues = PaddingValues(0.dp),
    rowModifier: Modifier = Modifier,
    itemSpacing: Dp = 10.dp,
    rowCount: Int = 1,
    onViewAllClick: (() -> Unit)? = null,
    viewAllPillSize: NuvioViewAllPillSize = NuvioViewAllPillSize.Default,
    key: ((T) -> Any)? = null,
    animatePlacement: Boolean = false,
    state: LazyListState = rememberLazyListState(),
    itemContent: @Composable (T) -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    val coroutineScope = rememberCoroutineScope()
    ScreenActivityEffect(state) { active ->
        if (!active) state.stopScroll()
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.controlGap + NuvioTokens.Space.s2),
    ) {
        if (title.isNotBlank()) {
            NuvioShelfSectionHeader(
                title = title,
                modifier = Modifier.padding(horizontal = headerHorizontalPadding),
                onViewAllClick = onViewAllClick,
                viewAllPillSize = viewAllPillSize,
            )
        }
        val resolvedRowCount = rowCount.coerceIn(1, 4)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWideDesktop = maxWidth >= 840.dp
            val desktopMinWidthDp = when {
                maxWidth >= 1400.dp -> 190
                isWideDesktop -> 168
                else -> 0
            }
            val effectiveSpacing = if (isWideDesktop) maxOf(itemSpacing, 14.dp) else itemSpacing
            CompositionLocalProvider(LocalDesktopPosterMinWidthDp provides desktopMinWidthDp) {
                if (resolvedRowCount <= 1) {
                    LazyRow(
                        modifier = rowModifier,
                        state = state,
                        contentPadding = rowContentPadding,
                        horizontalArrangement = Arrangement.spacedBy(effectiveSpacing),
                    ) {
                        if (key != null) {
                            items(
                                items = entries.withDuplicateSafeLazyKeys(key),
                                key = { entry -> entry.lazyKey },
                            ) { keyedEntry ->
                                if (animatePlacement) {
                                    Box(modifier = Modifier.animateItem()) { itemContent(keyedEntry.value) }
                                } else {
                                    itemContent(keyedEntry.value)
                                }
                            }
                        } else {
                            items(entries) { entry ->
                                if (animatePlacement) {
                                    Box(modifier = Modifier.animateItem()) { itemContent(entry) }
                                } else {
                                    itemContent(entry)
                                }
                            }
                        }
                    }
                } else {
                    val columns = entries.chunked(resolvedRowCount)
                    LazyRow(
                        modifier = rowModifier,
                        state = state,
                        contentPadding = rowContentPadding,
                        horizontalArrangement = Arrangement.spacedBy(effectiveSpacing),
                    ) {
                        items(columns) { column ->
                            Column(verticalArrangement = Arrangement.spacedBy(effectiveSpacing)) {
                                for (item in column) {
                                    itemContent(item)
                                }
                            }
                        }
                    }
                }
            }

            if (isWideDesktop && entries.isNotEmpty()) {
                val totalColumns = if (resolvedRowCount <= 1) entries.size else entries.chunked(resolvedRowCount).size
                DesktopRowScrollArrows(
                    state = state,
                    totalItems = totalColumns,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
    }
}

@Composable
internal fun DesktopRowScrollArrows(
    state: LazyListState,
    totalItems: Int,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    Box(modifier = modifier) {
        if (state.canScrollBackward) {
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
                    .size(40.dp),
                shape = CircleShape,
                color = Color(0xCC161616),
                contentColor = Color.White,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                onClick = {
                    coroutineScope.launch {
                        val target = (state.firstVisibleItemIndex - 3).coerceAtLeast(0)
                        state.animateScrollToItem(target)
                    }
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Scroll left",
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        if (state.canScrollForward && totalItems > 1) {
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .size(40.dp),
                shape = CircleShape,
                color = Color(0xCC161616),
                contentColor = Color.White,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                onClick = {
                    coroutineScope.launch {
                        val target = (state.firstVisibleItemIndex + 3).coerceAtMost((totalItems - 1).coerceAtLeast(0))
                        state.animateScrollToItem(target)
                    }
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Scroll right",
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun NuvioPosterCard(
    title: String,
    imageUrl: String?,
    modifier: Modifier = Modifier,
    shape: NuvioPosterShape = NuvioPosterShape.Poster,
    detailLine: String? = null,
    showTitleBelow: Boolean = true,
    bottomLeftLogoUrl: String? = null,
    bottomLeftText: String? = null,
    badge: CardBadgeType? = null,
    isWatched: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val posterCardStyle = rememberPosterCardStyleUiState()
    val tokens = MaterialTheme.nuvio
    val effectiveWidthDp = maxOf(posterCardStyle.widthDp, LocalDesktopPosterMinWidthDp.current)
    val cardWidth = shape.cardWidth(basePosterWidthDp = effectiveWidthDp)
    val cardShape = RoundedCornerShape(posterCardStyle.cornerRadiusDp.dp)
    val catalogLogoOverlaySize = catalogLogoOverlaySize(
        basePosterWidthDp = effectiveWidthDp,
        shape = shape,
    )
    val shouldShowTitleBelow = showTitleBelow && !posterCardStyle.hideLabelsEnabled
    val cardInteraction = remember { MutableInteractionSource() }
    val isHovered by cardInteraction.collectIsHoveredAsState()
    var imageLoaded by remember(imageUrl) { mutableStateOf(imageUrl == null) }
    val popInAlpha by animateFloatAsState(
        targetValue = if (imageLoaded) 1f else 0.15f,
        animationSpec = tween(220),
        label = "posterPopInAlpha",
    )
    val popInScale by animateFloatAsState(
        targetValue = when {
            isHovered -> 1.035f
            imageLoaded -> 1f
            else -> 0.96f
        },
        animationSpec = tween(180),
        label = "posterPopInScale",
    )

    Column(
        modifier = modifier.width(cardWidth),
        verticalArrangement = Arrangement.spacedBy(NuvioTokens.Space.s6),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(shape.aspectRatio)
                .graphicsLayer {
                    alpha = popInAlpha
                    scaleX = popInScale
                    scaleY = popInScale
                }
                .hoverable(interactionSource = cardInteraction)
                .clip(cardShape)
                .background(tokens.colors.surface)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = if (isHovered) 0.34f else 0.09f),
                    shape = cardShape,
                )
                .nuvioCardDepth(
                    shape = cardShape,
                    surface = NuvioCardDepthSurface.Posters,
                )
                .posterCardClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                    zoomImageUrl = imageUrl,
                    zoomCornerRadius = posterCardStyle.cornerRadiusDp.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (imageUrl != null) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = title,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    onState = { state ->
                        if (state is AsyncImagePainter.State.Success || state is AsyncImagePainter.State.Error) {
                            imageLoaded = true
                        }
                    },
                )
            } else {
                Text(
                    text = title,
                    modifier = Modifier.padding(horizontal = NuvioTokens.Space.s14),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.colors.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (!bottomLeftLogoUrl.isNullOrBlank() || !bottomLeftText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = NuvioTokens.Space.s10, vertical = NuvioTokens.Space.s10),
                ) {
                    if (!bottomLeftLogoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = bottomLeftLogoUrl,
                            contentDescription = stringResource(Res.string.poster_logo_content_description, title),
                            modifier = Modifier
                                .width(catalogLogoOverlaySize.width)
                                .height(catalogLogoOverlaySize.height),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Text(
                            text = bottomLeftText.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = catalogLogoOverlaySize.textMaxWidth),
                        )
                    }
                }
            } else if (badge != null) {
                if (badge == CardBadgeType.ComingSoon) {
                    val themeColor = MaterialTheme.colorScheme.primary
                    val isWhiteTheme = themeColor.luminance() > 0.5f
                    val ribbonTextColor = if (isWhiteTheme) androidx.compose.ui.graphics.Color(0xFF111111) else androidx.compose.ui.graphics.Color.White
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp),
                    ) {
                        androidx.compose.material3.Surface(
                            color = themeColor,
                            shape = RoundedCornerShape(5.dp),
                            shadowElevation = 3.dp,
                            border = BorderStroke(0.5.dp, if (isWhiteTheme) androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.2f) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.25f)),
                        ) {
                            Text(
                                text = "Coming soon",
                                fontFamily = ManropeFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ribbonTextColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                } else {
                    // Content badges strictly docked to touch the bottom boundary of the poster
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = 0.dp, start = 0.dp),
                    ) {
                        val primaryBg = MaterialTheme.colorScheme.primary
                        val primaryText = if (primaryBg.luminance() > 0.55f) androidx.compose.ui.graphics.Color(0xFF0D0F14) else androidx.compose.ui.graphics.Color.White
                        val secondaryBg = MaterialTheme.colorScheme.secondary
                        val secondaryText = if (secondaryBg.luminance() > 0.55f) androidx.compose.ui.graphics.Color(0xFF0D0F14) else androidx.compose.ui.graphics.Color.White
                        val isLightTheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f

                        when (badge) {
                            CardBadgeType.NewEpisode -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(topEnd = 6.dp))
                                        .background(androidx.compose.ui.graphics.Color(0xFF14171E)),
                                ) {
                                    androidx.compose.material3.Surface(
                                        color = primaryBg,
                                        shape = RoundedCornerShape(topEnd = 0.dp),
                                        border = BorderStroke(0.5.dp, androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.2f)),
                                    ) {
                                        Text(
                                            text = "New episode",
                                            fontFamily = ManropeFontFamily,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryText,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        )
                                    }
                                    androidx.compose.material3.Surface(
                                        color = if (isLightTheme) androidx.compose.ui.graphics.Color(0xFF1E222D) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.95f),
                                        shape = RoundedCornerShape(topEnd = 6.dp),
                                        border = BorderStroke(0.5.dp, androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.2f)),
                                    ) {
                                        Text(
                                            text = "Watch now",
                                            fontFamily = ManropeFontFamily,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isLightTheme) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                            CardBadgeType.RecentlyAdded -> {
                                androidx.compose.material3.Surface(
                                    color = primaryBg,
                                    shape = RoundedCornerShape(topEnd = 6.dp),
                                    border = BorderStroke(0.5.dp, if (primaryBg.luminance() > 0.5f) androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.2f) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f)),
                                ) {
                                    Text(
                                        text = "Recently added",
                                        fontFamily = ManropeFontFamily,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryText,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            CardBadgeType.ComingSoon -> {
                                // Handled above in centered ribbon
                            }
                        }
                    }
                }
            }

            NuvioPosterWatchedOverlay(isWatched = isWatched)
        }
        if (shouldShowTitleBelow) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!detailLine.isNullOrBlank()) {
                Text(
                    text = detailLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Box(modifier = Modifier.height(NuvioTokens.Space.none))
            }
        } else {
            Box(modifier = Modifier.height(NuvioTokens.Space.none))
        }
    }
}

@Composable
private fun NuvioShelfSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onViewAllClick: (() -> Unit)? = null,
    viewAllPillSize: NuvioViewAllPillSize = NuvioViewAllPillSize.Default,
) {
    val tokens = MaterialTheme.nuvio
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                tokens.colors.accent,
                                tokens.colors.accent.copy(alpha = 0.28f),
                            ),
                        ),
                    ),
            )
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                fontFamily = ClashDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = tokens.colors.textPrimary,
                letterSpacing = (-0.35).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val viewAllPlaceholderModifier = if (onViewAllClick == null) {
                Modifier
                    .alpha(0f)
                    .clearAndSetSemantics { }
            } else {
                Modifier
            }
            NuvioViewAllPill(
                onClick = onViewAllClick,
                size = viewAllPillSize,
                modifier = viewAllPlaceholderModifier,
            )
        }
    }
}

@Composable
private fun NuvioViewAllPill(
    onClick: (() -> Unit)?,
    size: NuvioViewAllPillSize,
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.nuvio
    val actionSize = if (size == NuvioViewAllPillSize.Compact) NuvioTokens.Space.s32 else NuvioTokens.Space.s40
    val iconSize = if (size == NuvioViewAllPillSize.Compact) NuvioTokens.Icon.sm else tokens.icons.md
    val viewAllText = stringResource(Res.string.home_view_all)

    Box(
        modifier = modifier
            .size(actionSize)
            .background(
                color = Color.White.copy(alpha = 0.06f),
                shape = CircleShape,
            )
            .border(
                width = 0.7.dp,
                color = Color.White.copy(alpha = 0.12f),
                shape = CircleShape,
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = viewAllText,
            tint = tokens.colors.textPrimary.copy(alpha = 0.80f),
            modifier = Modifier.size(iconSize),
        )
    }
}

private val NuvioPosterShape.aspectRatio: Float
    get() = when (this) {
        NuvioPosterShape.Poster -> 0.675f
        NuvioPosterShape.Square -> 1f
        NuvioPosterShape.Landscape -> PosterLandscapeAspectRatio
    }

private data class CatalogLogoOverlaySize(
    val width: Dp,
    val height: Dp,
    val textMaxWidth: Dp,
)

private fun catalogLogoOverlaySize(
    basePosterWidthDp: Int,
    shape: NuvioPosterShape,
): CatalogLogoOverlaySize =
    if (shape == NuvioPosterShape.Landscape) {
        when {
            basePosterWidthDp <= 108 -> CatalogLogoOverlaySize(width = 92.dp, height = 24.dp, textMaxWidth = 120.dp)
            basePosterWidthDp <= 120 -> CatalogLogoOverlaySize(width = 104.dp, height = 28.dp, textMaxWidth = 132.dp)
            basePosterWidthDp <= 132 -> CatalogLogoOverlaySize(width = 116.dp, height = 30.dp, textMaxWidth = 144.dp)
            else -> CatalogLogoOverlaySize(width = 128.dp, height = 34.dp, textMaxWidth = 156.dp)
        }
    } else {
        when {
            basePosterWidthDp <= 108 -> CatalogLogoOverlaySize(width = 72.dp, height = 18.dp, textMaxWidth = 92.dp)
            basePosterWidthDp <= 120 -> CatalogLogoOverlaySize(width = 80.dp, height = 20.dp, textMaxWidth = 104.dp)
            basePosterWidthDp <= 132 -> CatalogLogoOverlaySize(width = 88.dp, height = 22.dp, textMaxWidth = 112.dp)
            else -> CatalogLogoOverlaySize(width = 96.dp, height = 24.dp, textMaxWidth = 124.dp)
        }
    }

private fun NuvioPosterShape.cardWidth(basePosterWidthDp: Int): Dp =
    when (this) {
        NuvioPosterShape.Poster -> basePosterWidthDp.dp
        NuvioPosterShape.Square -> basePosterWidthDp.dp
        NuvioPosterShape.Landscape -> landscapePosterWidth(basePosterWidthDp)
    }
