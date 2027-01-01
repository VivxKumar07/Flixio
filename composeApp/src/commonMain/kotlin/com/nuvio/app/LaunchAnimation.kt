package com.nuvio.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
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
import com.nuvio.app.core.ui.OutfitFontFamily
import com.nuvio.app.features.settings.FlixioSpecialsSettingsRepository
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.app_brand_name
import nuvio.composeapp.generated.resources.flixio_logo
import nuvio.composeapp.generated.resources.ny_202
import nuvio.composeapp.generated.resources.ny_6
import nuvio.composeapp.generated.resources.ny_7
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

private data class IntroSpark(
    val vx: Float,
    val vy: Float,
    val radiusDp: Float,
    val silver: Boolean,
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

private const val INTRO_ENTER_END = 0.62f
private const val INTRO_SWAP_AT = 1.10f
private const val INTRO_SWAP_DUR = 0.72f
private const val INTRO_HOLD_END = 2.85f
private const val INTRO_TOTAL = 3.45f
private const val INTRO_TOTAL_MS = 3450

private fun clamp01(x: Float): Float = x.coerceIn(0f, 1f)

private fun easeOutQuint(t: Float): Float {
    val u = 1f - clamp01(t)
    return 1f - u * u * u * u * u
}

private fun easeInCubic(t: Float): Float {
    val x = clamp01(t)
    return x * x * x
}

private fun easeInOutCubic(t: Float): Float {
    val x = clamp01(t)
    return if (x < 0.5f) {
        4f * x * x * x
    } else {
        val u = -2f * x + 2f
        1f - (u * u * u) / 2f
    }
}

private fun easeOutBack(t: Float): Float {
    val x = clamp01(t)
    val c1 = 1.55f
    val c3 = c1 + 1f
    val u = x - 1f
    return 1f + c3 * u * u * u + c1 * u * u
}

private val IntroSparks: List<IntroSpark> = List(26) { i ->
    val ang = i * (2.0 * PI / 26.0)
    val spd = 95f + (i % 5) * 38f
    IntroSpark(
        vx = (cos(ang) * spd).toFloat(),
        vy = (sin(ang) * spd).toFloat() - 48f,
        radiusDp = 2.0f + (i % 3) * 1.25f,
        silver = i % 2 == 0,
    )
}

/**
 * Silky 60fps GPU-friendly New Year 2026 → 2027 foil balloon splash overlay
 * matching Tuneify APK & Tuneify Desktop v1.3.1.
 *
 * - Keeps "202" rock-solid in place with a continuous gentle vertical float.
 * - Animates ONLY the trailing digit: silver "6" anticipates, lifts/rotates/scales/fades out
 *   while releasing silver + gold spark particles, and gold "7" springs into the exact same slot.
 * - Displays the original Flixio emblem + wordmark, subtle "— HAPPY NEW YEAR —" caption,
 *   and "TAP TO SKIP".
 * - Uses only GPU graphicsLayer transforms and simple Canvas circles.
 */
@Composable
private fun FlixioNewYear2027StartupAnimation(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    val brandText = stringResource(Res.string.app_brand_name).lowercase()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val progress = remember { Animatable(0f) }

    LaunchedEffect(lifecycle) {
        lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
        // Let the first two cold-start frames settle so the animation begins smoothly without jank.
        withFrameNanos { }
        withFrameNanos { }
        progress.animateTo(
            targetValue = INTRO_TOTAL,
            animationSpec = tween(durationMillis = INTRO_TOTAL_MS, easing = LinearEasing),
        )
        currentOnFinished()
    }

    val interactionSource = remember { MutableInteractionSource() }

    // Proportional dimensions matching the composed ny2027_foil.png (737×320)
    val stageH = 112.dp
    val w202 = 191.dp
    val hDigit = 102.dp
    val w6 = 67.dp
    val w7 = 66.dp
    val digitGap = 2.dp

    val champagne = NewYear2027Palette.GoldPrimary
    val starlight = NewYear2027Palette.GoldLightest
    val indigoGlow = NewYear2027Palette.DarkIndigoGlow
    val silverSparkColor = Color(0xFFE1E8F4)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val elapsed = progress.value
                val dissolveT = easeInOutCubic(clamp01((elapsed - INTRO_HOLD_END) / (INTRO_TOTAL - INTRO_HOLD_END)))
                alpha = 1f - dissolveT
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .background(NewYear2027Palette.ObsidianBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { currentOnFinished() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Soft radial backdrop bloom + targeted 4th-digit shimmer + 6 → 7 foil sparks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val elapsed = progress.value
            val enterT = easeOutQuint(clamp01(elapsed / INTRO_ENTER_END))
            val dissolveT = easeInOutCubic(clamp01((elapsed - INTRO_HOLD_END) / (INTRO_TOTAL - INTRO_HOLD_END)))
            val overlayAlpha = 1f - dissolveT
            val swapT = clamp01((elapsed - INTRO_SWAP_AT) / INTRO_SWAP_DUR)

            val cx = size.width / 2f
            val cy = size.height / 2f

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        champagne.copy(alpha = 0.16f * enterT.coerceAtLeast(0.4f) * overlayAlpha),
                        indigoGlow.copy(alpha = 0.22f * overlayAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy * 0.88f),
                    radius = size.minDimension * 0.65f,
                ),
            )

            // Origin centered over the 4th digit slot ("6" → "7")
            val totalW = (w202 + digitGap + w6).toPx()
            val digitOffsetX = (totalW / 2f) - (w6.toPx() * 0.48f)
            val originX = cx + digitOffsetX
            val originY = cy - 30.dp.toPx()

            // Subtle warm golden bloom pulse behind the 4th digit as "7" locks in
            if (swapT > 0.08f) {
                val u = clamp01((swapT - 0.08f) / 0.85f)
                val popBloom = sin(u * PI).toFloat() * 0.44f
                if (popBloom > 0.01f) {
                    val rPx = 92.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                starlight.copy(alpha = popBloom * overlayAlpha),
                                champagne.copy(alpha = popBloom * 0.55f * overlayAlpha),
                                Color.Transparent,
                            ),
                            center = Offset(originX, originY),
                            radius = rPx,
                        ),
                        radius = rPx,
                        center = Offset(originX, originY),
                    )
                }
            }

            // Delicate silver & gold foil dust radiating gently off "6" as it transitions into "7"
            if (elapsed > INTRO_SWAP_AT && elapsed < INTRO_SWAP_AT + 1.35f) {
                val pt = elapsed - INTRO_SWAP_AT
                val fadeRaw = 1f - clamp01(pt / 1.35f)
                val fade = fadeRaw * fadeRaw * overlayAlpha
                for (sp in IntroSparks) {
                    val px = originX + sp.vx * pt * density * 0.62f
                    val py = originY + (sp.vy * pt + 150f * pt * pt) * density * 0.62f
                    val col = if (sp.silver) {
                        silverSparkColor.copy(alpha = 0.85f * fade)
                    } else {
                        champagne.copy(alpha = 0.88f * fade)
                    }
                    drawCircle(
                        color = col,
                        radius = sp.radiusDp.dp.toPx(),
                        center = Offset(px, py),
                    )
                }
            }
        }

        // Center Stage: Balloon Row + Original Clean Flixio Brand Lockup
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.graphicsLayer {
                val elapsed = progress.value
                val enterT = easeOutQuint(clamp01(elapsed / INTRO_ENTER_END))
                val dissolveT = easeInOutCubic(clamp01((elapsed - INTRO_HOLD_END) / (INTRO_TOTAL - INTRO_HOLD_END)))
                val stageScale = (0.92f + 0.08f * enterT) * (1f + 0.03f * dissolveT)
                scaleX = stageScale
                scaleY = stageScale
            },
        ) {
            // Balloon row: "202" stays rock-solid; slot 4 seamlessly swaps "6" → "7"
            Row(
                modifier = Modifier
                    .height(stageH)
                    .graphicsLayer {
                        val elapsed = progress.value
                        translationY = (sin(elapsed * 2.4f) * 3.8f).dp.toPx()
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(digitGap),
            ) {
                Image(
                    painter = painterResource(Res.drawable.ny_202),
                    contentDescription = "202",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(width = w202, height = stageH)
                        .graphicsLayer {
                            val elapsed = progress.value
                            alpha = easeOutQuint(clamp01(elapsed / INTRO_ENTER_END))
                        },
                )

                // Overlapping 4th digit slot so silver "6" and gold "7" occupy the EXACT same slot
                Box(
                    modifier = Modifier.size(width = w6, height = stageH),
                    contentAlignment = Alignment.Center,
                ) {
                    // Silver "6": steady -> brief anticipation -> lifts/rotates/scales/fades out
                    Image(
                        painter = painterResource(Res.drawable.ny_6),
                        contentDescription = "6",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(width = w6, height = hDigit)
                            .graphicsLayer {
                                val elapsed = progress.value
                                val enterT = easeOutQuint(clamp01(elapsed / INTRO_ENTER_END))
                                val swapT = clamp01((elapsed - INTRO_SWAP_AT) / INTRO_SWAP_DUR)
                                val outT = easeInCubic(clamp01(swapT / 0.62f))
                                val antT = if (elapsed >= INTRO_SWAP_AT) {
                                    1f
                                } else {
                                    clamp01((elapsed - (INTRO_SWAP_AT - 0.18f)) / 0.18f)
                                }

                                alpha = (enterT * (1f - outT)).coerceIn(0f, 1f)
                                val s = (0.90f + 0.10f * enterT) * (1f + 0.07f * antT * (1f - outT) - 0.24f * outT)
                                scaleX = s
                                scaleY = s
                                translationY = (-outT * 44f - antT * 4f * (1f - outT)).dp.toPx()
                                rotationZ = outT * 28f + antT * 4f * (1f - outT)
                            },
                    )

                    // Gold "7": overlaps right behind "6" lifting away, springs smoothly into place
                    Image(
                        painter = painterResource(Res.drawable.ny_7),
                        contentDescription = "7",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(width = w7, height = hDigit)
                            .graphicsLayer {
                                val elapsed = progress.value
                                val swapT = clamp01((elapsed - INTRO_SWAP_AT) / INTRO_SWAP_DUR)
                                val inRaw = clamp01((swapT - 0.16f) / 0.84f)
                                val inEase = easeOutBack(inRaw)
                                val inAlpha = easeOutQuint(clamp01(inRaw * 1.45f))

                                alpha = inAlpha.coerceIn(0f, 1f)
                                val s = 0.56f + 0.44f * inEase
                                scaleX = s
                                scaleY = s
                                translationY = ((1f - inEase) * 48f).dp.toPx()
                                rotationZ = (1f - easeOutQuint(inRaw)) * -20f
                            },
                    )
                }
            }

            // Clean original Flixio logo + wordmark
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.graphicsLayer {
                    val elapsed = progress.value
                    val brandT = easeOutQuint(clamp01((elapsed - 0.35f) / 0.72f))
                    alpha = brandT
                    translationY = ((1f - brandT) * 14f).dp.toPx()
                },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(Res.drawable.flixio_logo),
                        contentDescription = brandText,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(30.dp),
                    )
                    Text(
                        text = brandText,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 32.sp,
                        letterSpacing = (-0.4).sp,
                        color = Color.White,
                        maxLines = 1,
                    )
                }

                // Subtle "— HAPPY NEW YEAR —" caption once "7" clicks into place
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.graphicsLayer {
                        val elapsed = progress.value
                        alpha = easeOutQuint(clamp01((elapsed - (INTRO_SWAP_AT + 0.34f)) / 0.55f))
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(1.dp)
                            .background(champagne.copy(alpha = 0.5f)),
                    )
                    Text(
                        text = "HAPPY NEW YEAR",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.2.sp,
                        color = champagne.copy(alpha = 0.90f),
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(1.dp)
                            .background(champagne.copy(alpha = 0.5f)),
                    )
                }
            }
        }

        // Bottom hint
        Text(
            text = "TAP TO SKIP",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.6.sp,
            color = Color.White.copy(alpha = 0.36f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp),
        )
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
