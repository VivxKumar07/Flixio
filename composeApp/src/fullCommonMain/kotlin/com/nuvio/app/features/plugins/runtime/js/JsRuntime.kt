package com.nuvio.app.features.plugins.runtime.js

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.quickJs
import com.nuvio.app.features.plugins.runtime.pluginDispatcher
import kotlinx.coroutines.CoroutineDispatcher

internal class JsRuntime(
    private val dispatcher: CoroutineDispatcher = pluginDispatcher
) {
    suspend fun <T> use(block: suspend QuickJs.() -> T): T {
        return quickJs(dispatcher) {
            block()
        }
    }
}
