package com.aurora.launcher.ui.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * A continuous-curvature "squircle" via a superellipse, sampling points around:
 *   |x/a|^n + |y/b|^n = 1
 * Higher [exponent] => more square; ~4.2 reads as the iOS/HarmonyOS icon tile.
 * Pure geometry, no external dependency, so it stays lightweight.
 */
class SquircleShape(
    private val exponent: Float = 4.2f,
    private val steps: Int = 120
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val a = size.width / 2f
        val b = size.height / 2f
        val power = 2f / exponent
        val twoPi = (2.0 * Math.PI).toFloat()
        val path = Path()

        for (i in 0..steps) {
            val t = (i.toFloat() / steps) * twoPi
            val c = cos(t)
            val s = sin(t)
            val x = a * signOf(c) * abs(c).pow(power)
            val y = b * signOf(s) * abs(s).pow(power)
            val px = a + x
            val py = b + y
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        return Outline.Generic(path)
    }

    private fun signOf(v: Float): Float = if (v < 0f) -1f else 1f
}
