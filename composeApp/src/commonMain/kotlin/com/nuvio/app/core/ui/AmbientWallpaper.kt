package com.nuvio.app.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.features.settings.ThemeSettingsRepository
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive atmospheric cinema background inspired by CineJoy:
 * Deep obsidian base with smoothly breathing radial ambient light fields that react
 * to the active theme accent or the dominant color extracted from the hero artwork.
 * Automatically stays pure black (with subtle low-intensity bloom) in AMOLED mode.
 */
@Composable
fun FlixioAmbientWallpaper(
    modifier: Modifier = Modifier,
    accent: Color,
    dominantColor: Color = Color.Transparent,
) {
    val amoled by ThemeSettingsRepository.amoledEnabled.collectAsStateWithLifecycle()
    val baseColor = if (amoled) Color.Black else Color(0xFF07080D)

    val effectivePrimary = if (dominantColor != Color.Transparent) dominantColor else accent
    val animatedPrimary by animateColorAsState(
        targetValue = effectivePrimary,
        animationSpec = tween(durationMillis = 700),
        label = "ambientPrimaryColor",
    )
    val animatedAccent by animateColorAsState(
        targetValue = accent,
        animationSpec = tween(durationMillis = 700),
        label = "ambientAccentColor",
    )

    val transition = rememberInfiniteTransition(label = "ambientDrift")
    val driftPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (kotlin.math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "driftPhase",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
            .drawBehind {
                val driftX = sin(driftPhase) * 0.08f
                val driftY = cos(driftPhase * 0.7f) * 0.05f

                val primaryAlpha = if (amoled) 0.10f else 0.19f
                val secondaryAlpha = if (amoled) 0.055f else 0.11f
                val slateAlpha = if (amoled) 0.03f else 0.06f

                // Hero-driven top-center / top-right atmospheric bloom spreading down
                val topCenter = Offset(
                    x = size.width * (0.50f + driftX),
                    y = size.height * (0.14f + driftY),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedPrimary.copy(alpha = primaryAlpha),
                            animatedPrimary.copy(alpha = primaryAlpha * 0.48f),
                            animatedPrimary.copy(alpha = primaryAlpha * 0.14f),
                            Color.Transparent,
                        ),
                        center = topCenter,
                        radius = size.maxDimension * 0.72f,
                    ),
                    center = topCenter,
                    radius = size.maxDimension * 0.72f,
                )

                // Complementary mid-right floating glow for interactive depth
                val rightGlow = Offset(
                    x = size.width * (0.88f - driftX * 0.6f),
                    y = size.height * (0.42f - driftY),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedAccent.copy(alpha = secondaryAlpha),
                            animatedAccent.copy(alpha = secondaryAlpha * 0.30f),
                            Color.Transparent,
                        ),
                        center = rightGlow,
                        radius = size.maxDimension * 0.52f,
                    ),
                    center = rightGlow,
                    radius = size.maxDimension * 0.52f,
                )

                // Cool slate bottom-left depth wash
                val bottomLeft = Offset(
                    x = size.width * (0.10f + driftX * 0.5f),
                    y = size.height * 0.86f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1F2B44).copy(alpha = slateAlpha),
                            Color.Transparent,
                        ),
                        center = bottomLeft,
                        radius = size.maxDimension * 0.58f,
                    ),
                    center = bottomLeft,
                    radius = size.maxDimension * 0.58f,
                )

                // Gentle vertical depth vignette preserving crisp contrast for poster rows
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = if (amoled) 0.18f else 0.46f),
                    ),
                )
            },
    )
}

/**
 * Depth shadow for content placed "on top of" the background surface.
 */
fun Modifier.flixioDepthShadow(
    elevation: Dp = 10.dp,
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
): Modifier = this
    .shadow(elevation = elevation, shape = shape, ambientColor = Color.Black, spotColor = Color.Black)

/**
 * Text depth shadow used for subtitles floating over media.
 */
fun subtitleDepthShadow(blurRadius: Float = 10f): Shadow =
    Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(0f, 2f), blurRadius = blurRadius)
