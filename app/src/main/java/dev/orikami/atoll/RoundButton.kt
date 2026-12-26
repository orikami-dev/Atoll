package dev.orikami.atoll

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView

/** Petit bouton rond du haut de l'écran (Personnaliser, Réglages) et du mini lecteur. */
class RoundButton(ctx: Context, iconRes: Int, labelRes: Int) : FrameLayout(ctx) {

    private val radius = Ui.dpf(ctx, SIZE_DP / 2f)
    private val normalBg = Ui.shape(Ui.alpha(Ui.CARD, 0xFA), radius, Ui.dp(ctx, 1f), Ui.SEPARATOR)
    private val focusedBg = Ui.shape(Ui.accent, radius, Ui.dp(ctx, 2f), Ui.WHITE)
    private val icon = ImageView(ctx)
    private var shownIcon = iconRes

    init {
        icon.setImageResource(iconRes)
        val size = Ui.dp(ctx, 20f)
        addView(icon, LayoutParams(size, size, Gravity.CENTER))
        contentDescription = ctx.getString(labelRes)
        isFocusable = true
        isClickable = true
        id = View.generateViewId()
        Ui.plainFocus(this)
        setLit(false, animate = false)
        setOnFocusChangeListener { _, hasFocus -> setLit(hasFocus, animate = true) }
    }

    fun setIcon(iconRes: Int, labelRes: Int) {
        if (iconRes == shownIcon) return
        shownIcon = iconRes
        icon.setImageResource(iconRes)
        contentDescription = context.getString(labelRes)
    }

    fun setLit(on: Boolean, animate: Boolean) {
        background = if (on) focusedBg else normalBg
        icon.imageTintList = ColorStateList.valueOf(if (on) Ui.onAccent else Ui.accent)
        val s = if (on) 1.08f else 1f
        if (animate) {
            animate().scaleX(s).scaleY(s).setDuration(110).start()
        } else {
            scaleX = s
            scaleY = s
        }
    }

    companion object {
        const val SIZE_DP = 44f
    }
}
