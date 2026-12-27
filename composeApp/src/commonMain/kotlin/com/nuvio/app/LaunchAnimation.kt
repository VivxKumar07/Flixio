package com.nuvio.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nuvio.app.core.ui.OutfitFontFamily
import com.nuvio.app.core.ui.nuvio
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.app_brand_name
import nuvio.composeapp.generated.resources.flixio_logo
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Cinema-grade Flixio startup animation:
 * - Waits for RESUMED + 2 frames so cold-start jank never clips frame 0.
 * - Starts with the Flixio emblem dead-center (matching the Android SplashScreen icon).
 * - Blooms a luminous purple/accent halo ring + ambient aura with a diagonal specular sheen
 *   sweeping across the emblem.
 * - Smoothly glides into the full Flixio lockup with an edge-clipped Outfit wordmark reveal.
 * - Performs a single clean scale+fade exit directly into the app (no double-fade, no spinner flash).
 */
@Composable
internal fun FlixioStartupAnimation(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    val tokens = MaterialTheme.nuvio
    val primaryGlow = Color(0xFF9333EA)
    val secondaryGlow = Color(0xFF6366F1)
    val accentGlow = tokens.colors.accent
    val brandText = stringResource(Res.string.app_brand_name)
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val bgColor = Color(0xFF050508)

    // Emblem choreography
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.76f) }
    val logoOffsetX = remember { Animatable(58f) } // starts centered before sliding left into lockup
    val sheenProgress = remember { Animatable(-0.6f) }

    // Ambient aura & expanding halo ring
    val glowAlpha = remember { Animatable(0f) }
    val glowScale = remember { Animatable(0.75f) }
    val ringProgress = remember { Animatable(0f) }
    val ringAlpha = remember { Animatable(0f) }

    // Wordmark reveal (edge-clipped slide + fade + subtle tracking settle)
    val wordAlpha = remember { Animatable(0f) }
    val wordRevealOffsetX = remember { Animatable(-34f) }

    // Final lockup handoff
    val lockupScale = remember { Animatable(1f) }
    val exitAlpha = remember { Animatable(1f) }

    val easeOutExpo = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
    val easeOutBackSoft = remember { CubicBezierEasing(0.22f, 1.18f, 0.36f, 1f) }
    val easeInOutCubic = remember { CubicBezierEasing(0.4f, 0f, 0.2f, 1f) }

    LaunchedEffect(lifecycle) {
        lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
        withFrameNanos { }
        withFrameNanos { }

        // Phase 1: Centered emblem arrival, aura bloom, halo ring, and specular sheen
        coroutineScope {
            launch { logoAlpha.animateTo(1f, tween(240, easing = easeOutExpo)) }
            launch { logoScale.animateTo(1.06f, tween(420, easing = easeOutBackSoft)) }
            launch { glowAlpha.animateTo(1f, tween(460, easing = easeOutExpo)) }
            launch { glowScale.animateTo(1.0f, tween(560, easing = easeOutExpo)) }
            launch {
                ringAlpha.animateTo(0.7f, tween(140, easing = easeOutExpo))
                ringAlpha.animateTo(0f, tween(560, easing = easeInOutCubic))
            }
            launch { ringProgress.animateTo(1f, tween(680, easing = easeOutExpo)) }
            launch {
                delay(120L)
                sheenProgress.animateTo(1.6f, tween(560, easing = easeInOutCubic))
            }
        }

        // Phase 2: Smooth glide into full Flixio lockup with clipped wordmark reveal
        coroutineScope {
            launch { logoScale.animateTo(1f, tween(440, easing = easeOutExpo)) }
            launch { logoOffsetX.animateTo(0f, tween(460, easing = easeOutExpo)) }
            launch {
                delay(70L)
                wordAlpha.animateTo(1f, tween(340, easing = easeOutExpo))
            }
            launch {
                delay(70L)
                wordRevealOffsetX.animateTo(0f, tween(460, easing = easeOutExpo))
            }
        }

        // Brief poised hold with subtle glow breath
        coroutineScope {
            launch {
                glowScale.animateTo(1.08f, tween(260, easing = easeInOutCubic))
            }
        }

        // Phase 3: Single seamless exit straight into the app
        coroutineScope {
            launch { lockupScale.animateTo(1.055f, tween(300, easing = easeInOutCubic)) }
            launch { glowAlpha.animateTo(0f, tween(260, easing = easeInOutCubic)) }
            launch { exitAlpha.animateTo(0f, tween(300, easing = easeInOutCubic)) }
        }
        currentOnFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
            .background(bgColor)
            .drawBehind {
                val g = glowAlpha.value
                if (g > 0.005f) {
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val baseRadius = size.minDimension * 0.56f * glowScale.value
                    // Outer soft indigo/accent wash
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryGlow.copy(alpha = 0.28f * g),
                                secondaryGlow.copy(alpha = 0.14f * g),
                                accentGlow.copy(alpha = 0.05f * g),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = baseRadius,
                        ),
                        center = center,
                        radius = baseRadius,
                    )
                    // Tight bright core behind the emblem lockup
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFC084FC).copy(alpha = 0.18f * g),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = size.minDimension * 0.28f * glowScale.value,
                        ),
                        center = center,
                        radius = size.minDimension * 0.28f * glowScale.value,
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Subtle expanding luminous halo ring on cold-start arrival
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rAlpha = ringAlpha.value
            if (rAlpha > 0.005f) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val radius = (36.dp.toPx() + size.minDimension * 0.30f * ringProgress.value)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFC084FC).copy(alpha = rAlpha),
                            secondaryGlow.copy(alpha = rAlpha * 0.5f),
                        ),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                    style = Stroke(width = (2.5.dp.toPx() * (1f - ringProgress.value * 0.7f)).coerceAtLeast(0.8f)),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = lockupScale.value
                scaleY = lockupScale.value
            },
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        translationX = logoOffsetX.value * density
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        val s = sheenProgress.value
                        if (s in -0.5f..1.5f) {
                            val bandWidth = size.width * 0.55f
                            val startX = s * (size.width + bandWidth) - bandWidth
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.55f),
                                        Color(0xFFE9D5FF).copy(alpha = 0.32f),
                                        Color.Transparent,
                                    ),
                                    start = Offset(startX, 0f),
                                    end = Offset(startX + bandWidth * 0.85f, size.height),
                                ),
                                size = Size(size.width, size.height),
                                blendMode = BlendMode.SrcAtop,
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(Res.drawable.flixio_logo),
                    contentDescription = brandText,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier.clipToBounds(),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = brandText,
                    style = TextStyle(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 44.sp,
                        letterSpacing = (-1.3).sp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White,
                                Color(0xFFEDE9FE),
                            ),
                        ),
                    ),
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        alpha = wordAlpha.value
                        translationX = wordRevealOffsetX.value * density
                    },
                )
            }
        }
    }
}
