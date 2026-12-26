package dev.orikami.atoll

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ImageView
import android.widget.LinearLayout

/**
 * La rangée sous la barre du haut : une image, un titre, une ligne grise et un trait d'avancement,
 * puis des boutons ronds. Commune au mini lecteur de Breeze et à la reprise d'une vidéo de Cirrus.
 */
abstract class MediaRow(ctx: Context, artWidthDp: Float, private val emptyIcon: Int) : LinearLayout(ctx) {

    protected val info = LinearLayout(ctx)
    private val art = ImageView(ctx)
    private val title = Ui.text(ctx, 16f, 700, Ui.LABEL)
    private val line = Ui.text(ctx, 13f, 500, Ui.SECONDARY)
    private val bar = Bar(ctx)
    private val infoLit = Ui.shape(Ui.FILL, Ui.dpf(ctx, 18f), Ui.dp(ctx, 2f), Ui.WHITE)

    /** Les éléments que la télécommande peut atteindre, de gauche à droite. */
    var items: List<View> = listOf(info)
        private set

    /** Là où arrive le focus en entrant dans la rangée. */
    abstract val entry: RoundButton

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        clipChildren = false
        clipToPadding = false
        background = Ui.shape(Ui.CARD, Ui.dpf(ctx, 24f), Ui.dp(ctx, 1f), Ui.SEPARATOR)
        setPadding(Ui.dp(ctx, 8f), Ui.dp(ctx, 8f), Ui.dp(ctx, 16f), Ui.dp(ctx, 8f))

        info.orientation = HORIZONTAL
        info.gravity = Gravity.CENTER_VERTICAL
        info.setPadding(Ui.dp(ctx, 6f), Ui.dp(ctx, 6f), Ui.dp(ctx, 16f), Ui.dp(ctx, 6f))
        info.id = View.generateViewId()
        info.isFocusable = true
        info.isClickable = true
        Ui.plainFocus(info)
        info.setOnFocusChangeListener { _, on -> info.background = if (on) infoLit else null }

        art.scaleType = ImageView.ScaleType.CENTER_CROP
        art.background = Ui.shape(Ui.FILL, Ui.dpf(ctx, 12f))
        art.clipToOutline = true
        info.addView(art, LayoutParams(Ui.dp(ctx, artWidthDp), Ui.dp(ctx, ART_DP)))

        val words = LinearLayout(ctx)
        words.orientation = VERTICAL
        title.ellipsize = TextUtils.TruncateAt.END
        line.ellipsize = TextUtils.TruncateAt.END
        words.addView(title, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        words.addView(line, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = Ui.dp(ctx, 4f) })
        words.addView(bar, LayoutParams(MATCH_PARENT, Ui.dp(ctx, 3f)).apply { topMargin = Ui.dp(ctx, 9f) })
        info.addView(words, LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = Ui.dp(ctx, 14f) })
        addView(info, LayoutParams(0, MATCH_PARENT, 1f))
        showArt(null)
    }

    /** Pose les boutons à droite. Gauche et droite vont d'un élément au voisin, sans sortir de la rangée. */
    protected fun addButtons(vararg buttons: RoundButton) {
        val size = Ui.dp(context, RoundButton.SIZE_DP)
        for (button in buttons) addView(button, LayoutParams(size, size).apply { marginStart = Ui.dp(context, 12f) })
        items = listOf(info) + buttons
        for ((index, item) in items.withIndex()) {
            item.nextFocusLeftId = items[maxOf(index - 1, 0)].id
            item.nextFocusRightId = items[minOf(index + 1, items.size - 1)].id
        }
    }

    protected fun showTexts(name: String, detail: String) {
        title.text = name
        line.text = detail
        line.visibility = if (detail.isEmpty()) View.GONE else View.VISIBLE
        info.contentDescription = listOf(name, detail).filter { it.isNotEmpty() }.joinToString(", ")
    }

    protected fun showArt(picture: Bitmap?) {
        val pad = if (picture != null) 0 else Ui.dp(context, 14f)
        art.setPadding(pad, pad, pad, pad)
        art.scaleType = if (picture != null) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
        if (picture != null) art.setImageBitmap(picture) else art.setImageResource(emptyIcon)
    }

    protected fun showProgress(value: Float?) {
        bar.visibility = if (value == null) View.GONE else View.VISIBLE
        if (value != null) bar.set(value)
    }

    /** La rangée est retirée de l'écran : elle ne garde ni texte ni image. */
    open fun clear() {
        showTexts("", "")
        showArt(null)
    }

    /** Pour les aperçus de test. */
    fun previewLit() = entry.setLit(true, animate = false)

    private class Bar(ctx: Context) : View(ctx) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var value = 0f

        fun set(v: Float) {
            // Ne redessine que si le trait avance d'au moins un pixel.
            if ((v * width).toInt() == (value * width).toInt() && width > 0) return
            value = v
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val r = height / 2f
            paint.color = Ui.SEPARATOR
            canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, paint)
            paint.color = Ui.accent
            canvas.drawRoundRect(0f, 0f, maxOf(width * value, height.toFloat()), height.toFloat(), r, r, paint)
        }
    }

    companion object {
        const val HEIGHT_DP = 80f
        const val ART_DP = 52f
    }
}
