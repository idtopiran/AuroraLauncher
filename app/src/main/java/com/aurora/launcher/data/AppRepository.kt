package com.aurora.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

/**
 * Reads the set of launchable apps through PackageManager and turns each into an
 * [AppInfo] with a pre-rendered icon. All heavy work runs off the main thread.
 *
 * Icon rasterization is defensive on purpose: several Drawable types render nothing
 * unless they are prepared first (AnimatedVectorDrawable needs setVisible, ScaleDrawable
 * needs a level, StateListDrawable needs a state). Any icon that still comes out fully
 * transparent is replaced by a generated letter tile, so a grid cell is never invisible.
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
            .mapNotNull { (ri, ai) ->
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(ai.packageName)
                val bitmap = runCatching { rasterize(ri.loadIcon(pm), label) }.getOrElse { letterIcon(label) }
                AppInfo(
                    label = label,
                    packageName = ai.packageName,
                    activityName = ai.name,
                    iconBitmap = bitmap.asImageBitmap()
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

    /** Renders any launcher drawable into a square ARGB bitmap, with a letter fallback. */
    private fun rasterize(source: Drawable?, label: String): Bitmap {
        val size = iconSizePx
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)

        if (source != null) {
            val canvas = Canvas(bmp)
            prepare(source)

            val w = source.intrinsicWidth.coerceAtLeast(1)
            val h = source.intrinsicHeight.coerceAtLeast(1)

            // Adaptive icons carry the real artwork in the centre 72dp of a 108dp layer.
            // Since the UI clips to a squircle, zoom by 1.5 so the safe zone fills the tile.
            val overscan = if (source is AdaptiveIconDrawable) 1.5f else 1.0f
            val scale = (size.toFloat() / max(w, h)) * overscan
            val drawW = w * scale
            val drawH = h * scale

            canvas.save()
            canvas.translate((size - drawW) / 2f, (size - drawH) / 2f)
            canvas.scale(scale, scale)
            source.setBounds(0, 0, w, h)
            source.draw(canvas)
            canvas.restore()
        }

        return if (isBlank(bmp)) letterIcon(label) else bmp
    }

    /** Makes a drawable safe to rasterize in one static frame, off the main thread. */
    private fun prepare(drawable: Drawable) {
        drawable.callback = null
        drawable.alpha = 255
        runCatching { drawable.setState(intArrayOf(android.R.attr.state_enabled)) }
        // ScaleDrawable paints nothing while level == 0.
        runCatching { drawable.level = 10_000 }
        // AnimatedVectorDrawable skips drawing while not marked visible.
        runCatching { drawable.setVisible(true, false) }
    }

    private fun isBlank(bmp: Bitmap): Boolean {
        val stepX = max(1, bmp.width / 16)
        val stepY = max(1, bmp.height / 16)
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                if (Color.alpha(bmp.getPixel(x, y)) > 8) return false
                x += stepX
            }
            y += stepY
        }
        return true
    }

    /** Deterministic colored tile with the first letter of the app name. */
    private fun letterIcon(label: String): Bitmap {
        val size = iconSizePx
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val hue = ((label.hashCode() % 360) + 360) % 360
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.52f, 0.80f))
        }
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), size * 0.22f, size * 0.22f, bg)

        val text = label.trim().ifEmpty { "?" }.take(1).uppercase()
        val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = size * 0.46f
            isFakeBoldText = true
        }
        val fm = fg.fontMetrics
        val baseline = size / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, size / 2f, baseline, fg)

        return bmp
    }
}
