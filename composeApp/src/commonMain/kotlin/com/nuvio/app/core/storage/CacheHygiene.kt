package com.nuvio.app.core.storage

internal expect object CacheHygiene {
    fun performStartupTrim()
    fun measureTotalCacheBytes(): Long
    fun clearAppCaches(): Long
}
