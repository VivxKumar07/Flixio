package com.nuvio.app.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.shadow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.features.settings.ThemeSettingsRepository
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.flixio_background
import org.jetbrains.compose.resources.painterResource



/**
 * Flixio ambient wallpaper: uses the Flixio background image with a theme-coloured
 * tint overlay so the wallpaper adapts to the selected accent colour in settings.
 * The background image provides the flowing abstract waves while the tint ensures
 * visual coherence with the active theme.
 */
@Composable
fun FlixioAmbientWallpaper(
    modifier: Modifier = Modifier,
    accent: Color,
) {
    val flixioSettings by com.nuvio.app.features.settings.FlixioSpecialsSettingsRepository.settings.collectAsStateWithLifecycle()
    val enabled by ThemeSettingsRepository.ambientWallpaperEnabled.collectAsStateWithLifecycle()
    val customBackgroundUri by ThemeSettingsRepository.customBackgroundUri.collectAsStateWithLifecycle()
    if (!customBackgroundUri.isNullOrBlank()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF020404)),
        ) {
            coil3.compose.AsyncImage(
                model = customBackgroundUri,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
            )
        }
        return
    }
    if (!enabled || flixioSettings.disableWallpaper) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090A0D))
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to accent.copy(alpha = 0.055f),
                        0.38f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.32f),
                    ),
                )
            },
    )
}

/**
 * Depth shadow for content placed "on top of" the ambient wallpaper.
 */
fun Modifier.flixioDepthShadow(
    elevation: Dp = 10.dp,
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
): Modifier = this
    .shadow(elevation = elevation, shape = shape, ambientColor = Color.Black, spotColor = Color.Black)

/**
 * Text depth shadow used for subtitles floating over the wallpaper.
 */
fun subtitleDepthShadow(blurRadius: Float = 10f): Shadow =
    Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(0f, 2f), blurRadius = blurRadius)
