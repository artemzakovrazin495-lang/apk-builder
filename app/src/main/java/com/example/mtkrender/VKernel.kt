package com.example.mtkrender

object VKernel {
    init { System.loadLibrary("mtkrender") }
    external fun boot(version: Int)
    external fun exec(line: String): String
    external fun prompt(): String
    external fun snapshot(): String
    external fun restore(data: String): Boolean
}
