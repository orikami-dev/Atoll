package dev.orikami.atoll

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/**
 * Halo flou autour d'une carte sélectionnée. Calculé une seule fois par taille de carte, dans une
 * image à un seul canal, puis simplement recopié avec la couleur d'accent : aucun flou en direct.
 */
object Glow {
    private val cache = HashMap<String, Bitmap>()

    fun get(w: Int, h: Int, inset: Float, radius: Float, blur: Float): Bitmap {
        val key = "$w:$h:$inset:$radius:$blur"
        cache[key]?.let { return it }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = 0xFF000000.toInt()
        p.maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        Canvas(bmp).drawRoundRect(RectF(inset, inset, w - inset, h - inset), radius, radius, p)
        cache[key] = bmp
        return bmp
    }
}
