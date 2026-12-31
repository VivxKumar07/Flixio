package com.nuvio.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.NewYear2027Palette
import com.nuvio.app.core.ui.NewYearMetallicDigit
import com.nuvio.app.core.ui.OutfitFontFamily
import com.nuvio.app.features.settings.FlixioSpecialsSettingsRepository
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.app_brand_name
import nuvio.composeapp.generated.resources.flixio_logo
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StartupMote(
    val angleRad: Float,
    val startDistFactor: Float,
    val travelDistFactor: Float,
    val radiusDp: Float,
    val alpha: Float,
    val color: Color,
)

private data class FireworkSpark(
    val angleRad: Float,
    val speedFactor: Float,
    val radiusDp: Float,
    val color: Color,
)

@Composable
internal fun FlixioStartupAnimation(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val flixioSettings by remember {
        FlixioSpecialsSettingsRepository.ensureLoaded()
        FlixioSpecialsSettingsRepository.settings
    }.collectAsStateWithLifecycle()

    if (flixioSettings.newYear2027ThemeEnabled) {
        FlixioNewYear2027StartupAnimation(
            onFinished = onFinished,
            modifier = modifier,
        )
    } else {
        FlixioClassicStartupAnimation(
            onFinished = onFinished,
            modifier = modifier,
        )
    }
}

/**
 * Festive New Year 2026 → 2027 opening animation inspired by Flixora:
 * - Seamless warm obsidian backdrop (#090806) matching Android splash window color.
 * - Glossy 3D metallic gold "2 0 2" + brushed silver "6" arrives with golden aura & distant fireworks.
 * - The silver "6" flips away as golden "7" bursts in with radial shockwave, anamorphic champagne flare,
 *   and celebratory sparkle confetti.
 * - Beneath 2027, the FLIXIO emblem + gold-white wordmark unveils with "— HAPPY NEW YEAR —".
 * - Tapping anywhere skips immediately into the live app.
 */
@Composable
private fun FlixioNewYear2027StartupAnimation(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    val brandText = stringResource(Res.string.app_brand_name).uppercase()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val bgColor = NewYear2027Palette.ObsidianBg
    val goldLight = NewYear2027Palette.GoldLightest
    val goldBright = NewYear2027Palette.GoldBright
    val goldPrimary = NewYear2027Palette.GoldPrimary
    val goldDeep = NewYear2027Palette.GoldRich
    val coral = NewYear2027Palette.CoralOrnament

    val centerBurstSparks = remember {
        val palette = listOf(goldLight, goldBright, goldPrimary, coral, Color.White)
        List(28) { i ->
            val angle = (i * (360f / 28f)) * (PI / 180.0).toFloat()
            StartupMote(
                angleRad = angle,
                startDistFactor = 0.05f,
                travelDistFactor = 0.24f + (i % 4) * 0.075f,
                radiusDp = 1.6f + (i % 3) * 0.9f,
                alpha = 0.85f,
                color = palette[i % palette.size],
            )
        }
    }

    val fireworkSparks = remember {
        val palette = listOf(goldLight, goldBright, goldPrimary, coral)
        List(16) { i ->
            val angle = (i * (360f / 16f)) * (PI / 180.0).toFloat()
            FireworkSpark(
                angleRad = angle,
                speedFactor = 0.72f + (i % 3) * 0.16f,
                radiusDp = 1.4f + (i % 2) * 0.8f,
                color = palette[i % palette.size],
            )
        }
    }

    val ambientDust = remember {
        List(24) { i ->
            Triple(
                ((i * 37 + 13) % 100) / 100f,
                ((i * 53 + 29) % 100) / 100f,
                1.0f + (i % 4) * 0.55f,
            )
        }
    }

    // Animation timelines
    val glowAlpha = remember { Animatable(0f) }
    val glowScale = remember { Animatable(0.75f) }
    val yearEnter = remember { Animatable(0f) }
    val yearLift = remember { Animatable(0f) }
    val sixToSeven = remember { Animatable(0f) } // 0 = showing silver 6, 1 = showing gold 7
    val burstProgress = remember { Animatable(0f) }
    val shockwave = remember { Animatable(0f) }
    val flareAlpha = remember { Animatable(0f) }
    val flareProgress = remember { Animatable(0f) }
    val fireworkLeft = remember { Animatable(0f) }
    val fireworkRight = remember { Animatable(0f) }
    val dustProgress = remember { Animatable(0f) }
    val brandReveal = remember { Animatable(0f) }
    val brandShimmer = remember { Animatable(-0.6f) }
    val taglineReveal = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }
    val skipHintAlpha = remember { Animatable(0f) }

    val easeOutExpo = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
    val easeOutBackSoft = remember { CubicBezierEasing(0.22f, 1.18f, 0.36f, 1f) }
    val easeInOutCubic = remember { CubicBezierEasing(0.42f, 0f, 0.2f, 1f) }

    LaunchedEffect(lifecycle) {
        lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
        withFrameNanos { }
        withFrameNanos { }

        // Continuous rising golden dust throughout intro
        val dustJob = launch {
            dustProgress.animateTo(1f, tween(3_200))
        }

        // Act 1: 2026 (silver 6) pops in with warm golden spotlight & subtle corner fireworks
        coroutineScope {
            launch { glowAlpha.animateTo(1f, tween(520, easing = easeOutExpo)) }
            launch { glowScale.animateTo(1.04f, tween(650, easing = easeOutExpo)) }
            launch { yearEnter.animateTo(1f, tween(560, easing = easeOutBackSoft)) }
            launch { skipHintAlpha.animateTo(0.62f, tween(450)) }
            launch {
                delay(120L)
                fireworkLeft.animateTo(1f, tween(1_100, easing = easeOutExpo))
            }
            launch {
                delay(320L)
                fireworkRight.animateTo(1f, tween(1_150, easing = easeOutExpo))
            }
        }

        delay(180L)

        // Act 2: Dramatic flip 2026 → 2027 with shockwave, golden flare & confetti burst
        coroutineScope {
            launch { sixToSeven.animateTo(1f, tween(580, easing = easeOutBackSoft)) }
            launch {
                delay(160L)
                shockwave.animateTo(1f, tween(760, easing = easeOutExpo))
            }
            launch {
                delay(140L)
                burstProgress.animateTo(1f, tween(980, easing = easeOutExpo))
            }
            launch {
                delay(140L)
                flareAlpha.animateTo(1f, tween(140, easing = easeOutExpo))
                flareAlpha.animateTo(0f, tween(520, easing = easeInOutCubic))
            }
            launch {
                delay(140L)
                flareProgress.animateTo(1f, tween(600, easing = easeOutExpo))
            }
            launch {
                delay(240L)
                yearLift.animateTo(1f, tween(520, easing = easeOutExpo))
            }
        }

        // Act 3: FLIXIO lockup + "HAPPY NEW YEAR" tagline unveil with champagne shimmer
        coroutineScope {
            launch { brandReveal.animateTo(1f, tween(460, easing = easeOutExpo)) }
            launch {
                delay(140L)
                taglineReveal.animateTo(1f, tween(440, easing = easeOutExpo))
            }
            launch {
                delay(120L)
                brandShimmer.animateTo(1.6f, tween(620, easing = easeInOutCubic))
            }
        }

        delay(420L)

        // Act 4: Poised breath & silky zoom-dissolve into live app
        coroutineScope {
            launch { skipHintAlpha.animateTo(0f, tween(180)) }
            launch { glowScale.animateTo(1.18f, tween(340, easing = easeInOutCubic)) }
            launch { exitScale.animateTo(1.06f, tween(340, easing = easeInOutCubic)) }
            launch { exitAlpha.animateTo(0f, tween(320, easing = easeInOutCubic)) }
        }
        dustJob.cancel()
        currentOnFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { currentOnFinished() },
            )
            .drawBehind {
                val g = glowAlpha.value
                val minDim = size.minDimension
                val center = Offset(size.width * 0.5f, size.height * 0.47f)

                if (g > 0.005f) {
                    // Wide warm obsidian-gold halo
                    val outerRadius = minDim * 0.72f * glowScale.value
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                goldPrimary.copy(alpha = 0.24f * g),
                                goldDeep.copy(alpha = 0.13f * g),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = outerRadius,
                        ),
                        center = center,
                        radius = outerRadius,
                    )

                    // Concentrated champagne core behind 2027
                    val innerRadius = minDim * 0.34f * glowScale.value
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                goldLight.copy(alpha = 0.20f * g),
                                goldBright.copy(alpha = 0.08f * g),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = innerRadius,
                        ),
                        center = center,
                        radius = innerRadius,
                    )

                    // Floor reflection
                    val floorCenter = Offset(size.width * 0.5f, size.height * 0.58f)
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                goldPrimary.copy(alpha = 0.12f * g),
                                Color.Transparent,
                            ),
                            center = floorCenter,
                            radius = minDim * 0.46f,
                        ),
                        topLeft = Offset(floorCenter.x - minDim * 0.46f, floorCenter.y - 26.dp.toPx()),
                        size = Size(minDim * 0.92f, 52.dp.toPx()),
                    )
                }

                // Anamorphic champagne horizon flare on 6 → 7 transition
                val fAlpha = flareAlpha.value
                if (fAlpha > 0.005f) {
                    val fWidth = size.width * (0.28f + 0.76f * flareProgress.value)
                    val flareHeight = (3.2f - 1.5f * flareProgress.value).dp.toPx()
                    val left = center.x - fWidth * 0.5f
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                goldDeep.copy(alpha = 0.35f * fAlpha),
                                goldBright.copy(alpha = 0.88f * fAlpha),
                                Color.White.copy(alpha = 0.96f * fAlpha),
                                goldLight.copy(alpha = 0.86f * fAlpha),
                                goldPrimary.copy(alpha = 0.36f * fAlpha),
                                Color.Transparent,
                            ),
                            startX = left,
                            endX = left + fWidth,
                        ),
                        topLeft = Offset(left, center.y - flareHeight * 0.5f),
                        size = Size(fWidth, flareHeight),
                        cornerRadius = CornerRadius(flareHeight * 0.5f, flareHeight * 0.5f),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Fireworks, rising golden stardust, expanding shockwave & spark burst
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dp = dustProgress.value
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.47f)
            val minDim = size.minDimension

            // Gentle drifting stardust
            ambientDust.forEachIndexed { idx, (xFrac, yStart, rDp) ->
                val y = ((yStart - dp * (0.22f + (idx % 3) * 0.06f)) % 1f).let { if (it < 0f) it + 1f else it }
                val twinkle = 0.4f + 0.6f * sin(dp * 12f + idx * 1.3f)
                drawCircle(
                    color = goldLight.copy(alpha = 0.36f * twinkle * glowAlpha.value),
                    radius = rDp.dp.toPx(),
                    center = Offset(w * xFrac, h * y),
                )
            }

            // Corner celebratory firework bursts
            fun drawFirework(progress: Float, origin: Offset, maxR: Float) {
                if (progress <= 0.01f || progress >= 0.99f) return
                val fAlpha = (1f - progress) * (1f - progress) * 0.78f
                fireworkSparks.forEach { sp ->
                    val dist = maxR * progress * sp.speedFactor
                    val sx = origin.x + cos(sp.angleRad) * dist
                    val sy = origin.y + sin(sp.angleRad) * dist
                    val tailX = origin.x + cos(sp.angleRad) * (dist * 0.76f)
                    val tailY = origin.y + sin(sp.angleRad) * (dist * 0.76f)
                    drawLine(
                        color = sp.color.copy(alpha = fAlpha * 0.55f),
                        start = Offset(tailX, tailY),
                        end = Offset(sx, sy),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = sp.color.copy(alpha = fAlpha),
                        radius = sp.radiusDp.dp.toPx() * (1f - progress * 0.4f),
                        center = Offset(sx, sy),
                    )
                }
            }

            drawFirework(fireworkLeft.value, Offset(w * 0.18f, h * 0.24f), minDim * 0.22f)
            drawFirework(fireworkRight.value, Offset(w * 0.82f, h * 0.20f), minDim * 0.24f)

            // Expanding golden shockwave ring when 6 turns into 7
            val sw = shockwave.value
            if (sw in 0.01f..0.99f) {
                val rAlpha = (1f - sw) * (1f - sw) * 0.72f
                val radius = 38.dp.toPx() + minDim * 0.36f * sw
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            goldBright.copy(alpha = rAlpha),
                            goldPrimary.copy(alpha = rAlpha * 0.45f),
                            goldLight.copy(alpha = rAlpha * 0.9f),
                            coral.copy(alpha = rAlpha * 0.35f),
                            goldBright.copy(alpha = rAlpha),
                        ),
                        center = center,
                    ),
                    radius = radius,
                    center = center,
                    style = Stroke(width = (2.6.dp.toPx() * (1f - sw * 0.72f)).coerceAtLeast(0.8f)),
                )
            }

            // Golden confetti spark burst radiating from center
            val bp = burstProgress.value
            if (bp in 0.01f..0.99f) {
                val fade = (1f - bp * 0.9f).coerceIn(0f, 1f)
                centerBurstSparks.forEach { mote ->
                    val dist = minDim * (mote.startDistFactor + mote.travelDistFactor * bp)
                    val pos = Offset(
                        x = center.x + cos(mote.angleRad) * dist,
                        y = center.y + sin(mote.angleRad) * dist + bp * bp * 26.dp.toPx(),
                    )
                    drawCircle(
                        color = mote.color.copy(alpha = mote.alpha * fade),
                        radius = mote.radiusDp.dp.toPx() * (1f - bp * 0.45f),
                        center = pos,
                    )
                }
            }
        }

        // Center hero lockup: 2026→2027 metallic numerals + FLIXIO + HAPPY NEW YEAR
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = exitScale.value
                scaleY = exitScale.value
            },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.graphicsLayer {
                    val s = 0.78f + 0.22f * yearEnter.value
                    scaleX = s
                    scaleY = s
                    alpha = yearEnter.value.coerceIn(0f, 1f)
                    translationY = -12.dp.toPx() * yearLift.value
                },
            ) {
                NewYearMetallicDigit(digit = "2", fontSize = 86.sp, isSilver = false)
                NewYearMetallicDigit(digit = "0", fontSize = 86.sp, isSilver = false)
                NewYearMetallicDigit(digit = "2", fontSize = 86.sp, isSilver = false)

                // Slot swapping brushed silver "6" → gleaming golden "7"
                Box(contentAlignment = Alignment.Center) {
                    val flip = sixToSeven.value.coerceIn(0f, 1f)
                    val sixAlpha = (1f - flip * 2.1f).coerceIn(0f, 1f)
                    val sevenAlpha = ((flip - 0.35f) * 1.85f).coerceIn(0f, 1f)
                    if (sixAlpha > 0.01f) {
                        NewYearMetallicDigit(
                            digit = "6",
                            fontSize = 86.sp,
                            isSilver = true,
                            modifier = Modifier.graphicsLayer {
                                alpha = sixAlpha
                                rotationX = flip * 95f
                                translationY = -flip * 26.dp.toPx()
                                scaleX = 1f - flip * 0.16f
                                scaleY = 1f - flip * 0.16f
                            },
                        )
                    }
                    if (sevenAlpha > 0.01f) {
                        val pop = 0.74f + 0.26f * ((flip - 0.3f) / 0.7f).coerceIn(0f, 1.15f)
                        NewYearMetallicDigit(
                            digit = "7",
                            fontSize = 86.sp,
                            isSilver = false,
                            modifier = Modifier.graphicsLayer {
                                alpha = sevenAlpha
                                rotationX = -(1f - flip) * 90f
                                translationY = (1f - flip) * 28.dp.toPx()
                                scaleX = pop
                                scaleY = pop
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Brand lockup unveiled beneath 2027
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .graphicsLayer {
                        alpha = brandReveal.value
                        translationY = (1f - brandReveal.value) * 18.dp.toPx()
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        val s = brandShimmer.value
                        if (s in -0.5f..1.5f) {
                            val band = size.width * 0.42f
                            val sx = s * (size.width + band) - band
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        goldLight.copy(alpha = 0.65f),
                                        Color.White.copy(alpha = 0.45f),
                                        Color.Transparent,
                                    ),
                                    start = Offset(sx, 0f),
                                    end = Offset(sx + band, size.height),
                                ),
                                blendMode = BlendMode.SrcAtop,
                            )
                        }
                    },
            ) {
                Image(
                    painter = painterResource(Res.drawable.flixio_logo),
                    contentDescription = brandText,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(34.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = brandText,
                    style = TextStyle(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp,
                        letterSpacing = 5.sp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White,
                                NewYear2027Palette.ChampagneText,
                                goldPrimary,
                            ),
                        ),
                    ),
                    maxLines = 1,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Spaced tagline: — HAPPY NEW YEAR —
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = taglineReveal.value
                    translationY = (1f - taglineReveal.value) * 10.dp.toPx()
                },
            ) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, goldPrimary.copy(alpha = 0.7f)),
                            ),
                        ),
                )
                Text(
                    text = "HAPPY NEW YEAR",
                    style = TextStyle(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 3.2.sp,
                        color = NewYear2027Palette.ChampagneText.copy(alpha = 0.85f),
                    ),
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(goldPrimary.copy(alpha = 0.7f), Color.Transparent),
                            ),
                        ),
                )
            }
        }

        // Subtle bottom skip cue
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .graphicsLayer { alpha = skipHintAlpha.value }
                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(999.dp))
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Text(
                text = "TAP TO SKIP",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp,
                letterSpacing = 2.2.sp,
                color = NewYear2027Palette.WarmMutedText,
            )
        }
    }
}

/**
 * Original cinema-grade Flixio startup animation used when the New Year 2027 theme is disabled.
 */
@Composable
private fun FlixioClassicStartupAnimation(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    val brandText = stringResource(Res.string.app_brand_name)
    val characters = remember(brandText) { brandText.toList() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val density = LocalDensity.current

    val bgColor = Color(0xFF06060A)
    val deepViolet = Color(0xFF5B21B6)
    val electricPurple = Color(0xFF7C3AED)
    val orchidGlow = Color(0xFFA855F7)
    val lilacSpecular = Color(0xFFE879F9)
    val indigoCore = Color(0xFF6366F1)

    val emblemSizeDp = 66.dp
    val lockupGapDp = 12.dp
    val emblemSizePx = with(density) { emblemSizeDp.toPx() }

    var lockupWidthPx by remember { mutableFloatStateOf(0f) }
    val centerShiftPx = remember(lockupWidthPx, emblemSizePx) {
        if (lockupWidthPx > emblemSizePx) (lockupWidthPx - emblemSizePx) * 0.5f else 0f
    }

    val motes = remember {
        listOf(
            StartupMote(0.25f, 0.08f, 0.30f, 1.8f, 0.65f, lilacSpecular),
            StartupMote(0.95f, 0.10f, 0.36f, 1.4f, 0.50f, Color.White),
            StartupMote(1.62f, 0.09f, 0.28f, 2.0f, 0.45f, orchidGlow),
            StartupMote(2.35f, 0.11f, 0.34f, 1.5f, 0.55f, indigoCore),
            StartupMote(3.05f, 0.08f, 0.32f, 1.7f, 0.60f, lilacSpecular),
            StartupMote(3.85f, 0.12f, 0.38f, 1.3f, 0.48f, Color.White),
            StartupMote(4.52f, 0.09f, 0.29f, 2.1f, 0.44f, electricPurple),
            StartupMote(5.30f, 0.10f, 0.35f, 1.5f, 0.58f, orchidGlow),
            StartupMote(5.90f, 0.08f, 0.26f, 1.2f, 0.52f, Color.White),
            StartupMote(1.22f, 0.13f, 0.40f, 1.1f, 0.40f, indigoCore),
        )
    }

    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.84f) }
    val logoGlideFraction = remember { Animatable(1f) }
    val sheenProgress = remember { Animatable(-0.7f) }
    val flareProgress = remember { Animatable(0f) }
    val flareAlpha = remember { Animatable(0f) }
    val glowAlpha = remember { Animatable(0f) }
    val glowScale = remember { Animatable(0.72f) }
    val ringOneProgress = remember { Animatable(0f) }
    val ringTwoProgress = remember { Animatable(0f) }
    val moteProgress = remember { Animatable(0f) }
    val charReveals = remember(characters.size) { List(characters.size) { Animatable(0f) } }
    val wordShimmer = remember { Animatable(-0.5f) }
    val lockupScale = remember { Animatable(1f) }
    val exitAlpha = remember { Animatable(1f) }

    val easeOutExpo = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
    val easeOutBackSoft = remember { CubicBezierEasing(0.22f, 1.16f, 0.36f, 1f) }
    val easeInOutCubic = remember { CubicBezierEasing(0.42f, 0f, 0.2f, 1f) }

    LaunchedEffect(lifecycle) {
        lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
        withFrameNanos { }
        withFrameNanos { }

        coroutineScope {
            launch { logoAlpha.animateTo(1f, tween(220, easing = easeOutExpo)) }
            launch { logoScale.animateTo(1.06f, tween(420, easing = easeOutBackSoft)) }
            launch { glowAlpha.animateTo(1f, tween(460, easing = easeOutExpo)) }
            launch { glowScale.animateTo(1.02f, tween(560, easing = easeOutExpo)) }
            launch {
                flareAlpha.animateTo(1f, tween(130, easing = easeOutExpo))
                flareAlpha.animateTo(0f, tween(480, easing = easeInOutCubic))
            }
            launch { flareProgress.animateTo(1f, tween(560, easing = easeOutExpo)) }
            launch { ringOneProgress.animateTo(1f, tween(680, easing = easeOutExpo)) }
            launch {
                delay(95L)
                ringTwoProgress.animateTo(1f, tween(700, easing = easeOutExpo))
            }
            launch {
                delay(60L)
                moteProgress.animateTo(1f, tween(980, easing = easeOutExpo))
            }
            launch {
                delay(110L)
                sheenProgress.animateTo(1.7f, tween(520, easing = easeInOutCubic))
            }
        }

        coroutineScope {
            launch { logoScale.animateTo(1f, tween(420, easing = easeOutExpo)) }
            launch { logoGlideFraction.animateTo(0f, tween(460, easing = easeOutExpo)) }
            charReveals.forEachIndexed { idx, anim ->
                launch {
                    delay(55L + idx * 42L)
                    anim.animateTo(1f, tween(360, easing = easeOutExpo))
                }
            }
            launch {
                delay(240L)
                wordShimmer.animateTo(1.5f, tween(460, easing = easeInOutCubic))
            }
        }

        coroutineScope {
            launch { glowScale.animateTo(1.16f, tween(300, easing = easeInOutCubic)) }
            launch { lockupScale.animateTo(1.07f, tween(320, easing = easeInOutCubic)) }
            launch { glowAlpha.animateTo(0f, tween(280, easing = easeInOutCubic)) }
            launch { exitAlpha.animateTo(0f, tween(310, easing = easeInOutCubic)) }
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
                val minDim = size.minDimension
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                if (g > 0.005f) {
                    val outerRadius = minDim * 0.64f * glowScale.value
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                electricPurple.copy(alpha = 0.28f * g),
                                deepViolet.copy(alpha = 0.16f * g),
                                indigoCore.copy(alpha = 0.07f * g),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = outerRadius,
                        ),
                        center = center,
                        radius = outerRadius,
                    )
                    val innerRadius = minDim * 0.30f * glowScale.value
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                orchidGlow.copy(alpha = 0.24f * g),
                                lilacSpecular.copy(alpha = 0.09f * g),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = innerRadius,
                        ),
                        center = center,
                        radius = innerRadius,
                    )
                }
                val fAlpha = flareAlpha.value
                if (fAlpha > 0.005f) {
                    val fWidth = size.width * (0.28f + 0.72f * flareProgress.value)
                    val flareHeight = (2.8f - 1.4f * flareProgress.value).dp.toPx()
                    val left = center.x - fWidth * 0.5f
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                indigoCore.copy(alpha = 0.42f * fAlpha),
                                lilacSpecular.copy(alpha = 0.88f * fAlpha),
                                Color.White.copy(alpha = 0.96f * fAlpha),
                                orchidGlow.copy(alpha = 0.85f * fAlpha),
                                electricPurple.copy(alpha = 0.36f * fAlpha),
                                Color.Transparent,
                            ),
                            startX = left,
                            endX = left + fWidth,
                        ),
                        topLeft = Offset(left, center.y - flareHeight * 0.5f),
                        size = Size(fWidth, flareHeight),
                        cornerRadius = CornerRadius(flareHeight * 0.5f, flareHeight * 0.5f),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val minDim = size.minDimension
            fun drawRing(progress: Float, baseStrokeDp: Float, color: Color, radiusFactor: Float) {
                if (progress <= 0.005f || progress >= 0.995f) return
                val rAlpha = (1f - progress) * (1f - progress) * 0.72f
                val radius = 34.dp.toPx() + minDim * radiusFactor * progress
                val strokeWidth = (baseStrokeDp.dp.toPx() * (1f - progress * 0.75f)).coerceAtLeast(0.75f)
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            color.copy(alpha = rAlpha),
                            indigoCore.copy(alpha = rAlpha * 0.45f),
                            lilacSpecular.copy(alpha = rAlpha * 0.9f),
                            color.copy(alpha = rAlpha * 0.3f),
                            color.copy(alpha = rAlpha),
                        ),
                        center = center,
                    ),
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokeWidth),
                )
            }
            drawRing(ringOneProgress.value, 2.2f, orchidGlow, 0.28f)
            drawRing(ringTwoProgress.value, 1.4f, indigoCore, 0.38f)
            val mp = moteProgress.value
            if (mp in 0.005f..0.995f) {
                val mFade = (if (mp < 0.2f) mp / 0.2f else 1f - (mp - 0.2f) / 0.8f).coerceIn(0f, 1f)
                motes.forEach { mote ->
                    val dist = minDim * (mote.startDistFactor + mote.travelDistFactor * mp)
                    drawCircle(
                        color = mote.color.copy(alpha = mote.alpha * mFade),
                        radius = mote.radiusDp.dp.toPx() * (0.7f + 0.5f * (1f - mp)),
                        center = Offset(
                            x = center.x + cos(mote.angleRad) * dist,
                            y = center.y + sin(mote.angleRad) * dist,
                        ),
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .onSizeChanged { size -> if (size.width > 0) lockupWidthPx = size.width.toFloat() }
                .graphicsLayer {
                    scaleX = lockupScale.value
                    scaleY = lockupScale.value
                },
        ) {
            Box(
                modifier = Modifier
                    .size(emblemSizeDp)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        translationX = centerShiftPx * logoGlideFraction.value
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        val s = sheenProgress.value
                        if (s in -0.6f..1.6f) {
                            val bandWidth = size.width * 0.58f
                            val startX = s * (size.width + bandWidth) - bandWidth
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.62f),
                                        Color(0xFFF5D0FE).copy(alpha = 0.34f),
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
            Spacer(modifier = Modifier.width(lockupGapDp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val ws = wordShimmer.value
                        if (ws in -0.45f..1.45f) {
                            val band = size.width * 0.36f
                            val sx = ws * (size.width + band) - band
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        lilacSpecular.copy(alpha = 0.55f),
                                        Color.White.copy(alpha = 0.45f),
                                        Color.Transparent,
                                    ),
                                    start = Offset(sx, 0f),
                                    end = Offset(sx + band, size.height),
                                ),
                                blendMode = BlendMode.SrcAtop,
                            )
                        }
                    },
            ) {
                characters.forEachIndexed { index, ch ->
                    val reveal = charReveals.getOrNull(index)?.value ?: 0f
                    Text(
                        text = ch.toString(),
                        style = TextStyle(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 44.sp,
                            letterSpacing = (-1.1).sp,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White, Color(0xFFF3E8FF), Color(0xFFD8B4FE)),
                            ),
                        ),
                        maxLines = 1,
                        modifier = Modifier.graphicsLayer {
                            alpha = reveal
                            translationY = (1f - reveal) * 14f * density.density
                            val s = 0.90f + 0.10f * reveal
                            scaleX = s
                            scaleY = s
                        },
                    )
                }
            }
        }
    }
}
