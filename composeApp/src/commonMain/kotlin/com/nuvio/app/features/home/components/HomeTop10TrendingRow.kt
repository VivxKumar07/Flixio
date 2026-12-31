package com.nuvio.app.features.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.nuvio.app.core.format.formatReleaseDateForDisplay
import com.nuvio.app.core.ui.DesktopRowScrollArrows
import com.nuvio.app.core.ui.HeadingFontFamily
import com.nuvio.app.core.ui.ManropeFontFamily
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.home.stableKey

/**
 * Editorial Top 10 Trending row with oversized outlined rank numerals anchored behind
 * rim-lit obsidian poster cards.
 */
@Composable
fun HomeTop10TrendingRow(
    items: List<MetaPreview>,
    modifier: Modifier = Modifier,
    sectionPadding: Dp = 16.dp,
    onItemClick: ((MetaPreview) -> Unit)? = null,
) {
    if (items.isEmpty()) return
    val top10List = remember(items) { items.distinctBy { it.id }.take(10) }
    val tokens = MaterialTheme.nuvio

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sectionPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(tokens.colors.accent, tokens.colors.accent.copy(alpha = 0.35f)),
                        ),
                    ),
            )
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(
                    text = "TOP 10 TODAY",
                    fontFamily = HeadingFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.colors.textPrimary,
                    letterSpacing = 0.4.sp,
                )
                Text(
                    text = "Trending right now on Flixio",
                    fontFamily = ManropeFontFamily,
                    fontSize = 11.5.sp,
                    color = tokens.colors.textMuted,
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWideDesktop = maxWidth >= 840.dp
            val rowState = rememberLazyListState()
            val cardWidth = if (maxWidth >= 1400.dp) 174.dp else if (isWideDesktop) 156.dp else 128.dp

            LazyRow(
                state = rowState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = sectionPadding),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                itemsIndexed(
                    items = top10List,
                    key = { _, item -> "top10_${item.stableKey()}" },
                ) { index, item ->
                    Top10EditorialCard(
                        item = item,
                        rank = index + 1,
                        cardWidth = cardWidth,
                        onClick = { onItemClick?.invoke(item) },
                    )
                }
            }

            if (isWideDesktop) {
                DesktopRowScrollArrows(
                    state = rowState,
                    totalItems = top10List.size,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
    }
}

@Composable
private fun Top10EditorialCard(
    item: MetaPreview,
    rank: Int,
    cardWidth: Dp,
    onClick: () -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    val cardShape = RoundedCornerShape(16.dp)
    val numeralOffset = if (rank >= 10) 44.dp else 30.dp
    val totalWidth = cardWidth + numeralOffset

    Column(
        modifier = Modifier
            .width(totalWidth)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardWidth / 0.68f),
        ) {
            // Oversized editorial rank numeral behind bottom-left of poster
            val rankText = rank.toString()
            val numeralFontSize = if (rank >= 10) 94.sp else 112.sp
            Text(
                text = rankText,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = if (rank >= 10) (-2).dp else 2.dp, y = 12.dp),
                style = TextStyle(
                    fontFamily = HeadingFontFamily,
                    fontSize = numeralFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-6).sp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f),
                            tokens.colors.accent.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                    ),
                ),
                maxLines = 1,
            )
            Text(
                text = rankText,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = if (rank >= 10) (-2).dp else 2.dp, y = 12.dp),
                style = TextStyle(
                    fontFamily = HeadingFontFamily,
                    fontSize = numeralFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-6).sp,
                    color = Color.White.copy(alpha = 0.50f),
                    drawStyle = Stroke(
                        width = 2.4f,
                        join = StrokeJoin.Round,
                    ),
                ),
                maxLines = 1,
            )

            // Rim-lit poster card sitting slightly forward on the right
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(cardWidth)
                    .aspectRatio(0.68f)
                    .clip(cardShape)
                    .background(tokens.colors.surface)
                    .border(
                        BorderStroke(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.24f),
                                    Color.White.copy(alpha = 0.06f),
                                    tokens.colors.accent.copy(alpha = 0.18f),
                                ),
                            ),
                        ),
                        shape = cardShape,
                    ),
            ) {
                AsyncImage(
                    model = item.poster ?: item.banner,
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                            ),
                        ),
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp),
                    color = Color.Black.copy(alpha = 0.64f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.20f)),
                ) {
                    Text(
                        text = "#$rank",
                        fontFamily = HeadingFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(start = numeralOffset),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = item.name,
                fontFamily = ManropeFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = tokens.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            item.releaseInfo?.takeIf { it.isNotBlank() }?.let { release ->
                Text(
                    text = formatReleaseDateForDisplay(release),
                    fontFamily = ManropeFontFamily,
                    fontSize = 11.sp,
                    color = tokens.colors.textMuted,
                    maxLines = 1,
                )
            }
        }
    }
}
