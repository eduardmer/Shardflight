package com.shardflight.engine

/** Fixed virtual world. Every mode simulates in these units; the renderer scales them to the screen. */
object World {
    const val WIDTH = 360f
    const val HEIGHT = 720f
    const val FLOOR = HEIGHT - 44f

    /** Fixed simulation step: 120 updates per second, independent of the display rate. */
    const val STEP = 1f / 120f
}
