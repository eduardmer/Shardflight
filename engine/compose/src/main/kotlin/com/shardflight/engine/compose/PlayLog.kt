package com.shardflight.engine.compose

import androidx.compose.runtime.staticCompositionLocalOf

/** Receives the log of one finished endless run. */
fun interface PlayLogSink {
    fun save(name: String, lines: List<String>)
}

/** Endless runs are only recorded when the app provides a sink here. */
val LocalPlayLog = staticCompositionLocalOf<PlayLogSink?> { null }
