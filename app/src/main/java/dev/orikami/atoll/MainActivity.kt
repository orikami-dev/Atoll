package dev.orikami.atoll

import android.app.Activity
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.KeyEvent
import android.widget.Toast

/**
 * Atoll : l'écran d'accueil de la télé. Un seul écran, sans bibliothèque externe.
 * Une seule permission, Internet, pour la météo : voir [WeatherRepo], seul endroit qui s'en sert.
 */
class MainActivity : Activity(), HomeView.Host {

    private lateinit var store: Store
    private lateinit var model: HomeModel
    private lateinit var home: HomeView
    private lateinit var weather: WeatherRepo
    private lateinit var breeze: BreezeLink
    private var nowPlaying: NowPlaying? = null
    private var resume: ResumeVideo? = null
    private var resumeTicket = 0

    private var apps: List<AppEntry> = emptyList()
    private var loaded = false
    private var loading = false
    private var reloadAgain = false
    private val homeKey = HomeKey()
    private var sourcesSignature: String? = null
    private var movePkg: String? = null
    private var dialog: Dialog? = null

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            reload()
        }
    }

    private val tickReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            home.updateGreeting()
            weather.refresh(force = false)
            renderWeather()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        model = store.load()
        Ui.applyTheme(Themes.byId(store.theme))
        breeze = BreezeLink(this) {
            nowPlaying = it
            renderMedia()
        }
        weather = WeatherRepo(store) { if (!isDestroyed) renderWeather() }
        home = HomeView(this, this, store.weatherCentered)
        setContentView(home)
        renderWeather()
        // L'écran peint déjà son fond : inutile de le peindre une seconde fois dessous.
        window.setBackgroundDrawable(null)
        ResumeStore.onChange = { runOnUiThread { if (!isDestroyed) loadResume() } }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        listen(packageReceiver, filter)
        reload()
    }

    private fun listen(receiver: BroadcastReceiver, filter: IntentFilter) {
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
    }

    override fun onDestroy() {
        ResumeStore.onChange = null
        unregisterReceiver(packageReceiver)
        dialog?.dismiss()
        super.onDestroy()
    }

    override fun onStart() {
        super.onStart()
        breeze.start()
    }

    override fun onStop() {
        homeKey.onStop()
        breeze.stop()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        homeKey.onResume()
        home.updateGreeting()
        weather.refresh(force = false)
        renderWeather()
        listen(tickReceiver, IntentFilter(Intent.ACTION_TIME_TICK))
        if (loaded) {
            renderSources(force = false)
            if (currentFocus == null) home.focusFirst()
        }
    }

    override fun onPause() {
        unregisterReceiver(tickReceiver)
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Touche Accueil pressée alors que l'accueil est déjà affiché : retour en haut.
        if (homeKey.goesToTop() && intent.hasCategory(Intent.CATEGORY_HOME)) goHome()
    }

    @Deprecated("L'accueil ne se quitte pas : Retour ramène en haut de l'écran.")
    override fun onBackPressed() {
        goHome()
    }

    // ---------------------------------------------------------------- données

    private fun reload() {
        if (loading) {
            reloadAgain = true
            return
        }
        loading = true
        Thread {
            val list = try {
                Apps.load(applicationContext)
            } catch (e: RuntimeException) {
                emptyList()
            }
            runOnUiThread {
                loading = false
                if (isDestroyed) return@runOnUiThread
                apps = list
                if (!store.seeded && list.isNotEmpty()) {
                    model.seed(list.map { HomeModel.Item(it.pkg, it.label, it.system) })
                    store.save(model)
                }
                val first = !loaded
                loaded = true
                render(home.focusedEntry()?.pkg)
                loadResume()
                if (first) home.focusFirst()
                if (reloadAgain) {
                    reloadAgain = false
                    reload()
                }
            }
        }.start()
    }

    /** La vidéo à reprendre. Si Cirrus n'est plus installé, elle est oubliée. */
    private fun readResume(): ResumeVideo? {
        val video = ResumeStore.load(applicationContext) ?: return null
        return try {
            packageManager.getPackageInfo(ResumeProvider.PACKAGE, 0)
            video
        } catch (e: PackageManager.NameNotFoundException) {
            ResumeStore.clear(applicationContext)
            null
        }
    }

    private fun loadResume() {
        val ticket = ++resumeTicket
        Thread {
            val video = readResume()
            runOnUiThread {
                // Une lecture plus récente est partie entre-temps : celle-ci est périmée.
                if (isDestroyed || ticket != resumeTicket) return@runOnUiThread
                resume = video
                renderMedia()
            }
        }.start()
    }

    /** Breeze et la vidéo à reprendre se partagent une place : voir [ResumeVideo.takesPlace]. */
    private fun renderMedia() {
        val now = nowPlaying
        val pausedAt = if (now == null) 0L else System.currentTimeMillis() - (SystemClock.elapsedRealtime() - now.updatedAt)
        val video = resume.takeIf { ResumeVideo.takesPlace(it, now != null, now?.playing == true, pausedAt) }
        home.setMedia(if (video == null) now else null, video)
    }

    private fun visibleFavorites() = model.favoritesOf(apps) { it.pkg }

    private fun render(focusPkg: String?) {
        val others = model.othersOf(apps, { it.pkg }, { it.label })
        home.setApps(visibleFavorites(), others, loaded, focusPkg)
        renderSources(force = true)
        movePkg?.let { home.setMoving(it, true) }
    }

    /** Relit les sources de la télé. Leurs noms viennent des réglages de la télé, jamais de l'appli. */
    private fun renderSources(force: Boolean) {
        val sources = try {
            Inputs.load(this)
        } catch (e: RuntimeException) {
            emptyList()
        }
        val signature = sources.joinToString("|") { it.label + ":" + it.connected }
        if (!force && signature == sourcesSignature) return
        sourcesSignature = signature
        home.setSources(sources)
    }

    // ---------------------------------------------------------------- actions

    override fun openApp(entry: AppEntry) = openFirst(listOf(entry.launchIntent()))

    override fun appMenu(entry: AppEntry) = showMenu(entry)

    override fun openSource(source: SourceEntry) = openFirst(source.intents)

    override fun openCustomize() = showOptions()

    override fun openSettings() =
        openFirst(listOf(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)))

    /** Rouvre Breeze, qui joue déjà : il revient au premier plan là où il était. */
    override fun openPlayer() {
        val entry = apps.firstOrNull { it.pkg == BreezeLink.PACKAGE }
        val intent = entry?.launchIntent()
            ?: packageManager.getLeanbackLaunchIntentForPackage(BreezeLink.PACKAGE)
            ?: packageManager.getLaunchIntentForPackage(BreezeLink.PACKAGE)
        openFirst(listOfNotNull(intent))
    }

    override fun togglePlay() = breeze.togglePlay()

    override fun nextTrack() = breeze.next()

    override fun previousTrack() = breeze.previous()

    override fun resumeVideo() {
        val video = resume ?: return
        openFirst(
            listOf(
                Intent(Intent.ACTION_VIEW, Uri.parse(video.link))
                    .setPackage(ResumeProvider.PACKAGE)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            ),
        )
    }

    override fun removeVideo() {
        resumeTicket++
        resume = null
        renderMedia()
        ResumeStore.clear(this)
    }

    override fun openWeather() {
        if (store.city == null) showCitySearch() else showWeather()
    }

    private fun goHome() {
        dialog?.dismiss()
        endMove()
        home.goTop()
    }

    private fun openFirst(intents: List<Intent>) {
        for (intent in intents) {
            try {
                startActivity(intent)
                return
            } catch (e: ActivityNotFoundException) {
                // on essaie le suivant
            } catch (e: SecurityException) {
                // on essaie le suivant
            }
        }
        Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val pkg = movePkg
        if (pkg != null) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (event.action == KeyEvent.ACTION_DOWN) {
                        val delta = if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1
                        val visible = visibleFavorites().map { it.pkg }.toSet()
                        if (model.move(pkg, delta, visible)) {
                            store.save(model)
                            render(pkg)
                        }
                    }
                    return true
                }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
                KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                    if (event.action == KeyEvent.ACTION_UP) endMove()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> endMove()
            }
        } else if (event.keyCode == KeyEvent.KEYCODE_MENU && event.action == KeyEvent.ACTION_UP) {
            val focused = home.focusedEntry()
            if (focused != null) {
                showMenu(focused)
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun startMove(pkg: String) {
        movePkg = pkg
        home.findCard(pkg)?.requestFocus()
        home.setMoving(pkg, true)
    }

    private fun endMove() {
        val pkg = movePkg ?: return
        movePkg = null
        home.setMoving(pkg, false)
    }

    // ---------------------------------------------------------------- menus

    private fun show(d: Dialog) {
        dialog?.dismiss()
        dialog = d
        d.setOnDismissListener { if (dialog === d) dialog = null }
    }

    private fun showMenu(entry: AppEntry) {
        val favorite = model.isFavorite(entry.pkg)
        val menu = MenuDialog(this, entry.label)
        menu.item(getString(R.string.menu_open)) { openApp(entry) }
        menu.item(getString(if (favorite) R.string.menu_fav_remove else R.string.menu_fav_add)) {
            model.toggleFavorite(entry.pkg)
            store.save(model)
            render(entry.pkg)
        }
        if (favorite && visibleFavorites().size > 1) {
            menu.item(getString(R.string.menu_move)) { startMove(entry.pkg) }
        }
        menu.item(getString(R.string.menu_hide)) {
            model.hide(entry.pkg)
            store.save(model)
            render(null)
        }
        menu.item(getString(R.string.menu_info)) {
            openFirst(
                listOf(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", entry.pkg, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                ),
            )
        }
        show(menu.dialog)
        menu.show()
    }

    private fun showOptions() {
        val hiddenApps = apps.filter { model.isHidden(it.pkg) }.sortedBy { it.label.lowercase() }
        val menu = MenuDialog(this, getString(R.string.customize))
        menu.text(getString(R.string.tip_hold))
        menu.item(getString(R.string.opt_theme)) { showThemes() }
        val city = store.city
        menu.item(if (city == null) getString(R.string.opt_weather_none) else getString(R.string.opt_weather, city.name)) {
            openWeather()
        }
        menu.item(getString(if (store.weatherCentered) R.string.opt_weather_center else R.string.opt_weather_clock)) {
            store.weatherCentered = !store.weatherCentered
            rebuildHome()
        }
        if (apps.any { it.pkg == ResumeProvider.PACKAGE }) {
            menu.item(getString(if (store.resumeShown) R.string.opt_resume_on else R.string.opt_resume_off)) {
                store.resumeShown = !store.resumeShown
                if (!store.resumeShown) removeVideo()
                home.focusCustomize()
            }
        }
        menu.item(getString(R.string.opt_hidden, hiddenApps.size)) { showHidden(hiddenApps) }
        menu.item(getString(R.string.opt_reset)) { resetLayout() }
        menu.item(getString(R.string.opt_about)) { showAbout() }
        show(menu.dialog)
        menu.show()
    }

    private fun showThemes() {
        val current = Themes.byId(store.theme)
        val menu = MenuDialog(this, getString(R.string.opt_theme))
        for (theme in Themes.ALL) {
            val mark = if (theme.id == current.id) "   \u2713" else ""
            menu.item(theme.label + mark, sample = Ui.sample(this, theme)) { chooseTheme(theme) }
        }
        show(menu.dialog)
        menu.show()
    }

    /** Change les couleurs : l'écran est reconstruit avec le nouveau thème. */
    private fun chooseTheme(theme: Theme) {
        store.theme = theme.id
        Ui.applyTheme(theme)
        rebuildHome()
    }

    /** Reconstruit l'écran après un changement de thème ou de place de la météo. */
    private fun rebuildHome() {
        endMove()
        home = HomeView(this, this, store.weatherCentered)
        setContentView(home)
        renderWeather()
        renderMedia()
        sourcesSignature = null
        if (loaded) {
            render(null)
            home.focusCustomize()
        }
    }

    private fun showHidden(hiddenApps: List<AppEntry>) {
        if (hiddenApps.isEmpty()) {
            Toast.makeText(this, R.string.no_hidden, Toast.LENGTH_SHORT).show()
            return
        }
        // Chaque ligne cochée reste masquée ; on décoche pour faire réapparaître l'appli.
        val stillHidden = BooleanArray(hiddenApps.size) { true }
        val menu = MenuDialog(this, getString(R.string.opt_hidden, hiddenApps.size))
        hiddenApps.forEachIndexed { i, entry ->
            menu.item(CHECKED + entry.label, keepOpen = true) { row ->
                stillHidden[i] = !stillHidden[i]
                row.text = (if (stillHidden[i]) CHECKED else UNCHECKED) + entry.label
            }
        }
        menu.item(getString(R.string.done)) {
            hiddenApps.forEachIndexed { i, entry -> if (!stillHidden[i]) model.unhide(entry.pkg) }
            store.save(model)
            render(home.focusedEntry()?.pkg)
        }
        show(menu.dialog)
        menu.show()
    }

    private fun resetLayout() {
        endMove()
        model.reset()
        model.seed(apps.map { HomeModel.Item(it.pkg, it.label, it.system) })
        store.save(model)
        render(null)
        home.focusFirst()
    }

    private fun showAbout() {
        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
        val menu = MenuDialog(this, getString(R.string.app_name))
        menu.text(getString(R.string.about_text, version))
        menu.item(getString(android.R.string.ok)) { }
        show(menu.dialog)
        menu.show()
    }

    // ---------------------------------------------------------------- météo

    /** Met la pastille du haut à jour : le temps qu'il fait, ou ce qui manque pour l'afficher. */
    private fun renderWeather() {
        val now = if (store.city == null) null else weather.current()?.now
        val message = when {
            store.city == null -> R.string.wx_choose_city
            weather.failed -> R.string.wx_unavailable
            else -> R.string.wx_loading
        }
        home.setWeather(now, getString(message))
    }

    private fun showWeather() {
        val city = store.city ?: return
        val data = weather.current()
        val menu = MenuDialog(this, city.name, WEATHER_WIDTH_DP)
        if (data != null) {
            menu.view(WeatherPanel.build(this, data))
        } else {
            menu.text(getString(if (weather.failed) R.string.wx_no_connection else R.string.wx_none_yet, city.name))
        }
        menu.item(getString(R.string.wx_refresh)) {
            weather.refresh(force = true)
            renderWeather()
        }
        menu.item(getString(R.string.wx_change_city)) { showCitySearch() }
        menu.item(getString(R.string.wx_remove)) {
            store.city = null
            weather.reset()
            renderWeather()
        }
        menu.text(getString(R.string.wx_credit))
        show(menu.dialog)
        menu.show()
    }

    private fun showCitySearch() {
        val menu = MenuDialog(this, getString(R.string.wx_city_title))
        menu.text(getString(R.string.wx_city_tip))
        var searching = false
        var button: android.widget.TextView? = null
        val search = fun(text: String) {
            val query = CityQuery.of(text)
            if (query.term.length < 2 || searching) return
            searching = true
            button?.setText(R.string.wx_searching)
            val locale = resources.configuration.locales[0]
            weather.search(query, locale.language, locale.country) { cities ->
                searching = false
                if (!isDestroyed && dialog === menu.dialog) showCityResults(cities)
            }
        }
        val field = menu.input(getString(R.string.wx_city_hint), search)
        menu.item(getString(R.string.wx_search), keepOpen = true) { row ->
            button = row
            search(field.text.toString())
        }
        show(menu.dialog)
        menu.show()
    }

    /** [cities] vaut null quand la connexion a échoué. */
    private fun showCityResults(cities: List<City>?) {
        val menu = MenuDialog(this, getString(R.string.wx_results), WEATHER_WIDTH_DP)
        if (cities.isNullOrEmpty()) {
            menu.text(getString(if (cities == null) R.string.wx_no_connection else R.string.wx_no_result))
            menu.item(getString(R.string.wx_retry)) { showCitySearch() }
        } else {
            for (city in cities) {
                val label = SpannableString(if (city.region.isEmpty()) city.name else city.name + "   " + city.region)
                label.setSpan(ForegroundColorSpan(Ui.SECONDARY), city.name.length, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                menu.item(label) {
                    store.city = city
                    weather.reset()
                    weather.refresh(force = true)
                    renderWeather()
                }
            }
        }
        show(menu.dialog)
        menu.show()
    }

    companion object {
        private const val WEATHER_WIDTH_DP = 400f
        private const val CHECKED = "\u2713   "
        private const val UNCHECKED = "\u2013   "
    }
}
