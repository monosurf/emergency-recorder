package com.notfallrecorder

/** Bildschirm in vier Zonen (2x2): 0=oben-links, 1=oben-rechts, 2=unten-links, 3=unten-rechts. */
object TapZones {
    fun of(x: Float, y: Float, w: Int, h: Int): Int {
        if (w <= 0 || h <= 0) return 0
        val col = if (x < w / 2f) 0 else 1
        val row = if (y < h / 2f) 0 else 1
        return row * 2 + col
    }
}
