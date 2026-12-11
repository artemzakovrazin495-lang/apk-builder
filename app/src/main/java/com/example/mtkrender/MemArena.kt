package com.example.mtkrender

object MemArena {
    init { System.loadLibrary("mtkrender") }
    external fun reserve(mb: Int): String
    external fun lockAll(): String
    external fun release()
}
