package com.veter.vpn

import kotlinx.coroutines.flow.MutableStateFlow

enum class VpnPhase { OFF, CONNECTING, ON, STOPPING }

object VpnBus {
    val phase = MutableStateFlow(VpnPhase.OFF)
    val error = MutableStateFlow<String?>(null)
}
