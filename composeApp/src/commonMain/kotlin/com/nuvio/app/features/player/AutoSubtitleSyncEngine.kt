package com.nuvio.app.features.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

enum class AutoSyncMethod(val label: String) {
    DIALOGUE_MATCH("Dialogue"),
    TIMING_CORRELATION("Timing"),
}

data class AutoSyncResult(
    val offsetMs: Int,
    val confidencePercent: Int,
    val anchorCount: Int,
    val method: AutoSyncMethod,
    val sourceLabel: String = "",
)

/**
 * Lightweight, non-AI Subtitle AutoSync engine modeled after Nuvio's alignment pipeline:
 * 1. Tries lexical dialogue anchor matching (normalized token/bigram similarity) for
 *    same-language subtitle tracks — gives pinpoint accuracy even across intros/cuts.
 * 2. Falls back to smoothed speech-onset delta histogram correlation so cross-language
 *    tracks (e.g., syncing Hindi/Spanish addon subs against an English reference track)
 *    still align reliably with zero AI or network model overhead.
 */
object AutoSubtitleSyncEngine {
    private const val MAX_SEARCH_OFFSET_MS = 60_000L
    private const val BIN_SIZE_MS = 250L
    private const val INLIER_TOLERANCE_DIALOGUE_MS = 550L
    private const val INLIER_TOLERANCE_TIMING_MS = 450L
    private const val MIN_DIALOGUE_ANCHORS = 4
    private const val MIN_TIMING_ANCHORS = 6

    private val sdhNoiseRegex = Regex("""\[[^\]]*]|\([^)]*\)|♪+|[^a-z0-9\s']""")
    private val whitespaceRegex = Regex("""\s+""")

    fun align(
        targetCues: List<SubtitleSyncCue>,
        referenceCues: List<SubtitleSyncCue>,
        sourceLabel: String = "",
    ): AutoSyncResult? {
        if (targetCues.size < 4 || referenceCues.size < 4) return null

        val cleanTarget = targetCues.filter { it.startTimeMs >= 0L && it.text.isNotBlank() }.sortedBy { it.startTimeMs }
        val cleanRef = referenceCues.filter { it.startTimeMs >= 0L && it.text.isNotBlank() }.sortedBy { it.startTimeMs }
        if (cleanTarget.size < 4 || cleanRef.size < 4) return null

        // Stage 1: Dialogue text matching (highest accuracy for same language)
        alignByDialogueMatch(cleanTarget, cleanRef, sourceLabel)?.let { result ->
            if (result.confidencePercent >= 45) return result
        }

        // Stage 2: Cross-language onset-timing correlation histogram
        return alignByTimingCorrelation(cleanTarget, cleanRef, sourceLabel)
    }

    internal fun alignByDialogueMatch(
        targetCues: List<SubtitleSyncCue>,
        referenceCues: List<SubtitleSyncCue>,
        sourceLabel: String,
    ): AutoSyncResult? {
        val sampleTarget = subsample(targetCues, maxCount = 260)
        val refNormalized = referenceCues.map { cue ->
            cue.startTimeMs to tokenize(cue.text)
        }.filter { it.second.size >= 2 }
        if (refNormalized.isEmpty()) return null

        val deltas = mutableListOf<Long>()
        var refWindowStart = 0

        for (tCue in sampleTarget) {
            val tTokens = tokenize(tCue.text)
            if (tTokens.size < 2) continue

            while (
                refWindowStart < refNormalized.size &&
                refNormalized[refWindowStart].first < tCue.startTimeMs - MAX_SEARCH_OFFSET_MS
            ) {
                refWindowStart++
            }

            var bestScore = 0.0
            var bestDelta = 0L
            var idx = refWindowStart
            while (idx < refNormalized.size) {
                val (rStart, rTokens) = refNormalized[idx]
                if (rStart > tCue.startTimeMs + MAX_SEARCH_OFFSET_MS) break
                val score = jaccard(tTokens, rTokens)
                if (score > bestScore) {
                    bestScore = score
                    bestDelta = rStart - tCue.startTimeMs
                }
                idx++
            }

            if (bestScore >= 0.55) {
                deltas += bestDelta
            }
        }

        if (deltas.size < MIN_DIALOGUE_ANCHORS) return null

        val sortedDeltas = deltas.sorted()
        // Sliding window consensus to pick the densest delta cluster
        var bestClusterStart = 0
        var bestClusterCount = 0
        var left = 0
        for (right in sortedDeltas.indices) {
            while (sortedDeltas[right] - sortedDeltas[left] > INLIER_TOLERANCE_DIALOGUE_MS * 2) {
                left++
            }
            val count = right - left + 1
            if (count > bestClusterCount) {
                bestClusterCount = count
                bestClusterStart = left
            }
        }

        if (bestClusterCount < MIN_DIALOGUE_ANCHORS) return null

        val inliers = sortedDeltas.subList(bestClusterStart, bestClusterStart + bestClusterCount)
        val medianOffset = median(inliers)
            .coerceIn(SUBTITLE_DELAY_MIN_MS.toLong(), SUBTITLE_DELAY_MAX_MS.toLong())
            .toInt()
        val agreementRatio = bestClusterCount.toFloat() / deltas.size.toFloat()
        val anchorScore = (bestClusterCount.toFloat() / 16f).coerceIn(0f, 1f)
        val confidence = ((agreementRatio * 0.65f + anchorScore * 0.35f) * 100f)
            .roundToInt()
            .coerceIn(1, 99)

        return AutoSyncResult(
            offsetMs = medianOffset,
            confidencePercent = confidence,
            anchorCount = bestClusterCount,
            method = AutoSyncMethod.DIALOGUE_MATCH,
            sourceLabel = sourceLabel,
        )
    }

    internal fun alignByTimingCorrelation(
        targetCues: List<SubtitleSyncCue>,
        referenceCues: List<SubtitleSyncCue>,
        sourceLabel: String,
    ): AutoSyncResult? {
        val sampleTarget = subsample(targetCues, maxCount = 220)
        val sampleRef = subsample(referenceCues, maxCount = 450)
        val bucketCount = ((MAX_SEARCH_OFFSET_MS * 2) / BIN_SIZE_MS).toInt() + 1
        val histogram = IntArray(bucketCount)

        var refStartIdx = 0
        for (tCue in sampleTarget) {
            while (
                refStartIdx < sampleRef.size &&
                sampleRef[refStartIdx].startTimeMs < tCue.startTimeMs - MAX_SEARCH_OFFSET_MS
            ) {
                refStartIdx++
            }
            var j = refStartIdx
            while (j < sampleRef.size) {
                val delta = sampleRef[j].startTimeMs - tCue.startTimeMs
                if (delta > MAX_SEARCH_OFFSET_MS) break
                val bin = ((delta + MAX_SEARCH_OFFSET_MS) / BIN_SIZE_MS).toInt()
                if (bin in histogram.indices) {
                    histogram[bin]++
                }
                j++
            }
        }

        // 3-tap triangular smoothing so boundary splits don't weaken true peaks
        var bestBin = -1
        var bestSmooth = 0.0
        var sumSmooth = 0.0
        var nonZeroBins = 0
        for (i in histogram.indices) {
            val left = if (i > 0) histogram[i - 1] else 0
            val right = if (i < histogram.lastIndex) histogram[i + 1] else 0
            val smooth = left * 0.5 + histogram[i] + right * 0.5
            if (smooth > 0.0) {
                sumSmooth += smooth
                nonZeroBins++
            }
            if (smooth > bestSmooth) {
                bestSmooth = smooth
                bestBin = i
            }
        }

        if (bestBin < 0 || nonZeroBins == 0) return null
        val approxOffsetMs = bestBin * BIN_SIZE_MS - MAX_SEARCH_OFFSET_MS

        // Refine to median of all cue pairs within tolerance of the histogram peak
        val inlierDeltas = mutableListOf<Long>()
        var refScan = 0
        for (tCue in sampleTarget) {
            val expectedRef = tCue.startTimeMs + approxOffsetMs
            while (refScan < sampleRef.size && sampleRef[refScan].startTimeMs < expectedRef - INLIER_TOLERANCE_TIMING_MS) {
                refScan++
            }
            var j = refScan
            var bestPairDelta: Long? = null
            var bestPairAbs = Long.MAX_VALUE
            while (j < sampleRef.size && sampleRef[j].startTimeMs <= expectedRef + INLIER_TOLERANCE_TIMING_MS) {
                val delta = sampleRef[j].startTimeMs - tCue.startTimeMs
                val err = abs(delta - approxOffsetMs)
                if (err < bestPairAbs) {
                    bestPairAbs = err
                    bestPairDelta = delta
                }
                j++
            }
            if (bestPairDelta != null) inlierDeltas += bestPairDelta
        }

        if (inlierDeltas.size < MIN_TIMING_ANCHORS) return null

        val refinedOffset = median(inlierDeltas.sorted())
            .coerceIn(SUBTITLE_DELAY_MIN_MS.toLong(), SUBTITLE_DELAY_MAX_MS.toLong())
            .toInt()
        val meanNoise = sumSmooth / max(1, nonZeroBins)
        val snr = if (meanNoise > 0.0) bestSmooth / meanNoise else 1.0
        if (snr < 2.1) return null

        val confidence = (((snr - 1.5) / 5.5) * 80.0 + (inlierDeltas.size.toDouble() / sampleTarget.size.toDouble()) * 20.0)
            .roundToInt()
            .coerceIn(25, 95)

        return AutoSyncResult(
            offsetMs = refinedOffset,
            confidencePercent = confidence,
            anchorCount = inlierDeltas.size,
            method = AutoSyncMethod.TIMING_CORRELATION,
            sourceLabel = sourceLabel,
        )
    }

    fun pickBestReferenceCandidate(
        selected: AddonSubtitle,
        allAddonSubtitles: List<AddonSubtitle>,
    ): AddonSubtitle? {
        val candidates = allAddonSubtitles.filter { it.url != selected.url && it.url.isNotBlank() }
        if (candidates.isEmpty()) return null
        val selectedLang = SubtitleLanguageMatching.normalizeLanguageCode(selected.language)
        return candidates.maxByOrNull { candidate ->
            val candLang = SubtitleLanguageMatching.normalizeLanguageCode(candidate.language)
            var score = 0
            if (candLang == selectedLang && selectedLang.isNotBlank()) score += 40
            if (candLang == "en") score += 20
            if (!candidate.addonName.isNullOrBlank()) score += 5
            if (candidate.url.lowercase().endsWith(".srt")) score += 3
            score
        }
    }

    private fun tokenize(text: String): Set<String> {
        val cleaned = sdhNoiseRegex.replace(text.lowercase(), " ")
        return whitespaceRegex.split(cleaned)
            .asSequence()
            .map { it.trim('\'', ' ') }
            .filter { it.length >= 2 }
            .toSet()
    }

    private fun jaccard(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        var intersection = 0
        val smaller = if (a.size <= b.size) a else b
        val larger = if (a.size <= b.size) b else a
        for (token in smaller) {
            if (token in larger) intersection++
        }
        val union = a.size + b.size - intersection
        return if (union <= 0) 0.0 else intersection.toDouble() / union.toDouble()
    }

    private fun subsample(cues: List<SubtitleSyncCue>, maxCount: Int): List<SubtitleSyncCue> {
        if (cues.size <= maxCount) return cues
        val step = cues.size.toDouble() / maxCount.toDouble()
        return List(maxCount) { i -> cues[(i * step).toInt().coerceAtMost(cues.lastIndex)] }
    }

    private fun median(sorted: List<Long>): Long {
        if (sorted.isEmpty()) return 0L
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2L
    }
}

/**
 * Lightweight, thread-safe passive buffer collecting embedded subtitle cues emitted during
 * playback so Auto Subtitle Sync can align external addon subtitles directly against the active
 * video's embedded track with zero extra network requests.
 */
object PlayerSubtitleReferenceBuffer {
    private const val MAX_CUES = 240
    private val state = MutableStateFlow<Pair<String?, List<SubtitleSyncCue>>>(null to emptyList())

    fun reset(sourceKey: String?) {
        state.update { (currentKey, currentCues) ->
            if (currentKey == sourceKey) currentKey to currentCues else sourceKey to emptyList()
        }
    }

    fun record(startTimeMs: Long, text: String) {
        if (startTimeMs < 0L || text.isBlank()) return
        val normalized = text.trim()
        state.update { (key, list) ->
            val last = list.lastOrNull()
            if (last != null && last.text == normalized && abs(last.startTimeMs - startTimeMs) < 1_500L) {
                key to list
            } else {
                val next = if (list.size >= MAX_CUES) {
                    list.drop(1) + SubtitleSyncCue(startTimeMs = startTimeMs, text = normalized)
                } else {
                    list + SubtitleSyncCue(startTimeMs = startTimeMs, text = normalized)
                }
                key to next
            }
        }
    }

    fun snapshot(): List<SubtitleSyncCue> = state.value.second
}
