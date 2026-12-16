package com.nuvio.app.features.livetv

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess

data class LiveTvHlsVariant(
    val label: String,
    val url: String,
    val bandwidth: Long = 0L,
)

internal object LiveTvHlsQualityResolver {
    private val http = HttpClient()
    private val resolutionRegex = Regex("RESOLUTION=\\d+x(\\d+)", RegexOption.IGNORE_CASE)
    private val bandwidthRegex = Regex("BANDWIDTH=(\\d+)", RegexOption.IGNORE_CASE)

    suspend fun resolveVariants(channel: LiveTvChannel): List<LiveTvHlsVariant> {
        val url = channel.streamUrl
        if (!url.contains(".m3u8", ignoreCase = true) &&
            channel.streamType?.equals("hls", ignoreCase = true) != true
        ) {
            return emptyList()
        }
        val body = runCatching {
            val resp = http.get(url) {
                channel.headers.forEach { (k, v) -> header(k, v) }
            }
            if (!resp.status.isSuccess()) return emptyList()
            resp.bodyAsText()
        }.getOrNull() ?: return emptyList()

        if (!body.contains("#EXT-X-STREAM-INF", ignoreCase = true)) return emptyList()

        val lines = body.lines().map { it.trim() }
        val variants = mutableListOf<LiveTvHlsVariant>()
        var pendingInfo: String? = null
        for (line in lines) {
            if (line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                pendingInfo = line
            } else if (pendingInfo != null && line.isNotBlank() && !line.startsWith("#")) {
                val height = resolutionRegex.find(pendingInfo)?.groupValues?.getOrNull(1)?.toIntOrNull()
                val bandwidth = bandwidthRegex.find(pendingInfo)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                val resLabel = height?.let { "${it}p" } ?: "Stream"
                val bwLabel = if (bandwidth > 0L) " • ${((bandwidth / 100_000L) / 10.0)} Mbps" else ""
                val resolvedUrl = resolveRelativeUrl(url, line)
                variants += LiveTvHlsVariant(
                    label = "$resLabel$bwLabel",
                    url = resolvedUrl,
                    bandwidth = bandwidth,
                )
                pendingInfo = null
            }
        }
        return variants.sortedByDescending { it.bandwidth }
    }

    private fun resolveRelativeUrl(masterUrl: String, entry: String): String {
        if (entry.startsWith("http://") || entry.startsWith("https://")) return entry
        val queryIdx = masterUrl.indexOf('?')
        val cleanMaster = if (queryIdx >= 0) masterUrl.substring(0, queryIdx) else masterUrl
        val base = cleanMaster.substringBeforeLast('/', cleanMaster)
        return if (entry.startsWith("/")) {
            val schemeEnd = cleanMaster.indexOf("://")
            val hostEnd = if (schemeEnd >= 0) cleanMaster.indexOf('/', schemeEnd + 3) else -1
            val origin = if (hostEnd >= 0) cleanMaster.substring(0, hostEnd) else cleanMaster
            "$origin$entry"
        } else {
            "$base/$entry"
        }
    }
}
