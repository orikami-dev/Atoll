package dev.orikami.atoll

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.widget.TextView

/** Jetons visuels de l'interface commune : couleurs, police Inter, formes arrondies. */
object Ui {
    const val LABEL = 0xFFF5F6FA.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()

    /** Le thème choisi. Les vues lisent ses couleurs en se construisant : en changer les reconstruit. */
    var theme: Theme = Themes.DEFAULT
        private set

    val BG: Int get() = theme.bg
    val CARD: Int get() = theme.card
    val FILL: Int get() = theme.fill
    val SECONDARY: Int get() = theme.secondary
    val SEPARATOR: Int get() = theme.separator
    val accent: Int get() = theme.accent

    /** Couleur du texte posé sur l'accent. */
    var onAccent: Int = WHITE
        private set

    fun applyTheme(theme: Theme) {
        this.theme = theme
        onAccent = if (Themes.isLight(theme.accent)) theme.bg else WHITE
    }

    fun dp(ctx: Context, v: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.resources.displayMetrics).toInt()

    fun dpf(ctx: Context, v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.resources.displayMetrics)

    fun alpha(color: Int, a: Int): Int = (color and 0x00FFFFFF) or (a shl 24)

    private val fonts = HashMap<Int, Typeface>()

    /** Inter à la graisse voulue (400 à 800). Police du système si Inter ne peut pas être chargée. */
    fun font(ctx: Context, weight: Int): Typeface {
        fonts[weight]?.let { return it }
        var tf: Typeface? = null
        if (Build.VERSION.SDK_INT >= 26) {
            tf = try {
                Typeface.Builder(ctx.assets, "inter.ttf")
                    .setFontVariationSettings("'wght' $weight")
                    .setWeight(weight)
                    .build()
            } catch (e: RuntimeException) {
                null
            }
        }
        val result = tf ?: Typeface.create(
            if (weight >= 500) "sans-serif-medium" else "sans-serif",
            if (weight >= 700) Typeface.BOLD else Typeface.NORMAL,
        )
        fonts[weight] = result
        return result
    }

    fun text(ctx: Context, sp: Float, weight: Int, color: Int): TextView = TextView(ctx).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(color)
        typeface = font(ctx, weight)
        includeFontPadding = false
        maxLines = 1
    }

    /** Titre de la charte : plus il est grand, plus ses lettres se resserrent. [tight] est en points, comme dans la charte. */
    fun title(ctx: Context, sp: Float, weight: Int, tight: Float): TextView =
        text(ctx, sp, weight, LABEL).apply { letterSpacing = -tight / sp }

    /** Pas de surbrillance système : chaque élément dessine lui-même son état sélectionné. */
    fun plainFocus(view: android.view.View) {
        if (Build.VERSION.SDK_INT >= 26) view.defaultFocusHighlightEnabled = false
    }

    fun shape(color: Int, radius: Float, strokeW: Int = 0, strokeColor: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            cornerRadius = radius
            setColor(color)
            if (strokeW > 0) setStroke(strokeW, strokeColor)
        }

    /** Échantillon d'un thème : ses deux lumières sur sa nuit, cerclées de blanc pour rester lisible une fois choisi. */
    fun sample(ctx: Context, theme: Theme): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(theme.second, theme.accent)).apply {
            cornerRadius = dpf(ctx, 9f)
            setStroke(dp(ctx, 1.5f), alpha(WHITE, 0xB0))
        }
}
