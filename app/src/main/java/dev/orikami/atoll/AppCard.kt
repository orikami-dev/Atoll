package dev.orikami.atoll

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout

/**
 * Carte d'une appli, avec son nom dessous quand elle est sélectionnée. Affiche la bannière fournie
 * par l'appli, sinon une tuile sombre avec icône et nom. Sélectionnée : agrandie, liseré blanc et
 * halo de la couleur d'accent.
 */
class AppCard(ctx: Context, val entry: AppEntry, cardWdp: Float, cardHdp: Float, private val big: Boolean) :
    LinearLayout(ctx) {

    private val pad = Ui.dp(ctx, PAD_DP)
    private val cardW = Ui.dp(ctx, cardWdp)
    private val cardH = Ui.dp(ctx, cardHdp)
    private val captionH = Ui.dp(ctx, if (big) 22f else 20f)
    private val frame = Frame(ctx)
    private val caption = Ui.text(ctx, if (big) 14f else 12.5f, 600, Ui.LABEL)
    private val dim = ColorDrawable(Ui.alpha(Ui.BG, 0x33))
    private var lit = false

    /** Taille totale de la case : carte, marge du halo et ligne du nom. */
    val outerWidth = cardW + pad * 2
    val outerHeight = cardH + pad * 2 + captionH

    /** Cadre de déplacement (couleur d'accent) au lieu du cadre blanc. */
    var moving: Boolean = false
        set(value) {
            field = value
            frame.invalidate()
        }

    init {
        orientation = VERTICAL
        isFocusable = true
        isClickable = true
        isLongClickable = true
        clipChildren = false
        clipToPadding = false
        contentDescription = entry.label
        tag = entry.pkg
        id = View.generateViewId()
        Ui.plainFocus(this)

        addView(frame, LayoutParams(outerWidth, cardH + pad * 2))
        caption.text = entry.label
        caption.ellipsize = TextUtils.TruncateAt.END
        caption.setPadding(pad, 0, pad, 0)
        caption.visibility = View.INVISIBLE
        addView(caption, LayoutParams(outerWidth, captionH))

        frame.inner.foreground = dim
        setOnFocusChangeListener { _, hasFocus -> setLit(hasFocus, animate = true) }
    }

    /** Applique l'aspect « sélectionnée ». Sans animation pour les aperçus hors appareil. */
    fun setLit(on: Boolean, animate: Boolean) {
        lit = on
        frame.inner.foreground = if (on) null else dim
        caption.visibility = if (on) View.VISIBLE else View.INVISIBLE
        val scale = if (on) SCALE else 1f
        val shift = if (on) cardH * (SCALE - 1f) / 2f else 0f
        translationZ = if (on) Ui.dpf(context, 6f) else 0f
        if (animate) {
            frame.animate().scaleX(scale).scaleY(scale).setDuration(130).start()
            caption.animate().translationY(shift).setDuration(130).start()
        } else {
            frame.scaleX = scale
            frame.scaleY = scale
            caption.translationY = shift
        }
        frame.invalidate()
    }

    private inner class Frame(ctx: Context) : FrameLayout(ctx) {
        private val radius = Ui.dpf(ctx, if (big) 18f else 14f)
        private val strokeW = Ui.dpf(ctx, if (big) 3f else 2.5f)
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
        }
        private val glowPaint = Paint(Paint.FILTER_BITMAP_FLAG)
        private val rect = RectF()
        val inner = FrameLayout(ctx)

        init {
            setPadding(pad, pad, pad, pad)
            clipChildren = false
            clipToPadding = false
            inner.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, radius)
                }
            }
            inner.clipToOutline = true
            addView(inner, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

            if (entry.banner != null) {
                val image = ImageView(ctx)
                image.scaleType = ImageView.ScaleType.CENTER_CROP
                image.setImageDrawable(entry.banner)
                inner.addView(image, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            } else {
                inner.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Ui.FILL, Ui.CARD))
                val box = LinearLayout(ctx)
                box.orientation = HORIZONTAL
                box.gravity = Gravity.CENTER_VERTICAL
                val m = Ui.dp(ctx, if (big) 16f else 12f)
                box.setPadding(m, 0, m, 0)
                if (entry.icon != null) {
                    val size = (cardH * 0.46f).toInt()
                    val icon = ImageView(ctx)
                    icon.setImageDrawable(entry.icon)
                    box.addView(icon, LinearLayout.LayoutParams(size, size).apply { marginEnd = Ui.dp(ctx, 10f) })
                }
                val label = Ui.text(ctx, if (big) 15f else 12.5f, 600, Ui.LABEL)
                label.text = entry.label
                label.maxLines = 2
                label.ellipsize = TextUtils.TruncateAt.END
                box.addView(label, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                inner.addView(box, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            }
        }

        override fun dispatchDraw(canvas: Canvas) {
            if (lit && width > 0 && height > 0) {
                val glow = Glow.get(width, height, pad - Ui.dpf(context, 2f), radius, Ui.dpf(context, 9f))
                glowPaint.color = Ui.alpha(Ui.accent, 0xE6)
                canvas.drawBitmap(glow, 0f, 0f, glowPaint)
            }
            super.dispatchDraw(canvas)
            if (lit) {
                stroke.color = if (moving) Ui.accent else Ui.WHITE
                val o = pad - strokeW / 2f
                rect.set(o, o, width - o, height - o)
                val r = radius + strokeW / 2f
                canvas.drawRoundRect(rect, r, r, stroke)
            }
        }
    }

    companion object {
        const val PAD_DP = 12f
        const val SCALE = 1.1f
    }
}
