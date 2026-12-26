package dev.orikami.atoll

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout

/**
 * La pastille du haut de l'écran : icône du temps, température, état du ciel.
 * Sélectionnée, elle se remplit de la couleur d'accent ; OK ouvre le détail.
 */
class WeatherPill(ctx: Context) : LinearLayout(ctx) {

    private val radius = Ui.dpf(ctx, HEIGHT_DP / 2f)
    private val normalBg = Ui.shape(Ui.alpha(Ui.CARD, 0xFA), radius, Ui.dp(ctx, 1f), Ui.SEPARATOR)
    private val focusedBg = Ui.shape(Ui.accent, radius, Ui.dp(ctx, 2f), Ui.WHITE)
    private val icon = ImageView(ctx)
    private val temp = Ui.text(ctx, 19f, 700, Ui.LABEL)
    private val sky = Ui.text(ctx, 14f, 500, Ui.SECONDARY)
    private var lit = false

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(Ui.dp(ctx, 16f), 0, Ui.dp(ctx, 20f), 0)
        val size = Ui.dp(ctx, 24f)
        addView(icon, LayoutParams(size, size))
        temp.fontFeatureSettings = "tnum"
        addView(temp, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = Ui.dp(ctx, 10f) })
        addView(sky, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = Ui.dp(ctx, 10f) })
        isFocusable = true
        isClickable = true
        id = View.generateViewId()
        Ui.plainFocus(this)
        setLit(false, animate = false)
        setOnFocusChangeListener { _, hasFocus -> setLit(hasFocus, animate = true) }
        showMessage(ctx.getString(R.string.weather))
    }

    fun showWeather(now: WeatherNow) {
        icon.setImageResource(WeatherCodes.icon(now.code, now.isDay))
        temp.text = WeatherText.degrees(now.temp)
        temp.visibility = View.VISIBLE
        sky.setText(WeatherCodes.label(now.code))
        contentDescription = "${temp.text}, ${sky.text}"
    }

    /** Pas de température à montrer : ville à choisir, chargement en cours ou météo indisponible. */
    fun showMessage(message: CharSequence) {
        icon.setImageResource(R.drawable.ic_wx_partly_day)
        temp.visibility = View.GONE
        sky.text = message
        contentDescription = message
    }

    fun setLit(on: Boolean, animate: Boolean) {
        lit = on
        background = if (on) focusedBg else normalBg
        val main = if (on) Ui.onAccent else Ui.LABEL
        icon.imageTintList = ColorStateList.valueOf(if (on) Ui.onAccent else Ui.accent)
        temp.setTextColor(main)
        sky.setTextColor(if (on) Ui.onAccent else Ui.SECONDARY)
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
