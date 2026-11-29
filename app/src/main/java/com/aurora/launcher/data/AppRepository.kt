package com.aurora.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads the set of launchable apps through PackageManager and turns each into an
 * [AppInfo] with a pre-rendered icon. All heavy work runs off the main thread.
 */
class AppRepository(private val context: Context) {

    private val density: Float = context.resources.displayMetrics.density
    private val iconSizePx: Int = (64 * density).toInt().coerceAtLeast(1)

    suspend fun loadApps(): List<AppInfo> = withContext(Dispatchers.Default) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = pm.queryIntentActivities(mainIntent, 0)

        resolved
            .asSequence()
            .mapNotNull { ri -> ri.activityInfo?.let { ri to it } }
            .map { (ri, ai) ->
                AppInfo(
                    label = ri.loadLabel(pm).toString(),
                    packageName = ai.packageName,
                    activityName = ai.name,
                    iconBitmap = ri.loadIcon(pm).toBitmapArgb().asImageBitmap()
                )
            }
            .toList()
            .distinctBy { it.packageName to it.activityName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchIntent(app: AppInfo): Intent =
        Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

    private fun Drawable.toBitmapArgb(): Bitmap {
        val w = if (intrinsicWidth > 0) intrinsicWidth else iconSizePx
        val h = if (intrinsicHeight > 0) intrinsicHeight else iconSizePx
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, w, h)
        draw(canvas)
        return bmp
    }
}
