package com.nuvio.app.features.player

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AutoSubtitleSyncEngineTest {

    @Test
    fun dialogueMatchFindsPositiveConstantOffsetDespiteOutliers() {
        val offsetMs = 2_350L
        val lines = listOf(
            "We need to get out of here right now",
            "Check the perimeter near the east gate",
            "I already locked the basement doors",
            "Nobody leaves this station until sunrise",
            "Turn off the radio before they trace us",
            "Wait did you hear that sound upstairs",
            "Keep your eyes on the hallway mirror",
            "Everything is going to be alright soon",
        )
        val reference = lines.mapIndexed { idx, text ->
            SubtitleSyncCue(startTimeMs = 10_000L + idx * 4_500L + offsetMs, text = text)
        }
        val target = lines.mapIndexed { idx, text ->
            SubtitleSyncCue(startTimeMs = 10_000L + idx * 4_500L, text = text)
        } + listOf(
            SubtitleSyncCue(startTimeMs = 95_000L, text = "Totally unrelated bonus line here"),
            SubtitleSyncCue(startTimeMs = 102_000L, text = "Another random outro credit text"),
        )

        val result = AutoSubtitleSyncEngine.align(
            targetCues = target,
            referenceCues = reference,
            sourceLabel = "Embedded track",
        )

        assertNotNull(result)
        assertEquals(AutoSyncMethod.DIALOGUE_MATCH, result.method)
        assertTrue(abs(result.offsetMs - offsetMs.toInt()) <= 100, "Expected ~${offsetMs}ms, got ${result.offsetMs}ms")
        assertTrue(result.confidencePercent >= 60)
        assertTrue(result.anchorCount >= 6)
    }

    @Test
    fun dialogueMatchFindsNegativeOffsetWithSdhTags() {
        val offsetMs = -1_800L
        val lines = listOf(
            "Where did you hide the silver key",
            "It was inside the library desk drawer",
            "Someone broke the lock earlier tonight",
            "Call the detective and bring the lantern",
            "We have less than twenty minutes left",
            "Do not open the envelope until midnight",
        )
        val reference = lines.mapIndexed { idx, text ->
            SubtitleSyncCue(startTimeMs = 30_000L + idx * 5_000L + offsetMs, text = text)
        }
        val target = lines.mapIndexed { idx, text ->
            SubtitleSyncCue(startTimeMs = 30_000L + idx * 5_000L, text = "[sighs] $text ♪")
        }

        val result = AutoSubtitleSyncEngine.align(target, reference)

        assertNotNull(result)
        assertEquals(AutoSyncMethod.DIALOGUE_MATCH, result.method)
        assertTrue(abs(result.offsetMs - offsetMs.toInt()) <= 100, "Expected ~${offsetMs}ms, got ${result.offsetMs}ms")
    }

    @Test
    fun timingCorrelationAlignsCrossLanguageSubtitles() {
        val offsetMs = -3_200L
        val baseTimes = (0 until 18).map { 15_000L + it * 6_300L + (it % 3) * 1_100L }
        val reference = baseTimes.mapIndexed { idx, t ->
            SubtitleSyncCue(startTimeMs = t + offsetMs, text = "english dialogue sentence number $idx")
        }
        val target = baseTimes.mapIndexed { idx, t ->
            SubtitleSyncCue(startTimeMs = t, text = "texto traducido totalmente distinto $idx")
        }

        val result = AutoSubtitleSyncEngine.align(target, reference)

        assertNotNull(result)
        assertEquals(AutoSyncMethod.TIMING_CORRELATION, result.method)
        assertTrue(abs(result.offsetMs - offsetMs.toInt()) <= 250, "Expected ~${offsetMs}ms, got ${result.offsetMs}ms")
        assertTrue(result.anchorCount >= 10)
    }

    @Test
    fun returnsNullWhenTooFewCues() {
        val tiny = listOf(
            SubtitleSyncCue(1_000L, text = "Hello there"),
            SubtitleSyncCue(3_000L, text = "General Kenobi"),
        )
        assertNull(AutoSubtitleSyncEngine.align(tiny, tiny))
    }

    @Test
    fun pickBestReferencePrefersSameLanguageAndExcludesSelected() {
        val selected = AddonSubtitle(id = "1", url = "https://a/es1.srt", language = "es", display = "Spanish 1")
        val french = AddonSubtitle(id = "2", url = "https://a/fr.srt", language = "fr", display = "French")
        val english = AddonSubtitle(id = "3", url = "https://a/en.srt", language = "en", display = "English")
        val spanishRef = AddonSubtitle(id = "4", url = "https://a/es2.srt", language = "es", display = "Spanish 2", addonName = "OpenSubtitles")

        val picked = AutoSubtitleSyncEngine.pickBestReferenceCandidate(
            selected = selected,
            allAddonSubtitles = listOf(selected, french, english, spanishRef),
        )
        assertEquals("https://a/es2.srt", picked?.url)
    }

    @Test
    fun referenceBufferResetsOnSourceChangeAndDeduplicates() {
        PlayerSubtitleReferenceBuffer.reset("source-A")
        PlayerSubtitleReferenceBuffer.record(1_000L, "Hello world")
        PlayerSubtitleReferenceBuffer.record(1_500L, "Hello world")
        PlayerSubtitleReferenceBuffer.record(5_000L, "Second line")
        assertEquals(2, PlayerSubtitleReferenceBuffer.snapshot().size)

        PlayerSubtitleReferenceBuffer.reset("source-B")
        assertEquals(0, PlayerSubtitleReferenceBuffer.snapshot().size)
    }
}
