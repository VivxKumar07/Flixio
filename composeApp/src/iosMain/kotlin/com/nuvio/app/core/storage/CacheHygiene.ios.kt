package com.nuvio.app.core.storage

internal actual object CacheHygiene {
    actual fun performStartupTrim() = Unit
    actual fun measureTotalCacheBytes(): Long = 0L
    actual fun clearAppCaches(): Long = 0L
}
