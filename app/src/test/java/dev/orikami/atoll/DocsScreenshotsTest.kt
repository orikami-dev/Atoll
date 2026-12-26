package dev.orikami.atoll

import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextClock
import android.widget.TextView
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.Keyboard
import com.android.resources.KeyboardState
import com.android.resources.Navigation
import com.android.resources.ScreenOrientation
import com.android.resources.ScreenRatio
import com.android.resources.ScreenSize
import com.android.resources.TouchScreen
import org.junit.Rule
import org.junit.Test

/** Les images de la présentation (docs/screenshots), en anglais, avec des applis inventées. */
class DocsScreenshotsTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenHeight = 1080,
            screenWidth = 1920,
            xdpi = 320,
            ydpi = 320,
            orientation = ScreenOrientation.LANDSCAPE,
            density = Density.XHIGH,
            ratio = ScreenRatio.LONG,
            size = ScreenSize.XLARGE,
            keyboard = Keyboard.NOKEY,
            touchScreen = TouchScreen.NOTOUCH,
            keyboardState = KeyboardState.HIDDEN,
            softButtons = false,
            navigation = Navigation.DPAD,
            locale = "en",
        ),
        theme = "android:Theme.DeviceDefault.NoActionBar",
        showSystemUi = false,
    )

    private val host = object : HomeView.Host {
        override fun openApp(entry: AppEntry) = Unit
        override fun appMenu(entry: AppEntry) = Unit
        override fun openSource(source: SourceEntry) = Unit
        override fun openWeather() = Unit
        override fun openCustomize() = Unit
        override fun openSettings() = Unit
        override fun openPlayer() = Unit
        override fun togglePlay() = Unit
        override fun nextTrack() = Unit
        override fun previousTrack() = Unit
        override fun resumeVideo() = Unit
        override fun removeVideo() = Unit
    }

    private fun draw(w: Int, h: Int, block: Canvas.(Paint) -> Unit): Bitmap =
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { Canvas(it).block(Paint(Paint.ANTI_ALIAS_FLAG)) }

    private fun gradient(w: Float, h: Float, a: Long, b: Long) =
        LinearGradient(0f, 0f, w, h, a.toInt(), b.toInt(), Shader.TileMode.CLAMP)

    /** Bannière d'une appli inventée : son nom sur un dégradé. */
    private fun app(name: String, a: Long, b: Long): AppEntry {
        val banner = draw(640, 360) { paint ->
            paint.shader = gradient(640f, 360f, a, b)
            drawRect(0f, 0f, 640f, 360f, paint)
            paint.shader = null
            paint.color = Ui.WHITE
            paint.typeface = Ui.font(paparazzi.context, 700)
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 84f
            drawText(name, 320f, 180f - (paint.ascent() + paint.descent()) / 2, paint)
        }
        return entry(name, BitmapDrawable(paparazzi.context.resources, banner))
    }

    private fun entry(name: String, banner: Drawable) =
        AppEntry(name, name, false, banner, null, ComponentName(name, "$name.Main"), Intent.CATEGORY_LEANBACK_LAUNCHER)

    private val sample = Weather(
        WeatherNow(18.4, 17.6, 58, 2, true, 14.0),
        listOf(
            WeatherDay("2026-06-05", 2, 11.2, 19.4, 10),
            WeatherDay("2026-06-06", 0, 12.1, 22.0, 5),
            WeatherDay("2026-06-07", 3, 13.0, 20.3, 30),
            WeatherDay("2026-06-08", 61, 12.2, 17.8, 80),
        ),
    )

    private fun home(theme: String): HomeView {
        Ui.applyTheme(Themes.byId(theme))
        val ctx = paparazzi.context
        val breeze = javaClass.classLoader!!.getResourceAsStream("breeze-banner.png").use {
            BitmapDrawable(ctx.resources, BitmapFactory.decodeStream(it))
        }
        val favorites = listOf(
            entry("Breeze", breeze),
            app("Cinema", 0xFF24507A, 0xFF101F3D),
            app("Photos", 0xFFE39A3B, 0xFFB4492F),
            app("Arcade", 0xFF6A48C9, 0xFF2C1C66),
            app("Radio", 0xFF1F8A78, 0xFF0C3F3C),
        )
        val others = listOf(
            app("Files", 0xFF3C5A74, 0xFF1D2D3C),
            app("Browser", 0xFF2C7D4F, 0xFF12402A),
            app("Cooking", 0xFFC9583E, 0xFF6E2430),
            app("Travel", 0xFF2D8FB8, 0xFF144A6B),
            app("Museum", 0xFF8A6B4A, 0xFF40301F),
            app("Fitness", 0xFFB23A6B, 0xFF571A3C),
        )
        val sources = listOf(
            SourceEntry("Television", R.drawable.ic_tv, true, emptyList()),
            SourceEntry("HDMI 1 · Game console", R.drawable.ic_hdmi, true, emptyList()),
            SourceEntry("HDMI 2 · Computer", R.drawable.ic_hdmi, true, emptyList()),
            SourceEntry("HDMI 3", R.drawable.ic_hdmi, false, emptyList()),
        )
        val view = HomeView(ctx, host, false)
        view.setWeather(sample.now, "")
        view.setApps(favorites, others, loaded = true, focusPkg = null)
        view.setSources(sources)
        setClock(view)
        return view
    }

    /** L'heure des aperçus est figée et la salutation suit celle de la machine : on les accorde. */
    private fun setClock(view: View) {
        val greetings = listOf(R.string.greet_morning, R.string.greet_afternoon, R.string.greet_evening, R.string.greet_night)
        if (view is TextView && greetings.any { view.text == view.context.getString(it) }) view.setText(R.string.greet_evening)
        if (view is ViewGroup) for (i in 0 until view.childCount) setClock(view.getChildAt(i))
        if (view is TextClock) {
            val text = if (view.format24Hour.toString() == "HH:mm") "'19:24'" else "'Friday, June 5'"
            view.format24Hour = text
            view.format12Hour = text
        }
    }

    private val cover: Bitmap by lazy {
        draw(240, 240) { paint ->
            paint.shader = gradient(240f, 240f, 0xFFFF8A5C, 0xFF6A2BC6)
            drawRect(0f, 0f, 240f, 240f, paint)
            paint.shader = RadialGradient(120f, 150f, 78f, 0xFFFFE2B0.toInt(), 0x00FFE2B0, Shader.TileMode.CLAMP)
            drawCircle(120f, 150f, 78f, paint)
        }
    }

    private val song get() = NowPlaying("High Tide", "Kuro & Mei", cover, true, 84_000, 210_000, 0, 0f)

    @Test fun home() {
        val view = home("atoll")
        view.previewLit(favoriteIndex = 0)
        paparazzi.snapshot(view, "home")
    }

    @Test fun player() {
        val view = home("atoll")
        view.setMedia(song, null)
        view.previewLit(media = true)
        paparazzi.snapshot(view, "player")
    }

    @Test fun themes() {
        for (theme in listOf("sunset", "dusk", "meadow", "blossom")) {
            val view = home(theme)
            view.previewLit(favoriteIndex = 1)
            paparazzi.snapshot(view, "theme-$theme")
        }
    }

    @Test fun weather() {
        val view = home("atoll")
        val ctx = paparazzi.context
        val menu = MenuDialog(ctx, "Lagoon Bay", 400f)
        menu.view(WeatherPanel.build(ctx, sample))
        menu.item(ctx.getString(R.string.wx_refresh)) { }
        menu.item(ctx.getString(R.string.wx_change_city)) { }
        menu.item(ctx.getString(R.string.wx_remove)) { }
        menu.text(ctx.getString(R.string.wx_credit))
        menu.previewFirstLit()
        val box = FrameLayout(ctx)
        box.addView(view, FrameLayout.LayoutParams(-1, -1))
        box.addView(View(ctx).apply { setBackgroundColor(0xB0000000.toInt()) }, FrameLayout.LayoutParams(-1, -1))
        box.addView(menu.panel, FrameLayout.LayoutParams(Ui.dp(ctx, 400f), -2, android.view.Gravity.CENTER))
        paparazzi.snapshot(box, "weather")
    }
}
