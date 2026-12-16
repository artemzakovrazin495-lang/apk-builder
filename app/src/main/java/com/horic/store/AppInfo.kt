package com.horic.store

data class AppInfo(
    val packageName: String,
    val name: String,
    val summary: String,
    val description: String,
    val iconUrl: String?,
    val author: String,
    val version: String,
    val apkUrl: String?,
    val size: Long,
    val updated: String,
    val source: String = "F-Droid"
)
