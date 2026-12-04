package com.cleandroid.app.data

import androidx.compose.ui.graphics.ImageBitmap

data class AppStorageInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val cacheBytes: Long,
    val dataBytes: Long,
    val apkBytes: Long,
    val isSystem: Boolean,
) {
    val totalBytes: Long get() = cacheBytes + dataBytes + apkBytes
}

data class StorageSnapshot(
    val apps: List<AppStorageInfo>,
    val totalBytes: Long,
    val freeBytes: Long,
) {
    val totalCache: Long get() = apps.sumOf { it.cacheBytes }
}

data class TrackerSignature(
    val name: String,
    val category: String,
    val marker: String,
)

data class AppTrackerResult(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val hits: List<TrackerSignature>,
)

data class PermissionGroup(
    val permission: String,
    val title: String,
    val packages: List<String>,
)
