package com.nuvio.app.features.home.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.app.core.ui.HeadingFontFamily
import com.nuvio.app.core.ui.ManropeFontFamily
import com.nuvio.app.core.ui.nuvio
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
) {
    val tokens = MaterialTheme.nuvio
    val cleanName = profileName?.trim()?.takeIf { it.isNotEmpty() }
    val currentHour = remember { CurrentDateProvider.currentHour() }
    val (greeting, quotes) = remember(currentHour) { greetingAndQuotes(currentHour) }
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
        Text(
            text = headline,
            fontFamily = HeadingFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            color = tokens.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            letterSpacing = (-0.5).sp,
        )

        Spacer(modifier = Modifier.height(2.dp))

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
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = tokens.colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
