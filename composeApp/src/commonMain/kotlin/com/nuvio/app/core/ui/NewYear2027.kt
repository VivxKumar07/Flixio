package com.nuvio.app.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Palette inspired by Flixora's New Year 2027 edition:
 * warm obsidian canvas, rich champagne gold, gleaming antique bronze,
 * and brushed silver accents for the retiring "6" digit.
 */
object NewYear2027Palette {
    val ObsidianBg = Color(0xFF090806)
    val WarmSurface = Color(0xFF14110B)
    val WarmCard = Color(0xFF1D1810)
    val WarmGlass = Color(0xEB15110A)

    val GoldLightest = Color(0xFFFFF6CC)
    val GoldBright = Color(0xFFFFDF7A)
    val GoldPrimary = Color(0xFFF5C451)
    val GoldRich = Color(0xFFD89B1E)
    val GoldDeep = Color(0xFF8A5A0A)
    val GoldExtrude = Color(0xFF5C3A04)

    val SilverLightest = Color(0xFFFFFFFF)
    val SilverBright = Color(0xFFE2E8F0)
    val SilverMid = Color(0xFF94A3B8)
    val SilverDark = Color(0xFF475569)

    val ChampagneText = Color(0xFFF8EED5)
    val WarmMutedText = Color(0xFFB8AB90)
    val CoralOrnament = Color(0xFFE88C72)
    val PearlOrnament = Color(0xFFF6E7C8)
    val BorderGold = Color(0x47F5C451)
    val BorderGoldStrong = Color(0x88FFD970)

    val GoldNumeralBrush: Brush
        get() = Brush.verticalGradient(
            colors = listOf(
                GoldLightest,
                GoldBright,
                GoldPrimary,
                GoldRich,
                GoldDeep,
            ),
        )

    val SilverNumeralBrush: Brush
        get() = Brush.verticalGradient(
            colors = listOf(
                SilverLightest,
                SilverBright,
                SilverMid,
                SilverDark,
            ),
        )

    val ThemePalette = ThemeColorPalette(
        secondary = GoldPrimary,
        secondaryVariant = GoldRich,
        accentGradient = listOf(
            GoldDeep,
            GoldRich,
            GoldLightest,
            GoldBright,
            GoldRich,
        ),
        nativeAccentHex = "#F5C451",
        onSecondary = Color(0xFF161004),
        onSecondaryVariant = Color(0xFFFFF9EB),
        focusRing = GoldBright,
        focusBackground = Color(0xFF33260F),
        background = ObsidianBg,
        backgroundElevated = WarmSurface,
        backgroundCard = WarmCard,
    )
}

/**
 * Glossy 3D metallic balloon-style digit used in both the 2026→2027 opening reveal
 * and the festive New Year welcome modal / badges.
 */
@Composable
fun NewYearMetallicDigit(
    digit: String,
    fontSize: TextUnit,
    isSilver: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val fillBrush = remember(isSilver) {
        if (isSilver) NewYear2027Palette.SilverNumeralBrush else NewYear2027Palette.GoldNumeralBrush
    }
    val extrudeColor = if (isSilver) Color(0xFF334155) else NewYear2027Palette.GoldExtrude
    val highlightColor = if (isSilver) Color.White.copy(alpha = 0.72f) else NewYear2027Palette.GoldLightest.copy(alpha = 0.85f)
    val glowColor = if (isSilver) Color(0xFFE2E8F0) else NewYear2027Palette.GoldPrimary

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.drawBehind {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.24f),
                        Color.Transparent,
                    ),
                    radius = size.maxDimension * 0.75f,
                ),
                radius = size.maxDimension * 0.75f,
            )
        },
    ) {
        // Extruded 3D depth layer
        Text(
            text = digit,
            style = TextStyle(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = fontSize,
                letterSpacing = (-2).sp,
                color = extrudeColor,
            ),
            maxLines = 1,
            modifier = Modifier.graphicsLayer {
                translationY = (fontSize.value * 0.055f).dp.toPx()
                translationX = (fontSize.value * 0.015f).dp.toPx()
            },
        )
        // Glossy metallic body
        Text(
            text = digit,
            style = TextStyle(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = fontSize,
                letterSpacing = (-2).sp,
                brush = fillBrush,
            ),
            maxLines = 1,
        )
        // Thin specular rim highlight for balloon-like sheen
        Text(
            text = digit,
            style = TextStyle(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = fontSize,
                letterSpacing = (-2).sp,
                color = highlightColor,
                drawStyle = Stroke(width = 1.6f, cap = StrokeCap.Round),
            ),
            maxLines = 1,
            modifier = Modifier.graphicsLayer {
                alpha = 0.34f
                translationY = (-0.8f).dp.toPx()
            },
        )
    }
}

private data class AmbientGoldParticle(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val driftAmp: Float,
    val phase: Float,
    val alpha: Float,
    val isStar: Boolean,
    val color: Color,
)

/**
 * Lightweight, non-interactive floating golden stardust & subtle bokeh particles
 * evoking Flixora's warm New Year night-sky ambiance across the whole app.
 */
@Composable
fun NewYearAmbientParticles(
    amoled: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val particles = remember {
        val colors = listOf(
            NewYear2027Palette.GoldLightest,
            NewYear2027Palette.GoldBright,
            NewYear2027Palette.GoldPrimary,
            NewYear2027Palette.PearlOrnament,
        )
        List(34) { idx ->
            val seed = (idx * 73 + 19) % 97
            val seed2 = (idx * 41 + 11) % 89
            AmbientGoldParticle(
                xFrac = ((idx * 29 + 7) % 100) / 100f,
                yOffset = (seed / 97f),
                speed = if (idx % 3 == 0) 1f else if (idx % 3 == 1) 2f else 1f,
                radiusDp = 1.1f + (seed2 % 18) * 0.14f,
                driftAmp = 0.012f + (seed % 14) * 0.0018f,
                phase = (idx * 1.13f),
                alpha = 0.18f + (seed % 45) * 0.010f,
                isStar = idx % 7 == 0,
                color = colors[idx % colors.size],
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "newYearAmbient")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "newYearAmbientProgress",
    )

    val masterAlpha = if (amoled) 0.55f else 0.85f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val twoPi = (PI * 2.0).toFloat()

        particles.forEach { p ->
            // Smooth continuous upward champagne-bubble drift
            val rawY = (p.yOffset - progress * p.speed) % 1f
            val yFrac = if (rawY < 0f) rawY + 1f else rawY
            val twinkle = 0.55f + 0.45f * sin(progress * twoPi * 4f + p.phase)
            val edgeFade = when {
                yFrac < 0.08f -> yFrac / 0.08f
                yFrac > 0.92f -> (1f - yFrac) / 0.08f
                else -> 1f
            }
            val a = (p.alpha * twinkle * edgeFade * masterAlpha).coerceIn(0f, 0.72f)
            if (a < 0.01f) return@forEach

            val cx = w * (p.xFrac + sin(progress * twoPi * 2f + p.phase) * p.driftAmp)
            val cy = h * yFrac
            val r = p.radiusDp.dp.toPx()

            if (p.isStar) {
                val arm = r * 2.4f
                drawLine(
                    color = p.color.copy(alpha = a * 0.9f),
                    start = Offset(cx - arm, cy),
                    end = Offset(cx + arm, cy),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = p.color.copy(alpha = a * 0.9f),
                    start = Offset(cx, cy - arm),
                    end = Offset(cx, cy + arm),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = Color.White.copy(alpha = a),
                    radius = r * 0.65f,
                    center = Offset(cx, cy),
                )
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            p.color.copy(alpha = a),
                            p.color.copy(alpha = a * 0.25f),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = r * 2.2f,
                    ),
                    radius = r * 2.2f,
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

/**
 * Festive hanging baubles, twinkling fairy-light garlands, and centered glossy 2027 crest
 * inspired directly by Flixora's top header decoration.
 */
@Composable
fun NewYear2027GarlandHeader(
    modifier: Modifier = Modifier,
    onBadgeClick: (() -> Unit)? = null,
) {
    val transition = rememberInfiniteTransition(label = "newYearGarland")
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "garlandTwinkle",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .drawBehind {
                val w = size.width
                val h = size.height

                // Left & right drooping golden garland wires
                val leftPath = Path().apply {
                    moveTo(0f, 4.dp.toPx())
                    quadraticTo(w * 0.19f, 26.dp.toPx(), w * 0.36f, 6.dp.toPx())
                }
                val rightPath = Path().apply {
                    moveTo(w * 0.64f, 6.dp.toPx())
                    quadraticTo(w * 0.81f, 26.dp.toPx(), w, 4.dp.toPx())
                }
                val wireColor = NewYear2027Palette.GoldPrimary.copy(alpha = 0.42f)
                drawPath(leftPath, color = wireColor, style = Stroke(width = 1.1.dp.toPx()))
                drawPath(rightPath, color = wireColor, style = Stroke(width = 1.1.dp.toPx()))

                // Hanging baubles on left & right wings
                val ornaments = listOf(
                    Triple(0.06f, 34f, NewYear2027Palette.GoldBright),
                    Triple(0.13f, 26f, NewYear2027Palette.CoralOrnament),
                    Triple(0.21f, 38f, NewYear2027Palette.PearlOrnament),
                    Triple(0.29f, 24f, NewYear2027Palette.GoldPrimary),
                    Triple(0.71f, 24f, NewYear2027Palette.GoldPrimary),
                    Triple(0.79f, 38f, NewYear2027Palette.PearlOrnament),
                    Triple(0.87f, 26f, NewYear2027Palette.CoralOrnament),
                    Triple(0.94f, 34f, NewYear2027Palette.GoldBright),
                )
                ornaments.forEachIndexed { idx, (xFrac, dropDp, color) ->
                    val sway = sin(shimmer + idx * 0.9f) * 1.4.dp.toPx()
                    val bx = w * xFrac + sway
                    val by = dropDp.dp.toPx()
                    val br = if (idx % 2 == 0) 4.4.dp.toPx() else 3.4.dp.toPx()
                    val twinkle = 0.68f + 0.32f * sin(shimmer * 1.5f + idx * 1.4f)

                    drawLine(
                        color = NewYear2027Palette.GoldPrimary.copy(alpha = 0.38f),
                        start = Offset(w * xFrac, 6.dp.toPx()),
                        end = Offset(bx, by - br),
                        strokeWidth = 0.9.dp.toPx(),
                    )
                    // Soft glow halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                color.copy(alpha = 0.34f * twinkle),
                                Color.Transparent,
                            ),
                            center = Offset(bx, by),
                            radius = br * 2.8f,
                        ),
                        radius = br * 2.8f,
                        center = Offset(bx, by),
                    )
                    // Glossy bauble body
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.92f),
                                color,
                                color.copy(alpha = 0.55f),
                            ),
                            center = Offset(bx - br * 0.3f, by - br * 0.3f),
                            radius = br * 1.25f,
                        ),
                        radius = br,
                        center = Offset(bx, by),
                    )
                }

                // Subtle fairy light dots along garlands
                val lights = listOf(0.095f, 0.17f, 0.25f, 0.33f, 0.67f, 0.75f, 0.83f, 0.905f)
                lights.forEachIndexed { idx, xFrac ->
                    val ly = (11f + sin(idx * 1.7f) * 6f).dp.toPx()
                    val lx = w * xFrac
                    val glow = 0.45f + 0.55f * ((sin(shimmer * 2f + idx * 1.2f) + 1f) * 0.5f)
                    drawCircle(
                        color = NewYear2027Palette.GoldLightest.copy(alpha = glow * 0.9f),
                        radius = 1.9.dp.toPx(),
                        center = Offset(lx, ly),
                    )
                    drawCircle(
                        color = NewYear2027Palette.GoldBright.copy(alpha = glow * 0.32f),
                        radius = 5.5.dp.toPx(),
                        center = Offset(lx, ly),
                    )
                }

                // Ambient center spotlight behind 2027 emblem
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NewYear2027Palette.GoldPrimary.copy(alpha = 0.18f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.5f, h * 0.48f),
                        radius = 78.dp.toPx(),
                    ),
                    radius = 78.dp.toPx(),
                    center = Offset(w * 0.5f, h * 0.48f),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val clickableMod = if (onBadgeClick != null) {
            Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onBadgeClick,
            )
        } else {
            Modifier
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = clickableMod.padding(horizontal = 12.dp, vertical = 2.dp),
        ) {
            listOf("2", "0", "2", "7").forEach { d ->
                NewYearMetallicDigit(
                    digit = d,
                    fontSize = 27.sp,
                    isSilver = false,
                )
            }
        }
    }
}

/**
 * Glassmorphic New Year 2027 greeting modal inspired directly by Flixora's opening wishes card:
 * golden 2027 crest, "WISHING YOU JOY" pill, warm message, glowing golden CTA pill,
 * and animated firework sparkles radiating behind the card.
 */
@Composable
fun NewYear2027WelcomeModal(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1_400, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)),
            )
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(340)),
        exit = fadeOut(tween(260)),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB8090704))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Golden radial celebration burst behind the modal
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = burstProgress.value
                if (p in 0.01f..0.99f) {
                    val alpha = (1f - p) * (1f - p)
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.45f
                    val maxR = size.minDimension * 0.62f

                    for (i in 0 until 24) {
                        val angle = (i * (360f / 24f)) * (PI / 180.0)
                        val speedMult = 0.72f + (i % 4) * 0.14f
                        val dist = maxR * p * speedMult
                        val px = cx + cos(angle).toFloat() * dist
                        val py = cy + sin(angle).toFloat() * dist
                        val dotColor = if (i % 3 == 0) NewYear2027Palette.GoldLightest
                        else if (i % 3 == 1) NewYear2027Palette.GoldPrimary
                        else NewYear2027Palette.CoralOrnament
                        drawCircle(
                            color = dotColor.copy(alpha = alpha * 0.85f),
                            radius = (2.2f + (i % 3) * 0.9f).dp.toPx() * (1f - p * 0.5f),
                            center = Offset(px, py),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.86f,
                    animationSpec = tween(380, easing = CubicBezierEasing(0.22f, 1.15f, 0.36f, 1f)),
                ) + fadeIn(tween(260)),
                exit = scaleOut(targetScale = 0.92f, animationSpec = tween(220)) + fadeOut(tween(200)),
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = NewYear2027Palette.WarmGlass,
                    border = BorderStroke(1.2.dp, NewYear2027Palette.BorderGoldStrong),
                    shadowElevation = 24.dp,
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 390.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}, // Consume taps inside card
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                // Subtle golden aura inside top of card
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            NewYear2027Palette.GoldPrimary.copy(alpha = 0.16f),
                                            Color.Transparent,
                                        ),
                                        center = Offset(size.width * 0.5f, 0f),
                                        radius = size.width * 0.65f,
                                    ),
                                    center = Offset(size.width * 0.5f, 0f),
                                    radius = size.width * 0.65f,
                                )
                            }
                            .padding(horizontal = 24.dp, vertical = 26.dp),
                    ) {
                        // Top-right close icon
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                .clickable(onClick = onDismiss),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = NewYear2027Palette.ChampagneText.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Spacer(modifier = Modifier.height(6.dp))

                            // Glossy 2027 metallic headline
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                listOf("2", "0", "2", "7").forEach { digit ->
                                    NewYearMetallicDigit(
                                        digit = digit,
                                        fontSize = 46.sp,
                                        isSilver = false,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Pill badge: WISHING YOU JOY
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(NewYear2027Palette.GoldPrimary.copy(alpha = 0.14f))
                                    .border(
                                        1.dp,
                                        NewYear2027Palette.GoldPrimary.copy(alpha = 0.36f),
                                        RoundedCornerShape(999.dp),
                                    )
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = NewYear2027Palette.GoldBright,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "WISHING YOU JOY",
                                    fontFamily = ManropeFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.4.sp,
                                    color = NewYear2027Palette.GoldBright,
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Happy New Year, 2027!",
                                fontFamily = HeadingFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp,
                                lineHeight = 29.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                letterSpacing = (-0.5).sp,
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "May this new year be very happy for you — filled with laughter, good health, unforgettable movies, and brighter moments every single day.",
                                fontFamily = ManropeFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = NewYear2027Palette.ChampagneText.copy(alpha = 0.80f),
                                textAlign = TextAlign.Center,
                            )

                            Spacer(modifier = Modifier.height(22.dp))

                            // Glowing golden CTA pill button
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .shadow(
                                        elevation = 14.dp,
                                        shape = RoundedCornerShape(999.dp),
                                        ambientColor = NewYear2027Palette.GoldPrimary,
                                        spotColor = NewYear2027Palette.GoldPrimary,
                                    )
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                NewYear2027Palette.GoldRich,
                                                NewYear2027Palette.GoldBright,
                                                NewYear2027Palette.GoldPrimary,
                                            ),
                                        ),
                                    )
                                    .clickable(onClick = onDismiss),
                            ) {
                                Text(
                                    text = "Cheers to 2027 · Start Watching",
                                    fontFamily = HeadingFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = Color(0xFF1A1202),
                                    letterSpacing = 0.1.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Sleek bottom-of-home festive footer badge matching Flixora's "2027 EDITION" footer.
 */
@Composable
fun NewYear2027FooterBadge(
    modifier: Modifier = Modifier,
    onBadgeClick: (() -> Unit)? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 22.dp, horizontal = 20.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            NewYear2027Palette.GoldPrimary.copy(alpha = 0.35f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(NewYear2027Palette.WarmCard.copy(alpha = 0.85f))
                .border(1.dp, NewYear2027Palette.BorderGold, RoundedCornerShape(999.dp))
                .let { mod ->
                    if (onBadgeClick != null) mod.clickable(onClick = onBadgeClick) else mod
                }
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = "MADE WITH",
                fontFamily = ManropeFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp,
                letterSpacing = 1.1.sp,
                color = NewYear2027Palette.WarmMutedText,
            )
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = NewYear2027Palette.GoldBright,
                modifier = Modifier.size(12.dp),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(12.dp)
                    .background(NewYear2027Palette.BorderGold),
            )
            Text(
                text = "2027 EDITION",
                fontFamily = ManropeFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                letterSpacing = 1.1.sp,
                color = NewYear2027Palette.GoldBright,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "HAPPY NEW YEAR 2027  ·  FLIXIO CINEMA",
            fontFamily = ManropeFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
            color = NewYear2027Palette.WarmMutedText.copy(alpha = 0.65f),
            textAlign = TextAlign.Center,
        )
    }
}
