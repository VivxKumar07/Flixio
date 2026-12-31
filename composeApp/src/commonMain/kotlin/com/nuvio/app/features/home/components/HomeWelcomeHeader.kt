package com.nuvio.app.features.home.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.HeadingFontFamily
import com.nuvio.app.core.ui.ManropeFontFamily
import com.nuvio.app.core.ui.NewYear2027Palette
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.settings.FlixioSpecialsSettingsRepository
import com.nuvio.app.features.watchprogress.CurrentDateProvider
import kotlinx.coroutines.delay
import kotlin.random.Random

private val MORNING_QUOTES = listOf(
    "Start the day with something light.",
    "Coffee and a great story sound right.",
    "Easy morning — try a sharp comedy.",
    "Fresh day, fresh watchlist.",
)

private val AFTERNOON_QUOTES = listOf(
    "A mid-day escape into sci-fi?",
    "Perfect hour for a quick thriller.",
    "Beat the slump with a feel-good classic.",
    "Queue up something fast-paced.",
)

private val EVENING_QUOTES = listOf(
    "Watch something horror this evening.",
    "Lights low. Dive into a mystery tonight.",
    "How about a gripping thriller?",
    "Tonight calls for a slow-burn drama.",
    "Popcorn ready? Try an action flick.",
    "Unwind with a sci-fi epic.",
)

private val NIGHT_QUOTES = listOf(
    "Late-night horror? Press play if you dare.",
    "Midnight vibes — neo-noir or sci-fi.",
    "One last episode won't hurt.",
    "Quiet hours call for a mind-bender.",
)

private val NEW_YEAR_2027_QUOTES = listOf(
    "Cheers to 2027 — start the year with cinema magic.",
    "Happy New Year! New year, fresh watchlist.",
    "Ring in 2027 with something unforgettable.",
    "Brighter stories & bigger screens await in 2027.",
    "First pick of 2027? Make it a classic.",
)

private fun greetingAndQuotes(hour: Int): Pair<String, List<String>> = when (hour) {
    in 5..11 -> "Good morning" to MORNING_QUOTES
    in 12..16 -> "Good afternoon" to AFTERNOON_QUOTES
    in 17..20 -> "Good evening" to EVENING_QUOTES
    else -> "Good night" to NIGHT_QUOTES
}

@Composable
fun HomeWelcomeHeader(
    profileName: String?,
    modifier: Modifier = Modifier,
    onNewYearBadgeClick: (() -> Unit)? = null,
) {
    val tokens = MaterialTheme.nuvio
    val flixioSettings by remember {
        FlixioSpecialsSettingsRepository.ensureLoaded()
        FlixioSpecialsSettingsRepository.settings
    }.collectAsStateWithLifecycle()
    val newYearActive = flixioSettings.newYear2027ThemeEnabled
    val cleanName = profileName?.trim()?.takeIf { it.isNotEmpty() }
    val currentHour = remember { CurrentDateProvider.currentHour() }
    val (baseGreeting, baseQuotes) = remember(currentHour) { greetingAndQuotes(currentHour) }
    val greeting = if (newYearActive) "Happy 2027" else baseGreeting
    val quotes = if (newYearActive) NEW_YEAR_2027_QUOTES else baseQuotes
    val headline = if (cleanName != null) "$greeting, $cleanName" else greeting

    var quoteIndex by remember(greeting) {
        mutableIntStateOf(Random.nextInt(quotes.size))
    }

    LaunchedEffect(greeting) {
        while (true) {
            delay(9_000L)
            quoteIndex = (quoteIndex + 1 + Random.nextInt((quotes.size - 1).coerceAtLeast(1))) % quotes.size
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (newYearActive) NewYear2027Palette.GoldBright else tokens.colors.accent),
            )
            Text(
                text = headline,
                fontFamily = HeadingFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 25.sp,
                lineHeight = 29.sp,
                color = if (newYearActive) NewYear2027Palette.ChampagneText else tokens.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                letterSpacing = (-0.6).sp,
                modifier = Modifier.weight(1f),
            )
            if (newYearActive) {
                Text(
                    text = "NYE '27",
                    fontFamily = ManropeFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.1.sp,
                    color = NewYear2027Palette.GoldBright,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(NewYear2027Palette.GoldPrimary.copy(alpha = 0.14f))
                        .border(
                            1.dp,
                            NewYear2027Palette.GoldPrimary.copy(alpha = 0.36f),
                            RoundedCornerShape(999.dp),
                        )
                        .let { mod ->
                            if (onNewYearBadgeClick != null) mod.clickable(onClick = onNewYearBadgeClick) else mod
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        AnimatedContent(
            targetState = quoteIndex,
            transitionSpec = {
                (fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 3 })
                    .togetherWith(fadeOut(tween(240)) + slideOutVertically(tween(240)) { -it / 4 })
            },
            label = "HomeMoodQuoteTransition",
        ) { index ->
            Text(
                text = quotes[index % quotes.size],
                fontFamily = ManropeFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = tokens.colors.textMuted.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 15.dp),
            )
        }
    }
}
