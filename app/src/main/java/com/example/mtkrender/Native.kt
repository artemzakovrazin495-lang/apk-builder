package com.example.mtkrender

import android.view.Surface

object Native {
    init { System.loadLibrary("mtkrender") }
    external fun start(surface: Surface, swapInterval: Int)
    external fun stop()
    external fun setSwapInterval(interval: Int)
    external fun setPacing(on: Boolean)
    external fun renderTid(): Int
    external fun lastFrameNs(): Long
    external fun setAffinity(tid: Int, performance: Boolean): Boolean
    /** role: 0 = prime, 1 = performance, 2 = efficiency */
    external fun setRole(tid: Int, role: Int): Boolean
    external fun affinityMask(tid: Int): String
    external fun setFrameRate(fps: Float)
    external fun cpuInfo(): String
}
