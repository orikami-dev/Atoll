package dev.orikami.atoll

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ImageView
import android.widget.LinearLayout
import java.text.SimpleDateFormat
import java.util.Locale

/** Le détail de la météo, affiché dans le menu ouvert par la pastille. */
object WeatherPanel {

    fun build(ctx: Context, weather: Weather): View {
        val column = LinearLayout(ctx)
        column.orientation = LinearLayout.VERTICAL
        val side = Ui.dp(ctx, 6f)
        column.setPadding(side, 0, side, Ui.dp(ctx, 14f))

        val now = weather.now
        val top = LinearLayout(ctx)
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(icon(ctx, WeatherCodes.icon(now.code, now.isDay), 46f, Ui.accent))
        val big = Ui.text(ctx, 50f, 700, Ui.LABEL)
        big.text = WeatherText.degrees(now.temp)
        big.fontFeatureSettings = "tnum"
        top.addView(big, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginStart = Ui.dp(ctx, 14f) })
        val words = LinearLayout(ctx)
        words.orientation = LinearLayout.VERTICAL
        val sky = Ui.text(ctx, 17f, 600, Ui.LABEL)
        sky.setText(WeatherCodes.label(now.code))
        val feels = Ui.text(ctx, 13.5f, 400, Ui.SECONDARY)
        feels.text = ctx.getString(R.string.wx_feels, WeatherText.degrees(now.feels))
        // Largeur WRAP_CONTENT explicite : sinon la colonne donne au ciel la largeur du ressenti et le coupe.
        words.addView(sky, wrap())
        words.addView(feels, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = Ui.dp(ctx, 5f) })
        top.addView(words, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginStart = Ui.dp(ctx, 16f) })
        column.addView(top)

        val today = weather.days.firstOrNull()
        val stats = box(ctx)
        if (today != null) {
            stats.addView(stat(ctx, R.string.wx_min, WeatherText.degrees(today.min)), cell())
            stats.addView(stat(ctx, R.string.wx_max, WeatherText.degrees(today.max)), cell())
        }
        stats.addView(stat(ctx, R.string.wx_wind, WeatherText.wind(now.wind)), cell())
        if (now.humidity >= 0) stats.addView(stat(ctx, R.string.wx_humidity, WeatherText.percent(now.humidity)), cell())
        column.addView(stats, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = Ui.dp(ctx, 16f) })

        val next = weather.days.drop(1).take(3)
        if (next.isNotEmpty()) {
            val days = box(ctx)
            for (day in next) days.addView(dayCell(ctx, day), cell())
            column.addView(days, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = Ui.dp(ctx, 10f) })
        }
        return column
    }

    private fun box(ctx: Context) = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        background = Ui.shape(Ui.FILL, Ui.dpf(ctx, 18f))
        setPadding(Ui.dp(ctx, 6f), Ui.dp(ctx, 12f), Ui.dp(ctx, 6f), Ui.dp(ctx, 12f))
    }

    private fun wrap() = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)

    private fun cell() = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)

    private fun icon(ctx: Context, res: Int, sizeDp: Float, color: Int) = ImageView(ctx).apply {
        setImageResource(res)
        imageTintList = ColorStateList.valueOf(color)
        val size = Ui.dp(ctx, sizeDp)
        layoutParams = LinearLayout.LayoutParams(size, size)
    }

    private fun stat(ctx: Context, labelRes: Int, value: String) = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        val label = Ui.text(ctx, 13f, 500, Ui.SECONDARY)
        label.setText(labelRes)
        val number = Ui.text(ctx, 16f, 700, Ui.LABEL)
        number.text = value
        addView(label, wrap())
        addView(number, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = Ui.dp(ctx, 5f) })
    }

    private fun dayCell(ctx: Context, day: WeatherDay) = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        val name = Ui.text(ctx, 13f, 600, Ui.LABEL)
        name.text = dayName(ctx, day.date)
        val temps = Ui.text(ctx, 14f, 700, Ui.LABEL)
        temps.text = WeatherText.degrees(day.min) + "  " + WeatherText.degrees(day.max)
        val rain = Ui.text(ctx, 13f, 500, Ui.SECONDARY)
        rain.text = ctx.getString(R.string.wx_rain_chance, WeatherText.percent(day.rain))
        addView(name, wrap())
        addView(icon(ctx, WeatherCodes.icon(day.code, true), 26f, Ui.LABEL).apply {
            (layoutParams as LinearLayout.LayoutParams).setMargins(0, Ui.dp(ctx, 7f), 0, Ui.dp(ctx, 6f))
        })
        addView(temps, wrap())
        addView(rain, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = Ui.dp(ctx, 4f) })
    }

    /** « dimanche » à partir de « 2026-12-20 », dans la langue de la télé. */
    private fun dayName(ctx: Context, isoDate: String): String {
        val locale: Locale = ctx.resources.configuration.locales[0]
        return try {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate) ?: return isoDate
            SimpleDateFormat("EEEE", locale).format(date)
        } catch (e: java.text.ParseException) {
            isoDate
        }
    }
}
