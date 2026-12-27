package com.nuvio.app.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.clash_display_bold
import nuvio.composeapp.generated.resources.clash_display_medium
import nuvio.composeapp.generated.resources.clash_display_regular
import nuvio.composeapp.generated.resources.clash_display_semibold
import nuvio.composeapp.generated.resources.cursive
import nuvio.composeapp.generated.resources.google_sans
import nuvio.composeapp.generated.resources.jetbrains_sans_bold
import nuvio.composeapp.generated.resources.jetbrains_sans_regular
import nuvio.composeapp.generated.resources.jetbrains_sans_semibold
import nuvio.composeapp.generated.resources.manrope
import nuvio.composeapp.generated.resources.netflix_sans
import nuvio.composeapp.generated.resources.outfit_bold
import nuvio.composeapp.generated.resources.outfit_extrabold
import nuvio.composeapp.generated.resources.outfit_medium
import nuvio.composeapp.generated.resources.outfit_regular
import nuvio.composeapp.generated.resources.outfit_semibold
import org.jetbrains.compose.resources.Font

private var cachedOutfitFontFamily: FontFamily? = null

/**
 * Outfit font family - sleek, geometric, cinema-grade primary display & UI font for Flixio.
 * Backed by 5 genuine static TTF weights (Regular 400 -> ExtraBold 800).
 */
val OutfitFontFamily: FontFamily
    @Composable
    get() {
        val cached = cachedOutfitFontFamily
        if (cached != null) return cached
        val created = FontFamily(
            Font(Res.font.outfit_regular, FontWeight.Normal, FontStyle.Normal),
            Font(Res.font.outfit_medium, FontWeight.Medium, FontStyle.Normal),
            Font(Res.font.outfit_semibold, FontWeight.SemiBold, FontStyle.Normal),
            Font(Res.font.outfit_bold, FontWeight.Bold, FontStyle.Normal),
            Font(Res.font.outfit_extrabold, FontWeight.ExtraBold, FontStyle.Normal),
        )
        cachedOutfitFontFamily = created
        return created
    }

/**
 * Genuine bundled subtitle/preview font families (always backed by their real TTF files).
 */
val RealClashDisplayFontFamily: FontFamily
    @Composable
    get() = FontFamily(
        Font(Res.font.clash_display_regular, FontWeight.Normal, FontStyle.Normal),
        Font(Res.font.clash_display_medium, FontWeight.Medium, FontStyle.Normal),
        Font(Res.font.clash_display_semibold, FontWeight.SemiBold, FontStyle.Normal),
        Font(Res.font.clash_display_bold, FontWeight.Bold, FontStyle.Normal),
    )

val RealManropeFontFamily: FontFamily
    @Composable
    get() = FontFamily(
        Font(Res.font.manrope, FontWeight.Normal, FontStyle.Normal),
        Font(Res.font.manrope, FontWeight.Medium, FontStyle.Normal),
        Font(Res.font.manrope, FontWeight.SemiBold, FontStyle.Normal),
        Font(Res.font.manrope, FontWeight.Bold, FontStyle.Normal),
    )

/**
 * Primary display and heading font family.
 */
val HeadingFontFamily: FontFamily
    @Composable
    get() = OutfitFontFamily

/**
 * Backward compatibility alias for [HeadingFontFamily].
 */
val ClashDisplayFontFamily: FontFamily
    @Composable
    get() = HeadingFontFamily

/**
 * Backward compatibility alias for body typography family.
 */
val ManropeFontFamily: FontFamily
    @Composable
    get() = OutfitFontFamily

val GoogleSansFontFamily: FontFamily
    @Composable
    get() = FontFamily(Font(Res.font.google_sans, FontWeight.Normal, FontStyle.Normal))

val NetflixSansFontFamily: FontFamily
    @Composable
    get() = FontFamily(Font(Res.font.netflix_sans, FontWeight.Normal, FontStyle.Normal))

val CursiveFontFamily: FontFamily
    @Composable
    get() = FontFamily(Font(Res.font.cursive, FontWeight.Normal, FontStyle.Normal))

val JetBrainsMonoFontFamily: FontFamily
    @Composable
    get() = FontFamily(
        Font(Res.font.jetbrains_sans_regular, FontWeight.Normal, FontStyle.Normal),
        Font(Res.font.jetbrains_sans_semibold, FontWeight.SemiBold, FontStyle.Normal),
        Font(Res.font.jetbrains_sans_bold, FontWeight.Bold, FontStyle.Normal),
    )


/**
 * Highly readable body font family for paragraphs, lists, and small metadata.
 */
val BodyFontFamily: FontFamily
    @Composable
    get() = OutfitFontFamily

/**
 * Single source of truth for the application's primary brand font family.
 */
val AppFontFamily: FontFamily
    @Composable
    get() = OutfitFontFamily

/**
 * Centralized Flixio Material 3 Typography scale powered by Outfit.
 */
val FlixioTypography: Typography
    @Composable
    get() = Typography(
        displayLarge = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.pageDisplay,
            lineHeight = NuvioTokens.LineHeight.pageDisplay,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1.0).sp,
        ),
        displayMedium = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.displayMd,
            lineHeight = NuvioTokens.LineHeight.displayMd,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.2).sp,
        ),
        displaySmall = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.displaySm,
            lineHeight = NuvioTokens.LineHeight.displaySm,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.headline,
            lineHeight = NuvioTokens.LineHeight.headline,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.6).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.4).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.25).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.titleSm,
            lineHeight = NuvioTokens.LineHeight.materialTitleLarge,
            fontWeight = FontWeight.SemiBold,
        ),
        titleMedium = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.bodyLg,
            lineHeight = NuvioTokens.LineHeight.bodyMd,
            fontWeight = FontWeight.SemiBold,
        ),
        bodyLarge = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.bodyApp,
            lineHeight = NuvioTokens.LineHeight.bodyApp,
            fontWeight = FontWeight.Normal,
        ),
        bodyMedium = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.bodyMd,
            lineHeight = NuvioTokens.LineHeight.bodyMd,
            fontWeight = FontWeight.Normal,
        ),
        labelLarge = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.bodyMd,
            lineHeight = NuvioTokens.LineHeight.bodySm,
            fontWeight = FontWeight.SemiBold,
        ),
        labelMedium = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.labelSm,
            lineHeight = NuvioTokens.LineHeight.labelXs,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.6.sp,
        ),
    )

/**
 * Backward compatibility alias for [FlixioTypography].
 */
val NuvioTypography: Typography
    @Composable
    get() = FlixioTypography

/**
 * Centralized Flixio custom type scale tokens powered by Outfit.
 */
val FlixioTypeTokens: NuvioTypeScale
    @Composable
    get() = NuvioTypeScale(
        labelXs = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.labelXs,
            lineHeight = NuvioTokens.LineHeight.labelXs,
            fontWeight = FontWeight.Medium,
        ),
        labelSm = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.labelSm,
            lineHeight = NuvioTokens.LineHeight.labelSm,
            fontWeight = FontWeight.Medium,
        ),
        bodySm = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.bodySm,
            lineHeight = NuvioTokens.LineHeight.bodySm,
            fontWeight = FontWeight.Normal,
        ),
        bodyMd = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.bodyMd,
            lineHeight = NuvioTokens.LineHeight.bodyMd,
            fontWeight = FontWeight.Normal,
        ),
        bodyLg = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.bodyLg,
            lineHeight = NuvioTokens.LineHeight.bodyLg,
            fontWeight = FontWeight.Normal,
        ),
        titleSm = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.titleSm,
            lineHeight = NuvioTokens.LineHeight.titleSm,
            fontWeight = FontWeight.SemiBold,
        ),
        titleMd = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.titleMd,
            lineHeight = NuvioTokens.LineHeight.titleMd,
            fontWeight = FontWeight.SemiBold,
        ),
        titleLg = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.titleLg,
            lineHeight = NuvioTokens.LineHeight.titleLg,
            fontWeight = FontWeight.SemiBold,
        ),
        displaySm = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.displaySm,
            lineHeight = NuvioTokens.LineHeight.displaySm,
            fontWeight = FontWeight.Bold,
        ),
        displayMd = TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = NuvioTokens.Type.displayMd,
            lineHeight = NuvioTokens.LineHeight.displayMd,
            fontWeight = FontWeight.ExtraBold,
        ),
    )

/**
 * Backward compatibility alias for [FlixioTypeTokens].
 */
val NuvioTypeTokens: NuvioTypeScale
    @Composable
    get() = FlixioTypeTokens

val MaterialTheme.flixioTypeScale: NuvioTypeScale
    @Composable
    get() = LocalNuvioTypeScale.current
