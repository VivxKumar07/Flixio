package com.nuvio.app.features.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.app.core.ui.HeadingFontFamily
import com.nuvio.app.core.ui.ManropeFontFamily
import com.nuvio.app.core.ui.nuvio

private data class GenreTileItem(
    val name: String,
    val subtitle: String,
    val accentColor: Color,
)

private val POPULAR_GENRES = listOf(
    GenreTileItem("Action", "High adrenaline", Color(0xFFEF4444)),
    GenreTileItem("Sci-Fi", "Beyond reality", Color(0xFF38BDF8)),
    GenreTileItem("Horror", "After dark", Color(0xFFA855F7)),
    GenreTileItem("Thriller", "Edge of seat", Color(0xFFF59E0B)),
    GenreTileItem("Drama", "Deep stories", Color(0xFF14B8A6)),
    GenreTileItem("Comedy", "Feel-good", Color(0xFF22C55E)),
    GenreTileItem("Romance", "Warm nights", Color(0xFFEC4899)),
    GenreTileItem("Animation", "Hand-crafted", Color(0xFFF97316)),
)

/**
 * Clean, minimal mood-based genre cards — replaces muddy stock-image tiles
 * with sleek dark elevated surfaces and subtle accent tint washes.
 */
@Composable
fun HomePopularGenresRow(
    modifier: Modifier = Modifier,
    sectionPadding: Dp = 16.dp,
    onGenreClick: ((genreName: String) -> Unit)? = null,
) {
    val tokens = MaterialTheme.nuvio

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sectionPadding)
                .clickable(enabled = onGenreClick != null) { onGenreClick?.invoke("all") },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "Browse by Mood",
                    fontFamily = HeadingFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.colors.textPrimary,
                    letterSpacing = (-0.4).sp,
                )
                Text(
                    text = "Jump straight into a genre",
                    fontFamily = ManropeFontFamily,
                    fontSize = 12.sp,
                    color = tokens.colors.textMuted,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = tokens.colors.textMuted,
                modifier = Modifier.size(20.dp),
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = sectionPadding),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items = POPULAR_GENRES, key = { it.name }) { genre ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.colors.surface.copy(alpha = 0.90f),
                    border = BorderStroke(
                        width = 0.9.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                genre.accentColor.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.06f),
                            ),
                        ),
                    ),
                    modifier = Modifier
                        .width(142.dp)
                        .height(78.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onGenreClick?.invoke(genre.name) },
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        genre.accentColor.copy(alpha = 0.22f),
                                        genre.accentColor.copy(alpha = 0.05f),
                                        Color.Transparent,
                                    ),
                                ),
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(genre.accentColor),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .width(22.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(genre.accentColor.copy(alpha = 0.70f)),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = genre.name,
                                fontFamily = HeadingFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = tokens.colors.textPrimary,
                                maxLines = 1,
                            )
                            Text(
                                text = genre.subtitle,
                                fontFamily = ManropeFontFamily,
                                fontSize = 11.sp,
                                color = tokens.colors.textMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
    }
}
