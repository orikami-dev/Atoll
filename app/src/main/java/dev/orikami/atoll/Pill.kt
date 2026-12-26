package dev.orikami.atoll

import android.content.Context
import android.content.res.ColorStateList
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.TextView

/**
 * Pastille d'une source : nom de la prise en clair, nom donné à l'appareil en gris.
 * Sélectionnée : remplie de la couleur d'accent, avec un liseré blanc.
 */
class Pill(ctx: Context, primary: String, secondary: String?, iconRes: Int) : TextView(ctx) {

    private val radius = Ui.dpf(ctx, HEIGHT_DP / 2f)
    private val normalBg = Ui.shape(Ui.CARD, radius, Ui.dp(ctx, 1f), Ui.SEPARATOR)
    private val focusedBg = Ui.shape(Ui.accent, radius, Ui.dp(ctx, 2f), Ui.WHITE)
    private val normalText: CharSequence
    private val focusedText: CharSequence

    init {
        val full = if (secondary == null) primary else "$primary   $secondary"
        normalText = SpannableString(full).apply {
            if (secondary != null) {
                setSpan(ForegroundColorSpan(Ui.SECONDARY), primary.length, full.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        focusedText = full
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = Ui.font(ctx, 600)
        includeFontPadding = false
        gravity = Gravity.CENTER_VERTICAL
        maxLines = 1
        val side = Ui.dp(ctx, 20f)
        setPadding(side, 0, side, 0)
        if (iconRes != 0) {
            val size = Ui.dp(ctx, 20f)
            val icon = ctx.getDrawable(iconRes)?.mutate()?.apply { setBounds(0, 0, size, size) }
            setCompoundDrawablesRelative(icon, null, null, null)
            compoundDrawablePadding = Ui.dp(ctx, 10f)
        }
        isFocusable = true
        isClickable = true
        id = View.generateViewId()
        Ui.plainFocus(this)
        setLit(false, animate = false)
        setOnFocusChangeListener { _, hasFocus -> setLit(hasFocus, animate = true) }
    }

    fun setLit(on: Boolean, animate: Boolean) {
        background = if (on) focusedBg else normalBg
        text = if (on) focusedText else normalText
        val color = if (on) Ui.onAccent else Ui.LABEL
        setTextColor(color)
        compoundDrawableTintList = ColorStateList.valueOf(if (on) color else Ui.accent)
        val s = if (on) 1.05f else 1f
        if (animate) {
            animate().scaleX(s).scaleY(s).setDuration(110).start()
        } else {
            scaleX = s
            scaleY = s
        }
    }

    companion object {
        const val HEIGHT_DP = 44f
    }
}
