package dev.orikami.atoll

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * Le fond de l'accueil : la nuit du thème, éclairée en haut par ses deux couleurs. Immobile, donc
 * rien à recalculer pendant la navigation.
 */
class Backdrop(private val theme: Theme) : Drawable() {

    private val left = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val right = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)

    override fun onBoundsChange(bounds: Rect) {
        if (bounds.isEmpty) return
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        left.shader = light(bounds.left + w * 0.12f, bounds.top - h * 0.25f, w * 0.62f, theme.second, 0x78)
        right.shader = light(bounds.left + w * 0.82f, bounds.top - h * 0.35f, w * 0.60f, theme.accent, 0x5C)
    }

    /** Lumière douce : la couleur s'éteint en trois paliers pour ne pas dessiner de bord. */
    private fun light(x: Float, y: Float, r: Float, color: Int, strength: Int) = RadialGradient(
        x, y, r,
        intArrayOf(Ui.alpha(color, strength), Ui.alpha(color, strength * 45 / 100), Ui.alpha(color, strength * 12 / 100), Ui.alpha(color, 0)),
        floatArrayOf(0f, 0.42f, 0.74f, 1f),
        Shader.TileMode.CLAMP,
    )

    override fun draw(canvas: Canvas) {
        canvas.drawColor(theme.bg)
        canvas.drawRect(bounds, left)
        canvas.drawRect(bounds, right)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
