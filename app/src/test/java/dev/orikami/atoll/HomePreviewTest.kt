package dev.orikami.atoll

import android.content.ComponentName
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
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

/** Aperçus de l'accueil tel qu'une télé 1080p (960 x 540 dp) l'affiche, sans appareil. */
class HomePreviewTest {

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
            locale = "fr",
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

    private fun grad(a: Long, b: Long): Drawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(a.toInt(), b.toInt()))

    private fun app(pkg: String, label: String, banner: Drawable?, icon: Drawable? = null) =
        AppEntry(pkg, label, false, banner, icon, ComponentName(pkg, "$pkg.Main"), Intent.CATEGORY_LEANBACK_LAUNCHER)

    private val sample = Weather(
        WeatherNow(8.4, 5.6, 78, 2, false, 14.0),
        listOf(
            WeatherDay("2026-12-19", 2, 3.2, 9.4, 20),
            WeatherDay("2026-12-20", 61, 4.1, 8.0, 85),
            WeatherDay("2026-12-21", 3, 2.0, 7.3, 30),
            WeatherDay("2026-12-22", 0, -1.2, 5.8, 5),
        ),
    )

    private fun build(theme: String, centered: Boolean = false): HomeView {
        Ui.applyTheme(Themes.byId(theme))
        val ctx = paparazzi.context
        val breeze = javaClass.classLoader!!.getResourceAsStream("breeze-banner.png").use {
            BitmapDrawable(ctx.resources, BitmapFactory.decodeStream(it))
        }
        val dot = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0xFF7A9DE8.toInt())
        }
        val favs = listOf(
            app("breeze", "Breeze", breeze),
            app("cinema", "Cinéma", grad(0xFFB3363C, 0xFF7A1D26)),
            app("photos", "Photos", grad(0xFF1B6FA8, 0xFF0E2F57)),
            app("arcade", "Arcade", grad(0xFFFF8A00, 0xFFE06A00)),
            app("radio", "Radio", grad(0xFF1B1E2B, 0xFF14161D)),
        )
        val others = listOf(
            app("media", "Multimédia", grad(0xFF1D6F7A, 0xFF12444D)),
            app("web", "Navigateur Internet", grad(0xFF14532D, 0xFF0B3A1F)),
            app("play", "Boutique", grad(0xFFF2F2F2, 0xFFD8D8D8)),
            app("tv", "Regarder TV", grad(0xFFF08A2E, 0xFFD96A12)),
            app("side", "Une appli sans bannière au nom long", null, dot),
            app("a6", "Sixième", null, dot),
            app("a7", "Septième", grad(0xFF5B3FA8, 0xFF2E1F66)),
        )
        val sources = listOf(
            SourceEntry("Télévision", R.drawable.ic_tv, true, emptyList()),
            SourceEntry("HDMI 1 · Console de jeux", R.drawable.ic_hdmi, true, emptyList()),
            SourceEntry("HDMI 2", R.drawable.ic_hdmi, true, emptyList()),
            SourceEntry("HDMI 3", R.drawable.ic_hdmi, false, emptyList()),
            SourceEntry("HDMI 4 · Ordinateur", R.drawable.ic_hdmi, true, emptyList()),
            SourceEntry("Toutes les sources", R.drawable.ic_tune, true, emptyList()),
        )
        val view = HomeView(ctx, host, centered)
        view.setWeather(sample.now, "")
        view.setApps(favs, others, loaded = true, focusPkg = null)
        view.setSources(sources)
        return view
    }

    @Test fun favoriteSelected() {
        val view = build("atoll")
        view.previewLit(favoriteIndex = 0)
        paparazzi.snapshot(view, "accueil-favori")
    }

    @Test fun sourceSelected() {
        val view = build("atoll")
        view.previewLit(sourceIndex = 1)
        paparazzi.snapshot(view, "accueil-source")
    }

    @Test fun gridSelected() {
        val view = build("atoll")
        view.previewLit(gridIndex = 4)
        paparazzi.snapshot(view, "accueil-grille")
    }

    @Test fun weatherCentered() {
        val view = build("atoll", centered = true)
        view.previewLit(favoriteIndex = 0)
        paparazzi.snapshot(view, "meteo-au-milieu")
    }

    @Test fun weatherCenteredSelected() {
        val view = build("atoll", centered = true)
        view.previewLit(weather = true)
        paparazzi.snapshot(view, "meteo-au-milieu-choisie")
    }

    @Test fun weatherByClockSelected() {
        val view = build("atoll")
        view.previewLit(weather = true)
        paparazzi.snapshot(view, "meteo-horloge-choisie")
    }

    @Test fun weatherPanel() {
        Ui.applyTheme(Themes.byId("atoll"))
        val ctx = paparazzi.context
        val menu = MenuDialog(ctx, "Paris", 400f)
        menu.view(WeatherPanel.build(ctx, sample))
        menu.item("Actualiser") { }
        menu.item("Changer de ville") { }
        menu.item("Retirer la météo") { }
        menu.text("Données météo : Open-Meteo.com (CC BY 4.0).")
        menu.previewFirstLit()
        val box = android.widget.FrameLayout(ctx)
        box.setBackgroundColor(0xFF030305.toInt())
        box.addView(
            menu.panel,
            android.widget.FrameLayout.LayoutParams(Ui.dp(ctx, 400f), android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.CENTER),
        )
        paparazzi.snapshot(box, "meteo-detail")
    }

    private fun playing(title: String, art: Boolean, playing: Boolean) = NowPlaying(
        title, "Kuro & Mei", if (art) android.graphics.Bitmap.createBitmap(120, 120, android.graphics.Bitmap.Config.ARGB_8888).apply {
            grad(0xFFFF8A5C, 0xFF7A2BD6).run {
                setBounds(0, 0, 120, 120)
                draw(android.graphics.Canvas(this@apply))
            }
        } else null,
        playing, 84_000, 210_000, 0, 0f,
    )

    @Test fun miniPlayer() {
        val view = build("atoll")
        view.setMedia(playing("Marée haute", art = true, playing = true), null)
        view.previewLit(favoriteIndex = 0)
        paparazzi.snapshot(view, "mini-lecteur")
    }

    @Test fun miniPlayerSelected() {
        val view = build("atoll")
        view.setMedia(playing("Un titre vraiment très long pour voir s'il s'abrège proprement avant les trois boutons du lecteur", art = false, playing = false), null)
        view.previewLit(media = true)
        paparazzi.snapshot(view, "mini-lecteur-choisi")
    }

    private fun video(minutes: Long, art: Boolean) = ResumeVideo(
        "abcdefghijk", "Une nuit dans le plus vieux phare de Bretagne", "Escales lointaines", 34 * 60_000, (34 + minutes) * 60_000, 1,
        if (art) android.graphics.Bitmap.createBitmap(320, 180, android.graphics.Bitmap.Config.ARGB_8888).apply {
            grad(0xFF1E6C8C, 0xFFF2A65A).run {
                setBounds(0, 0, 320, 180)
                draw(android.graphics.Canvas(this@apply))
            }
        } else null,
    )

    @Test fun resumeVideo() {
        val view = build("atoll")
        view.setMedia(null, video(12, art = true))
        view.previewLit(favoriteIndex = 0)
        paparazzi.snapshot(view, "reprise")
    }

    @Test fun resumeVideoSelected() {
        val view = build("atoll")
        view.setMedia(playing("Marée haute", art = true, playing = true), null)
        view.setMedia(null, video(65, art = false))
        view.previewLit(media = true)
        paparazzi.snapshot(view, "reprise-choisie")
    }

    @Test fun cityResults() {
        Ui.applyTheme(Themes.byId("atoll"))
        val ctx = paparazzi.context
        val menu = MenuDialog(ctx, "Choisir la ville", 400f)
        for (name in listOf("Carnac", "Plouharnel")) {
            val label = android.text.SpannableString("$name   56340 · Bretagne, France")
            label.setSpan(android.text.style.ForegroundColorSpan(Ui.SECONDARY), name.length, label.length, 0)
            menu.item(label) { }
        }
        val search = MenuDialog(ctx, "Ville pour la météo")
        search.text(ctx.getString(R.string.wx_city_tip))
        search.input(ctx.getString(R.string.wx_city_hint)) { }
        search.item("Chercher") { }
        val box = android.widget.LinearLayout(ctx)
        box.gravity = android.view.Gravity.CENTER
        box.setBackgroundColor(0xFF030305.toInt())
        for ((panel, w) in listOf(search.panel to 340f, menu.panel to 400f)) {
            box.addView(panel, android.widget.LinearLayout.LayoutParams(Ui.dp(ctx, w), -2).apply { setMargins(20, 0, 20, 0) })
        }
        paparazzi.snapshot(box, "ville")
    }

    @Test fun menu() {
        Ui.applyTheme(Themes.byId("atoll"))
        val ctx = paparazzi.context
        val menu = MenuDialog(ctx, "Personnaliser")
        menu.text("Maintenez OK sur une appli pour la mettre en favori, la déplacer ou la masquer.")
        menu.item("Thème") { }
        menu.item("Météo : Paris") { }
        menu.item("Place de la météo : près de l'heure") { }
        menu.item("Applis masquées (4)") { }
        menu.item("Remettre la disposition d'origine") { }
        menu.item("À propos") { }
        menu.previewFirstLit()
        val box = android.widget.FrameLayout(ctx)
        box.setBackgroundColor(0xFF030305.toInt())
        box.addView(
            menu.panel,
            android.widget.FrameLayout.LayoutParams(
                Ui.dp(ctx, MenuDialog.WIDTH_DP),
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.Gravity.CENTER,
            ),
        )
        paparazzi.snapshot(box, "menu")
    }

    @Test fun breezeTheme() {
        val view = build("breeze")
        view.previewLit(favoriteIndex = 1)
        paparazzi.snapshot(view, "accueil-theme-breeze")
    }

    @Test fun allThemes() {
        for (theme in Themes.ALL) {
            val view = build(theme.id)
            view.setMedia(playing("Marée haute", art = true, playing = true), null)
            view.previewLit(favoriteIndex = 1)
            paparazzi.snapshot(view, "theme-" + theme.id)
        }
    }

    @Test fun themeMenu() {
        Ui.applyTheme(Themes.byId("ocean"))
        val ctx = paparazzi.context
        val menu = MenuDialog(ctx, "Thème")
        for (theme in Themes.ALL) menu.item(theme.label + if (theme.id == "ocean") "   \u2713" else "", sample = Ui.sample(ctx, theme)) { }
        menu.previewFirstLit()
        val box = android.widget.FrameLayout(ctx)
        box.background = Backdrop(Ui.theme)
        box.addView(
            menu.panel,
            android.widget.FrameLayout.LayoutParams(Ui.dp(ctx, MenuDialog.WIDTH_DP), android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.CENTER),
        )
        paparazzi.snapshot(box, "menu-themes")
    }
}
