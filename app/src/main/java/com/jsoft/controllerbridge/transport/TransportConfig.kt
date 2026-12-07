package com.jsoft.controllerbridge.transport

import com.jsoft.controllerbridge.BuildConfig

object TransportConfig {
    /** Keep the simulator opt-in only; real Chiaki-ng transport is the default. */
    val USE_MOCK_TRANSPORT: Boolean = BuildConfig.DEBUG && BuildConfig.ENABLE_INPUT_SIMULATOR
}
