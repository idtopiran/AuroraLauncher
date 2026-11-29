package com.aurora.launcher.data

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Immutable snapshot of a launchable application.
 * The icon is pre-rasterized once at load time so the UI thread never converts
 * a Drawable during scrolling (keeps the home screen smooth and cheap on hardware).
 */
data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val iconBitmap: ImageBitmap
)
