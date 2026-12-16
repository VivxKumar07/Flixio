package com.nuvio.app.core.storage

import android.content.Context
import com.nuvio.app.features.p2p.P2pSettingsRepository
import java.io.File

internal actual object CacheHygiene {
    private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    actual fun performStartupTrim() {
        val ctx = appContext ?: return
        runCatching {
            val now = System.currentTimeMillis()
            val maxAgeMs = 24L * 60L * 60L * 1000L

            // Remove downloaded update APKs older than 24 hours
            File(ctx.cacheDir, "updates").listFiles()?.forEach { file ->
                if (file.isFile && (now - file.lastModified()) > maxAgeMs) {
                    file.delete()
                }
            }

            // Trim subtitle cache if larger than 25 MB
            val subDir = File(ctx.cacheDir, "subtitle_cache")
            if (subDir.isDirectory && directorySize(subDir) > 25L * 1024L * 1024L) {
                subDir.listFiles()?.sortedBy { it.lastModified() }?.dropLast(10)?.forEach { it.deleteRecursively() }
            }

            // If P2P is disabled, remove leftover torrent payload files older than 24 hours
            if (!P2pSettingsRepository.uiState.value.p2pEnabled) {
                val p2pDir = File(ctx.cacheDir, "nuvio-engine/payload")
                if (p2pDir.isDirectory) {
                    p2pDir.listFiles()?.forEach { entry ->
                        if ((now - entry.lastModified()) > maxAgeMs) {
                            entry.deleteRecursively()
                        }
                    }
                }
            }
        }
    }

    actual fun measureTotalCacheBytes(): Long {
        val ctx = appContext ?: return 0L
        return runCatching { directorySize(ctx.cacheDir) }.getOrDefault(0L)
    }

    actual fun clearAppCaches(): Long {
        val ctx = appContext ?: return 0L
        val before = measureTotalCacheBytes()
        runCatching {
            listOf("coil_image_cache", "image_cache", "subtitle_cache", "updates", "addon_http", "nuvio-engine/payload")
                .forEach { rel ->
                    val dir = File(ctx.cacheDir, rel)
                    if (dir.exists()) dir.deleteRecursively()
                }
        }
        val after = measureTotalCacheBytes()
        return (before - after).coerceAtLeast(0L)
    }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { directorySize(it) } ?: 0L
    }
}
