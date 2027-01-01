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
import androidx.compose.runtime.remember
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
import com.nuvio.app.features.settings.FlixioSpecialsSettingsRepository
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
    val flixioSettings by remember {
        FlixioSpecialsSettingsRepository.ensureLoaded()
        FlixioSpecialsSettingsRepository.settings
    }.collectAsStateWithLifecycle()
    val newYearActive = flixioSettings.newYear2027ThemeEnabled
    val baseColor = when {
        amoled -> Color.Black
        newYearActive -> NewYear2027Palette.ObsidianBg
        else -> Color(0xFF06060A)
    }

    val effectivePrimary = when {
        dominantColor != Color.Transparent -> dominantColor
        newYearActive -> NewYear2027Palette.GoldPrimary
        else -> accent
    }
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
            animation = tween(durationMillis = 20_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "driftPhase",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
            .drawBehind {
                if (newYearActive && dominantColor == Color.Transparent) {
                    // Crisp warm champagne-gold top atmospheric bloom matching Tuneify v1.3.1
                    val bloomCenter = Offset(x = size.width * 0.50f, y = 0f)
                    val bloomRadius = maxOf(size.width * 0.62f, 340.dp.toPx())
                    val bloomScale = if (amoled) 0.55f else 1.0f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NewYear2027Palette.GoldPrimary.copy(alpha = 0.11f * bloomScale),
                                NewYear2027Palette.GoldRich.copy(alpha = 0.04f * bloomScale),
                                Color.Transparent,
                            ),
                            center = bloomCenter,
                            radius = bloomRadius,
                        ),
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = if (amoled) 0.01f else 0.02f),
                            0.08f to Color.Transparent,
                            0.60f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = if (amoled) 0.20f else 0.44f),
                        ),
                    )
                    return@drawBehind
                }

                val driftX = sin(driftPhase) * 0.08f
                val driftY = cos(driftPhase * 0.7f) * 0.05f

                val primaryAlpha = if (amoled) 0.12f else 0.24f
                val secondaryAlpha = if (amoled) 0.06f else 0.13f
                val slateAlpha = if (amoled) 0.035f else 0.075f

                // Hero-driven top-center cinema spotlight spreading smoothly down
                val topCenter = Offset(
                    x = size.width * (0.50f + driftX),
                    y = size.height * (0.11f + driftY),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedPrimary.copy(alpha = primaryAlpha),
                            animatedPrimary.copy(alpha = primaryAlpha * 0.50f),
                            animatedPrimary.copy(alpha = primaryAlpha * 0.15f),
                            Color.Transparent,
                        ),
                        center = topCenter,
                        radius = size.maxDimension * 0.76f,
                    ),
                    center = topCenter,
                    radius = size.maxDimension * 0.76f,
                )

                // Complementary mid-right floating aura for optical depth
                val rightGlow = Offset(
                    x = size.width * (0.90f - driftX * 0.6f),
                    y = size.height * (0.38f - driftY),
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

                // Subtle deep counter-wash bottom-left (warm bronze for 2027 edition)
                val bottomLeft = Offset(
                    x = size.width * (0.08f + driftX * 0.5f),
                    y = size.height * 0.86f,
                )
                val counterColor = if (newYearActive) NewYear2027Palette.GoldDeep else Color(0xFF1E1B4B)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            counterColor.copy(alpha = if (newYearActive) slateAlpha * 1.4f else slateAlpha),
                            Color.Transparent,
                        ),
                        center = bottomLeft,
                        radius = size.maxDimension * 0.60f,
                    ),
                    center = bottomLeft,
                    radius = size.maxDimension * 0.60f,
                )

                // Crisp top edge cinema highlight scrim & bottom depth vignette
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (amoled) 0.015f else 0.025f),
                        0.08f to Color.Transparent,
                        0.58f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = if (amoled) 0.22f else 0.52f),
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
