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

private const val INTRO_TOTAL = 3.55f
private const val INTRO_TOTAL_MS = 3550
private const val INTRO_HOLD_END = 3.05f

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
    val c1 = 1.40f
    val c3 = c1 + 1f
    val u = x - 1f
    return 1f + c3 * u * u * u + c1 * u * u
}

private data class CinemaGlintSpec(
    val xOffsetFrac: Float,
    val yOffsetDp: Float,
    val driftYDp: Float,
    val radiusDp: Float,
    val phase: Float,
)

private val CinemaGlints = List(14) { i ->
    val spread = ((i / 13f) - 0.5f) * 1.15f
    CinemaGlintSpec(
        xOffsetFrac = spread,
        yOffsetDp = ((i * 23) % 44 - 22).toFloat(),
        driftYDp = 28f + (i % 4) * 16f,
        radiusDp = 1.1f + (i % 3) * 0.55f,
        phase = i * 0.85f,
    )
}

/**
 * Flixio's own cinema-grade New Year 2027 startup animation:
 * - Act 1 (0.0–0.9s): Full-size 66.dp Flixio "F" emblem premieres at center with a
 *   champagne aperture ring & horizontal anamorphic glint, then glides left as the
 *   original bold "Flixio" wordmark (44.sp ExtraBold, Outfit) reveals letter by letter
 *   with a diagonal golden specular sheen.
 * - Act 2 (0.8–1.45s): The Flixio lockup lifts smoothly to frame the real 3D foil
 *   "2026" balloons arriving below, sized proportionally to match the brand width.
 * - Act 3 (1.45–2.25s): Smooth vertical cinema reel swap on the 4th digit — silver "6"
 *   glides up and fades away while gold "7" rises cleanly into place with a warm glint
 *   and delicate rising champagne dust.
 * - Act 4–5 (2.20–3.55s): "— HAPPY NEW YEAR —" unveils, final sheen sweeps across
 *   "Flixio", then smooth zoom-dissolve into the app. Tap anywhere to skip.
 */
@Composable
private fun FlixioNewYear2027StartupAnimation(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    val brandText = stringResource(Res.string.app_brand_name)
    val characters = remember(brandText) { brandText.toList() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }

    val emblemSizeDp = 66.dp
    val lockupGapDp = 12.dp
    val emblemSizePx = with(density) { emblemSizeDp.toPx() }
    var lockupWidthPx by remember { mutableFloatStateOf(0f) }
    val centerShiftPx = remember(lockupWidthPx, emblemSizePx) {
        if (lockupWidthPx > emblemSizePx) (lockupWidthPx - emblemSizePx) * 0.5f else 0f
    }

    LaunchedEffect(lifecycle) {
        lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
        withFrameNanos { }
        withFrameNanos { }
        progress.animateTo(
            targetValue = INTRO_TOTAL,
            animationSpec = tween(durationMillis = INTRO_TOTAL_MS, easing = LinearEasing),
        )
        currentOnFinished()
    }

    val interactionSource = remember { MutableInteractionSource() }

    // Real 3D foil balloons sized cleanly to balance the full-size [F] Flixio lockup above
    val stageH = 90.dp
    val w202 = 153.dp
    val hDigit = 82.dp
    val w6 = 54.dp
    val w7 = 53.dp
    val digitGap = 2.dp

    val champagne = NewYear2027Palette.GoldPrimary
    val lightGold = NewYear2027Palette.GoldBright
    val starlight = NewYear2027Palette.GoldLightest
    val warmGold = NewYear2027Palette.GoldRich
    val indigoGlow = NewYear2027Palette.DarkIndigoGlow

    val elapsed = progress.value
    val dissolveT = easeInOutCubic(clamp01((elapsed - INTRO_HOLD_END) / (INTRO_TOTAL - INTRO_HOLD_END)))
    val overlayAlpha = 1f - dissolveT

    // Act 1: Emblem premiere + glide + letter-by-letter Flixio reveal
    val logoEnter = easeOutQuint(clamp01(elapsed / 0.34f))
    val logoPop = if (elapsed < 0.42f) {
        0.84f + 0.22f * easeOutBack(clamp01(elapsed / 0.42f))
    } else {
        1.06f - 0.06f * easeOutQuint(clamp01((elapsed - 0.42f) / 0.36f))
    }
    val glideT = easeOutQuint(clamp01((elapsed - 0.36f) / 0.48f))
    val logoSheen = -0.7f + 2.4f * easeInOutCubic(clamp01((elapsed - 0.14f) / 0.56f))
    val wordSheen1 = -0.55f + 2.1f * easeInOutCubic(clamp01((elapsed - 0.68f) / 0.54f))
    val wordSheen2 = -0.55f + 2.1f * easeInOutCubic(clamp01((elapsed - 2.30f) / 0.60f))
    val activeWordSheen = if (elapsed < 1.8f) wordSheen1 else wordSheen2

    // Act 2: Year arrives beneath Flixio while brand lockup eases gracefully from center upward
    val yearStageT = easeOutQuint(clamp01((elapsed - 0.80f) / 0.62f))

    // Act 3: Flixio cinema reel vertical slot transition (6 glides up, 7 rises cleanly in)
    val swapStart = 1.46f
    val swapDur = 0.66f
    val swapT = clamp01((elapsed - swapStart) / swapDur)
    val sixOut = easeInCubic(clamp01(swapT / 0.62f))
    val sevenInRaw = clamp01((swapT - 0.18f) / 0.82f)
    val sevenIn = easeOutBack(sevenInRaw)
    val sevenAlpha = easeOutQuint(clamp01(sevenInRaw * 1.4f))

    // Act 4: Subtitle
    val taglineT = easeOutQuint(clamp01((elapsed - 2.18f) / 0.52f))

    // Cinema flare & ring cues
    val introFlareT = clamp01(elapsed / 0.60f)
    val introFlareAlpha = if (elapsed < 0.14f) {
        easeOutQuint(elapsed / 0.14f)
    } else {
        1f - easeInOutCubic(clamp01((elapsed - 0.14f) / 0.48f))
    }
    val ring1T = clamp01(elapsed / 0.72f)
    val swapRingT = clamp01((elapsed - (swapStart + 0.10f)) / 0.78f)
    val swapFlareAlpha = if (swapT in 0.10f..0.95f) {
        sin(clamp01((swapT - 0.10f) / 0.85f) * PI).toFloat() * 0.85f
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = overlayAlpha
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
        // Cinema ambient bloom, subtle aperture rings, anamorphic glint & rising dust
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val minDim = size.minDimension
            val ambientIn = easeOutQuint(clamp01(elapsed / 0.50f))

            // Warm espresso-gold radial backdrop bloom
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        champagne.copy(alpha = 0.17f * ambientIn * overlayAlpha),
                        indigoGlow.copy(alpha = 0.24f * overlayAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = minDim * 0.66f,
                ),
            )

            // Opening thin golden aperture ring behind the F emblem
            if (ring1T in 0.01f..0.99f) {
                val rAlpha = (1f - ring1T) * (1f - ring1T) * 0.62f * overlayAlpha
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            lightGold.copy(alpha = rAlpha),
                            warmGold.copy(alpha = rAlpha * 0.35f),
                            starlight.copy(alpha = rAlpha * 0.9f),
                            champagne.copy(alpha = rAlpha * 0.3f),
                            lightGold.copy(alpha = rAlpha),
                        ),
                        center = Offset(cx, cy),
                    ),
                    radius = 36.dp.toPx() + minDim * 0.30f * easeOutQuint(ring1T),
                    center = Offset(cx, cy),
                    style = Stroke(width = (2.0.dp.toPx() * (1f - ring1T * 0.72f)).coerceAtLeast(0.8f)),
                )
            }

            // Sleek horizontal anamorphic champagne flare on F emblem premiere
            if (introFlareAlpha > 0.01f) {
                val fWidth = size.width * (0.28f + 0.68f * easeOutQuint(introFlareT))
                val fHeight = (2.6f - 1.3f * introFlareT).dp.toPx()
                val left = cx - fWidth * 0.5f
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            warmGold.copy(alpha = 0.35f * introFlareAlpha),
                            lightGold.copy(alpha = 0.85f * introFlareAlpha),
                            Color.White.copy(alpha = 0.95f * introFlareAlpha),
                            lightGold.copy(alpha = 0.85f * introFlareAlpha),
                            warmGold.copy(alpha = 0.35f * introFlareAlpha),
                            Color.Transparent,
                        ),
                        startX = left,
                        endX = left + fWidth,
                    ),
                    topLeft = Offset(left, cy - fHeight * 0.5f),
                    size = Size(fWidth, fHeight),
                    cornerRadius = CornerRadius(fHeight * 0.5f, fHeight * 0.5f),
                )
            }

            // Subtle glint & expanding ring centered around the 2026→2027 reel swap
            val yearY = cy + 29.dp.toPx()
            val slotX = cx + ((w202 + digitGap + w6).toPx() * 0.5f) - (w6.toPx() * 0.48f)

            if (swapRingT in 0.01f..0.99f) {
                val rAlpha = (1f - swapRingT) * (1f - swapRingT) * 0.50f * overlayAlpha
                drawCircle(
                    color = champagne.copy(alpha = rAlpha),
                    radius = 18.dp.toPx() + 86.dp.toPx() * easeOutQuint(swapRingT),
                    center = Offset(slotX, yearY),
                    style = Stroke(width = (1.6.dp.toPx() * (1f - swapRingT * 0.7f)).coerceAtLeast(0.7f)),
                )
            }

            if (swapFlareAlpha > 0.01f) {
                val glintW = 148.dp.toPx()
                val glintH = 2.0.dp.toPx()
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            champagne.copy(alpha = 0.45f * swapFlareAlpha * overlayAlpha),
                            starlight.copy(alpha = 0.95f * swapFlareAlpha * overlayAlpha),
                            champagne.copy(alpha = 0.45f * swapFlareAlpha * overlayAlpha),
                            Color.Transparent,
                        ),
                        startX = slotX - glintW * 0.5f,
                        endX = slotX + glintW * 0.5f,
                    ),
                    topLeft = Offset(slotX - glintW * 0.5f, yearY - glintH * 0.5f),
                    size = Size(glintW, glintH),
                    cornerRadius = CornerRadius(glintH * 0.5f, glintH * 0.5f),
                )
            }

            // Delicate rising champagne cinema dust on the 6 → 7 transition
            if (elapsed > swapStart && elapsed < swapStart + 1.35f) {
                val dt = elapsed - swapStart
                val fade = (1f - clamp01(dt / 1.35f)).let { it * it } * overlayAlpha
                for (g in CinemaGlints) {
                    val px = slotX + g.xOffsetFrac * 96.dp.toPx() + sin(dt * 3f + g.phase) * 6.dp.toPx()
                    val py = yearY + g.yOffsetDp.dp.toPx() - g.driftYDp.dp.toPx() * easeOutQuint(clamp01(dt / 1.35f))
                    val twinkle = 0.55f + 0.45f * sin(dt * 6f + g.phase)
                    drawCircle(
                        color = starlight.copy(alpha = 0.72f * fade * twinkle),
                        radius = g.radiusDp.dp.toPx(),
                        center = Offset(px, py),
                    )
                }
            }
        }

        // Main Hero Composition: Original full-size [F] Flixio lockup + foil 2026→2027 below
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                val exitScale = 1f + 0.045f * dissolveT
                scaleX = exitScale
                scaleY = exitScale
            },
        ) {
            // Original Flixio brand lockup — exact 66.dp emblem & 44.sp ExtraBold Outfit wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .onSizeChanged { size -> if (size.width > 0) lockupWidthPx = size.width.toFloat() }
                    .graphicsLayer {
                        translationY = (1f - yearStageT) * 71.dp.toPx()
                    },
            ) {
                Box(
                    modifier = Modifier
                        .size(emblemSizeDp)
                        .graphicsLayer {
                            alpha = logoEnter
                            scaleX = logoPop
                            scaleY = logoPop
                            translationX = centerShiftPx * (1f - glideT)
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            if (logoSheen in -0.6f..1.6f) {
                                val bandWidth = size.width * 0.58f
                                val startX = logoSheen * (size.width + bandWidth) - bandWidth
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.65f),
                                            starlight.copy(alpha = 0.42f),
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

                // Staggered letter-by-letter "Flixio" reveal matching FlixioClassicStartupAnimation
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            if (activeWordSheen in -0.45f..1.45f) {
                                val band = size.width * 0.36f
                                val sx = activeWordSheen * (size.width + band) - band
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            lightGold.copy(alpha = 0.60f),
                                            Color.White.copy(alpha = 0.50f),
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
                        val charReveal = easeOutQuint(clamp01((elapsed - (0.42f + index * 0.045f)) / 0.34f))
                        Text(
                            text = ch.toString(),
                            style = TextStyle(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 44.sp,
                                letterSpacing = (-1.1).sp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White,
                                        starlight,
                                        champagne,
                                    ),
                                ),
                            ),
                            maxLines = 1,
                            modifier = Modifier.graphicsLayer {
                                alpha = charReveal
                                translationY = (1f - charReveal) * 14f * density.density
                                val s = 0.90f + 0.10f * charReveal
                                scaleX = s
                                scaleY = s
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Real 3D foil balloons: "202" stays rock-solid; slot 4 does a smooth vertical cinema reel swap
            Row(
                modifier = Modifier
                    .height(stageH)
                    .graphicsLayer {
                        alpha = yearStageT
                        translationY = (1f - yearStageT) * 20.dp.toPx() +
                            (sin(elapsed * 2.2f) * 2.6f).dp.toPx() * yearStageT
                        val s = 0.94f + 0.06f * yearStageT
                        scaleX = s
                        scaleY = s
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(digitGap),
            ) {
                Image(
                    painter = painterResource(Res.drawable.ny_202),
                    contentDescription = "202",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(width = w202, height = stageH),
                )

                Box(
                    modifier = Modifier.size(width = w6, height = stageH),
                    contentAlignment = Alignment.Center,
                ) {
                    // Silver "6" glides cleanly up & fades out like a cinema counter reel
                    Image(
                        painter = painterResource(Res.drawable.ny_6),
                        contentDescription = "6",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(width = w6, height = hDigit)
                            .graphicsLayer {
                                alpha = (1f - sixOut).coerceIn(0f, 1f)
                                translationY = (-sixOut * 36f).dp.toPx()
                                val s = 1f - 0.18f * sixOut
                                scaleX = s
                                scaleY = s
                            },
                    )

                    // Gold "7" rises cleanly into the exact same slot
                    Image(
                        painter = painterResource(Res.drawable.ny_7),
                        contentDescription = "7",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(width = w7, height = hDigit)
                            .graphicsLayer {
                                alpha = sevenAlpha
                                translationY = ((1f - sevenIn) * 38f).dp.toPx()
                                val s = 0.84f + 0.16f * sevenIn
                                scaleX = s
                                scaleY = s
                            },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Subtle "— HAPPY NEW YEAR —" caption
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = taglineT
                    translationY = (1f - taglineT) * 8.dp.toPx()
                },
            ) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, champagne.copy(alpha = 0.65f)),
                            ),
                        ),
                )
                Text(
                    text = "HAPPY NEW YEAR",
                    fontFamily = OutfitFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.0.sp,
                    color = starlight.copy(alpha = 0.88f),
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(champagne.copy(alpha = 0.65f), Color.Transparent),
                            ),
                        ),
                )
            }
        }

        // Bottom hint
        Text(
            text = "TAP TO SKIP",
            fontFamily = OutfitFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.6.sp,
            color = Color.White.copy(alpha = 0.34f * easeOutQuint(clamp01((elapsed - 0.35f) / 0.45f))),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 34.dp),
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
