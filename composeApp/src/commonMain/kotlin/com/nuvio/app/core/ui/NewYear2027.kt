package com.nuvio.app.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.ny2027_foil
import org.jetbrains.compose.resources.painterResource
import kotlin.math.sin

/**
 * Shared Espresso-Obsidian & Champagne-Gold tokens matching
 * Tuneify APK & Tuneify Desktop v1.3.1 "New Year 2027".
 */
object NewYear2027Palette {
    val ObsidianBg = Color(0xFF090806)
    val WarmSurface = Color(0xFF100D09)
    val WarmCard = Color(0xFF15120C)
    val WarmCardHigh = Color(0xFF1E1A11)
    val WarmCardHighest = Color(0xFF272116)
    val WarmGlass = Color(0xFF14110B)
    val DarkIndigoGlow = Color(0xFF261D0D)

    val GoldLightest = Color(0xFFFFF3C8) // Starlight
    val GoldBright = Color(0xFFFFE687)   // LightGold
    val GoldPrimary = Color(0xFFF5C542)  // Champagne
    val GoldRich = Color(0xFFE3A62B)     // WarmGold
    val GoldDeep = Color(0xFF2A2210)     // DarkPrimaryContainer
    val SecondaryGold = Color(0xFFC9A86A)
    val OnGold = Color(0xFF1A1204)

    val ChampagneText = Color(0xFFFAF6EE) // Ivory
    val WarmMutedText = Color(0xFFA39988) // SandGrey
    val BorderGold = Color(0x4DF5C542)    // Champagne @ 30%
    val BorderGoldStrong = Color(0x57F5C542) // Champagne @ 34%
    val GoldCtaBorder = Color(0x73FFF8DC) // #FFF8DC @ 45%

    // 135deg linear gradient #FFE687 → #F5C542 → #E3A62B
    val GoldCtaBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(GoldBright, GoldPrimary, GoldRich),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )

    val ThemePalette = ThemeColorPalette(
        secondary = GoldPrimary,
        secondaryVariant = GoldRich,
        accentGradient = listOf(
            GoldBright,
            GoldPrimary,
            GoldRich,
        ),
        nativeAccentHex = "#F5C542",
        onSecondary = OnGold,
        onSecondaryVariant = Color(0xFFFFF3C8),
        focusRing = GoldPrimary,
        focusBackground = GoldDeep,
        background = ObsidianBg,
        backgroundElevated = WarmSurface,
        backgroundCard = WarmCard,
    )
}

private data class StarlightDustSpec(
    val x: Float,
    val y: Float,
    val speed: Float,
    val radiusDp: Float,
    val phase: Float,
)

private val StarlightDustParticles = listOf(
    StarlightDustSpec(0.06f, 0.12f, 0.016f, 1.5f, 0.2f),
    StarlightDustSpec(0.15f, 0.48f, 0.012f, 1.2f, 1.3f),
    StarlightDustSpec(0.24f, 0.80f, 0.019f, 1.7f, 2.1f),
    StarlightDustSpec(0.34f, 0.26f, 0.014f, 1.2f, 3.0f),
    StarlightDustSpec(0.44f, 0.64f, 0.017f, 1.4f, 4.2f),
    StarlightDustSpec(0.55f, 0.16f, 0.011f, 1.1f, 0.8f),
    StarlightDustSpec(0.64f, 0.72f, 0.020f, 1.6f, 2.7f),
    StarlightDustSpec(0.73f, 0.34f, 0.015f, 1.3f, 3.6f),
    StarlightDustSpec(0.82f, 0.88f, 0.013f, 1.4f, 1.7f),
    StarlightDustSpec(0.91f, 0.22f, 0.018f, 1.6f, 4.9f),
)

/**
 * Sparse gentle drifting champagne-gold starlight specks matching Tuneify's
 * StarlightDustLayer. Intentionally minimal and unobtrusive.
 */
@Composable
fun NewYearAmbientParticles(
    amoled: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var timeNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                timeNanos = now - startNanos
            }
        }
    }

    val alphaScale = if (amoled) 0.55f else 1.0f

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = timeNanos / 1_000_000_000.0
        for (pt in StarlightDustParticles) {
            val yNorm = (((pt.y + t * pt.speed) % 1.08) - 0.04).toFloat()
            val xDrift = (sin(t * 0.55 + pt.phase) * 0.012).toFloat()
            val cx = (pt.x + xDrift) * size.width
            val cy = yNorm * size.height
            val twinkle = (0.38 + 0.62 * sin(t * 1.5 + pt.phase)).toFloat()
            drawCircle(
                color = NewYear2027Palette.GoldLightest.copy(alpha = 0.24f * twinkle * alphaScale),
                radius = pt.radiusDp.dp.toPx(),
                center = Offset(cx, cy),
            )
        }
    }
}

/** Centered transparent PNG 3D champagne-gold foil "2027" balloons. */
@Composable
fun NewYear2027FoilBadge(
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val width = height * 2.30f
    Image(
        painter = painterResource(Res.drawable.ny2027_foil),
        contentDescription = "2027",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(width = width, height = height),
    )
}

/** Signature champagne-gold gradient CTA pill button matching Tuneify APK & Desktop. */
@Composable
fun NewYear2027GoldCtaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    fullWidth: Boolean = false,
    horizontalPadding: Dp = 18.dp,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "goldCtaScale",
    )
    val shape = CircleShape

    Box(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = NewYear2027Palette.GoldPrimary.copy(alpha = 0.28f),
                spotColor = NewYear2027Palette.GoldPrimary.copy(alpha = 0.30f),
            )
            .clip(shape)
            .background(brush = NewYear2027Palette.GoldCtaBrush, shape = shape)
            .border(width = 1.dp, color = NewYear2027Palette.GoldCtaBorder, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                leadingIcon()
            }
            Text(
                text = text,
                fontFamily = HeadingFontFamily,
                color = NewYear2027Palette.OnGold,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Sleek compact "★ 2027" gold pill button matching Tuneify's top bar pill. */
@Composable
fun NewYear2027TopPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "nyTopPillScale",
    )

    Box(
        modifier = modifier
            .height(32.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(NewYear2027Palette.GoldPrimary.copy(alpha = 0.14f), CircleShape)
            .border(1.dp, NewYear2027Palette.GoldPrimary.copy(alpha = 0.38f), CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "Open New Year 2027 greeting",
                tint = NewYear2027Palette.GoldPrimary,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = "2027",
                fontFamily = ManropeFontFamily,
                color = NewYear2027Palette.GoldLightest,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
            )
        }
    }
}

/**
 * Floating espresso-gold New Year 2027 wish modal matching Tuneify APK & Desktop:
 * real 3D champagne-gold foil "2027" balloons, crisp pill badge, warm copy,
 * 135° gold CTA button, and smooth spring scale/rise entrance.
 */
@Composable
fun NewYear2027WelcomeModal(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enter = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            enter.snapTo(0f)
            enter.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.68f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(180)),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF060504).copy(alpha = 0.72f * enter.value.coerceIn(0f, 1f)))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            val cardShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val e = enter.value
                        alpha = e.coerceIn(0f, 1f)
                        val s = 0.90f + 0.10f * e
                        scaleX = s
                        scaleY = s
                        translationY = (1f - e.coerceIn(0f, 1f)) * 18.dp.toPx()
                    }
                    .shadow(
                        elevation = 28.dp,
                        shape = cardShape,
                        clip = false,
                        ambientColor = Color.Black,
                        spotColor = Color.Black,
                    )
                    .clip(cardShape)
                    .background(NewYear2027Palette.WarmGlass, cardShape)
                    .drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    NewYear2027Palette.GoldPrimary.copy(alpha = 0.18f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.16f),
                                radius = size.width * 0.62f,
                            ),
                        )
                    }
                    .border(1.dp, NewYear2027Palette.BorderGoldStrong, cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 24.dp)),
            ) {
                // Close X button
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0x14FFFFFF))
                        .border(1.dp, Color(0x24FFFFFF), CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close wish popup",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NewYear2027FoilBadge(height = 84.dp)

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NewYear2027Palette.GoldPrimary.copy(alpha = 0.14f))
                            .border(1.dp, NewYear2027Palette.GoldPrimary.copy(alpha = 0.38f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "WISHING YOU JOY",
                            fontFamily = ManropeFontFamily,
                            color = NewYear2027Palette.GoldPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Happy New Year,",
                            fontFamily = HeadingFontFamily,
                            color = Color.White,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp,
                        )
                        Text(
                            text = "2027!",
                            fontFamily = HeadingFontFamily,
                            color = NewYear2027Palette.GoldPrimary,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp,
                        )
                    }

                    Text(
                        text = "May this new year be very happy for you — filled with laughter, good health, unforgettable movies, and brighter moments every single day.",
                        fontFamily = ManropeFontFamily,
                        color = NewYear2027Palette.ChampagneText.copy(alpha = 0.78f),
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )

                    Spacer(Modifier.height(6.dp))

                    NewYear2027GoldCtaButton(
                        text = "Cheers to 2027 · Start Watching",
                        onClick = onDismiss,
                        height = 46.dp,
                        fullWidth = true,
                    )
                }
            }
        }
    }
}

/**
 * Minimal bottom-of-home footer badge aligned to the Espresso-Obsidian & Champagne-Gold theme.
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
                            NewYear2027Palette.GoldPrimary.copy(alpha = 0.30f),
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
                .background(NewYear2027Palette.WarmGlass.copy(alpha = 0.90f))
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
                tint = NewYear2027Palette.GoldPrimary,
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
                color = NewYear2027Palette.GoldPrimary,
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
