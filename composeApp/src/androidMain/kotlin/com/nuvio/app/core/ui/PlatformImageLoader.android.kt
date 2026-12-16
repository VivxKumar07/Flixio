package com.nuvio.app.core.ui

import android.os.Build
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder

private const val MAX_IMAGE_DISK_CACHE_BYTES = 150L * 1024L * 1024L

internal actual fun ImageLoader.Builder.configurePlatformImageLoader(context: PlatformContext): ImageLoader.Builder =
    diskCache {
        DiskCache.Builder()
            .directory(context.cacheDir.resolve("coil_image_cache"))
            .maxSizeBytes(MAX_IMAGE_DISK_CACHE_BYTES)
            .build()
    }
    .components {
        if (Build.VERSION.SDK_INT >= 28) {
            add(AnimatedImageDecoder.Factory())
        } else {
            add(GifDecoder.Factory())
        }
    }