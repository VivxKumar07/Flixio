package com.nuvio.app.features.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal actual fun rememberPlayerDeviceStatus(): PlayerDeviceStatus {
    val formatter = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    var status by remember {
        mutableStateOf(
            PlayerDeviceStatus(
                timeLabel = LocalTime.now().format(formatter),
                currentTimeMillis = System.currentTimeMillis(),
                batteryPercent = null,
                batteryCharging = false,
                networkType = PlayerDeviceNetworkType.Wifi,
            ),
        )
    }

    LaunchedEffect(Unit) {
        while (true) {
            status = PlayerDeviceStatus(
                timeLabel = LocalTime.now().format(formatter),
                currentTimeMillis = System.currentTimeMillis(),
                batteryPercent = null,
                batteryCharging = false,
                networkType = PlayerDeviceNetworkType.Wifi,
            )
            delay(1000L)
        }
    }

    return status
}
