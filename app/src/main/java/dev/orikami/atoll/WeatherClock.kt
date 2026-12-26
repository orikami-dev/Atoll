package dev.orikami.atoll

import android.content.Context
import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock

/** Ce qui montre la météo dans la barre du haut : l'horloge, ou la pastille du milieu. */
interface WeatherSpot {
    fun showWeather(now: WeatherNow)

    /** Pas de température à montrer : ville à choisir, chargement en cours ou météo indisponible. */
    fun showMessage(message: CharSequence)
    fun setLit(on: Boolean, animate: Boolean)
}

/**
 * L'heure et la météo en un seul bloc : le temps qu'il fait et la température devant l'heure,
 * l'état du ciel devant la date. Au repos il est posé sur le fond, sans cadre ; sélectionné, il se
 * remplit de la couleur d'accent, et OK ouvre le détail de la météo.
 */
class WeatherClock(ctx: Context) : LinearLayout(ctx), WeatherSpot {

    private val focusedBg = Ui.shape(Ui.accent, Ui.dpf(ctx, 22f), Ui.dp(ctx, 2f), Ui.WHITE)
    private val icon = ImageView(ctx)
    private val temp = Ui.text(ctx, 22f, 700, Ui.LABEL)
    private val sky = Ui.text(ctx, 13f, 500, Ui.SECONDARY)
    private val time = clock(ctx, "HH:mm", "h:mm", 30f, 700)
    private val date = clock(ctx, "EEEE d MMMM", "EEEE d MMMM", 13f, 500)

    init {
        orientation = VERTICAL
        gravity = Gravity.END or Gravity.CENTER_VERTICAL
        val side = Ui.dp(ctx, PAD_DP)
        val edge = Ui.dp(ctx, 5f)
        setPadding(side, edge, side, edge)
        temp.fontFeatureSettings = "tnum"
        time.fontFeatureSettings = "tnum"

        // Largeurs WRAP_CONTENT explicites : par défaut la colonne donnerait à l'heure la largeur
        // de la date, ce qui coupait son dernier chiffre.
        val top = LinearLayout(ctx)
        top.gravity = Gravity.CENTER_VERTICAL
        val size = Ui.dp(ctx, 26f)
        top.addView(icon, LayoutParams(size, size))
        top.addView(temp, wrap().apply { marginStart = Ui.dp(ctx, 8f) })
        top.addView(time, wrap().apply { marginStart = Ui.dp(ctx, 16f) })
        addView(top, wrap())

        val bottom = LinearLayout(ctx)
        bottom.addView(sky, wrap())
        bottom.addView(date, wrap())
        addView(bottom, wrap().apply { topMargin = Ui.dp(ctx, 3f) })

        isFocusable = true
        isClickable = true
        id = View.generateViewId()
        Ui.plainFocus(this)
        setLit(false, animate = false)
        setOnFocusChangeListener { _, hasFocus -> setLit(hasFocus, animate = true) }
        showMessage(ctx.getString(R.string.weather))
    }

    override fun showWeather(now: WeatherNow) {
        icon.setImageResource(WeatherCodes.icon(now.code, now.isDay))
        temp.text = WeatherText.degrees(now.temp)
        temp.visibility = View.VISIBLE
        showSky(context.getString(WeatherCodes.label(now.code)))
        contentDescription = "${temp.text}, ${context.getString(WeatherCodes.label(now.code))}"
    }

    override fun showMessage(message: CharSequence) {
        icon.setImageResource(R.drawable.ic_wx_partly_day)
        temp.visibility = View.GONE
        showSky(message)
        contentDescription = message
    }

    private fun showSky(text: CharSequence) {
        sky.text = "$text  ·  "
    }

    override fun setLit(on: Boolean, animate: Boolean) {
        background = if (on) focusedBg else null
        val main = if (on) Ui.onAccent else Ui.LABEL
        val second = if (on) Ui.onAccent else Ui.SECONDARY
        icon.imageTintList = ColorStateList.valueOf(if (on) Ui.onAccent else Ui.accent)
        temp.setTextColor(main)
        time.setTextColor(main)
        sky.setTextColor(second)
        date.setTextColor(second)
        val s = if (on) 1.05f else 1f
        if (animate) {
            animate().scaleX(s).scaleY(s).setDuration(110).start()
        } else {
            scaleX = s
            scaleY = s
        }
    }

    private fun wrap() = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)

    companion object {
        /** Marge intérieure du bloc : il dépasse d'autant de la marge de l'écran, pour que l'heure y reste alignée. */
        const val PAD_DP = 16f

        fun clock(ctx: Context, format24: String, format12: String, sp: Float, weight: Int) = TextClock(ctx).apply {
            format24Hour = format24
            format12Hour = format12
            setTextColor(if (weight >= 700) Ui.LABEL else Ui.SECONDARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
            typeface = Ui.font(ctx, weight)
            includeFontPadding = false
            maxLines = 1
        }
    }
}
