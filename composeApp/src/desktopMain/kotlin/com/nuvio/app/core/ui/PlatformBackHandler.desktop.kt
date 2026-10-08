package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember

internal class PlatformBackRegistration(
    var enabled: Boolean,
    var onBack: () -> Unit,
)

internal object PlatformBackDispatcher {
    private val registrations = mutableListOf<PlatformBackRegistration>()

    fun register(reg: PlatformBackRegistration) {
        registrations.add(reg)
    }

    fun unregister(reg: PlatformBackRegistration) {
        registrations.remove(reg)
    }

    fun handleBack(): Boolean {
        val last = registrations.lastOrNull { it.enabled }
        if (last != null) {
            last.onBack()
            return true
        }
        return false
    }
}

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    val registration = remember { PlatformBackRegistration(enabled, onBack) }
    SideEffect {
        registration.enabled = enabled
        registration.onBack = onBack
    }
    DisposableEffect(registration) {
        PlatformBackDispatcher.register(registration)
        onDispose { PlatformBackDispatcher.unregister(registration) }
    }
}
