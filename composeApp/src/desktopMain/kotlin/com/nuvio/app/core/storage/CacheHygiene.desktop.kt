package com.nuvio.app.core.storage

import java.io.File

internal actual object CacheHygiene {
    actual fun performStartupTrim() = Unit

    actual fun measureTotalCacheBytes(): Long = runCatching {
        directorySize(DesktopStorage.cacheDir.toFile())
    }.getOrDefault(0L)

    actual fun clearAppCaches(): Long {
        val before = measureTotalCacheBytes()
        runCatching {
            DesktopStorage.cacheDir.toFile().listFiles()?.forEach { it.deleteRecursively() }
        }
        return (before - measureTotalCacheBytes()).coerceAtLeast(0L)
    }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { directorySize(it) } ?: 0L
    }
}
