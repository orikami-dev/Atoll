package dev.orikami.atoll

import android.content.Context
import android.graphics.Rect
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView
import java.util.Calendar
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * L'écran d'accueil : en haut la salutation, la pastille météo, deux boutons ronds et l'heure ;
 * dessous le mini lecteur quand Breeze joue ou la vidéo à reprendre dans Cirrus, puis les favoris,
 * les sources et toutes les applis.
 * Construit en code, sans bibliothèque. Ne connaît ni les réglages ni le système : il affiche ce
 * qu'on lui donne et prévient [Host] des choix faits à la télécommande.
 */
class HomeView(
    ctx: Context,
    private val host: Host,
    /** Pastille météo au milieu du haut de l'écran, ou sinon à côté de l'heure. */
    private val weatherCentered: Boolean = false,
) : FrameLayout(ctx) {

    interface Host : MiniPlayer.Host, ResumeRow.Host {
        fun openApp(entry: AppEntry)
        fun appMenu(entry: AppEntry)
        fun openSource(source: SourceEntry)
        fun openWeather()
        fun openCustomize()
        fun openSettings()
    }

    private fun dp(v: Float) = Ui.dp(context, v)

    private val start = dp(START_DP)
    private val end = dp(END_DP)
    private val cardPad = dp(AppCard.PAD_DP)
    private val gridCardW: Float
    private val gridCardH: Float

    private val scroll = ScrollView(ctx)
    private val greeting = Ui.text(ctx, 34f, 700, Ui.LABEL)
    private val weatherPill = WeatherPill(ctx)
    private val customizeButton = RoundButton(ctx, R.drawable.ic_palette, R.string.customize)
    private val settingsButton = RoundButton(ctx, R.drawable.ic_settings, R.string.settings)
    private val player = MiniPlayer(ctx, host)
    private val resume = ResumeRow(ctx, host)

    /** Le mini lecteur ou la reprise vidéo, jamais les deux ; null quand il n'y a rien à montrer. */
    private var mediaRow: MediaRow? = null
    private val headerItems: List<View> =
        if (weatherCentered) listOf(weatherPill, customizeButton, settingsButton)
        else listOf(customizeButton, settingsButton, weatherPill)
    private val favRow = row(start - cardPad, end - cardPad, 0, 0)
    private val favScroll = hScroll(favRow)
    private val favEmpty = Ui.text(ctx, 14f, 400, Ui.SECONDARY)
    private val srcTitle = title(R.string.sources)
    private val srcRow = row(start, end, dp(12f), dp(10f))
    private val srcScroll = hScroll(srcRow)
    private val appsTitle = title(R.string.apps)
    private val grid = LinearLayout(ctx)
    private val moveHint = Ui.text(ctx, 13f, 600, Ui.LABEL)
    private var lastContent: View? = null

    /** La hauteur où la page va s'arrêter, connue avant que le défilement ne commence. */
    private var pageGoal = 0

    init {
        // L'accueil est toujours affiché en paysage : la largeur est le grand côté de l'écran.
        val metrics = resources.displayMetrics
        val screenDp = maxOf(metrics.widthPixels, metrics.heightPixels) / metrics.density
        background = Backdrop(Ui.theme)
        gridCardW = floor((screenDp - START_DP - END_DP - GRID_GAP_DP * (COLUMNS - 1)) / COLUMNS)
        gridCardH = (gridCardW * 9f / 16f).roundToInt().toFloat()

        scroll.isVerticalScrollBarEnabled = false
        scroll.overScrollMode = View.OVER_SCROLL_NEVER
        scroll.isFocusable = false
        scroll.clipChildren = false
        scroll.clipToPadding = false
        scroll.isFillViewport = true

        val content = LinearLayout(ctx)
        content.orientation = LinearLayout.VERTICAL
        content.clipChildren = false
        content.clipToPadding = false
        content.setPadding(0, dp(20f), 0, dp(36f))

        content.addView(header(), LinearLayout.LayoutParams(MATCH_PARENT, dp(60f)).apply {
            setMargins(start, 0, end, dp(4f))
        })

        for (row in listOf(player, resume)) {
            row.visibility = View.GONE
            content.addView(row, LinearLayout.LayoutParams(MATCH_PARENT, dp(MediaRow.HEIGHT_DP)).apply {
                setMargins(start, dp(8f), end, dp(6f))
            })
            for (item in row.items) item.nextFocusUpId = weatherPill.id
        }

        content.addView(title(R.string.favorites), titleParams(dp(12f)))
        content.addView(favScroll, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        favEmpty.setText(R.string.empty_favorites)
        favEmpty.visibility = View.GONE
        content.addView(favEmpty, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
            setMargins(start, dp(12f), end, dp(16f))
        })

        content.addView(srcTitle, titleParams(dp(8f)))
        content.addView(srcScroll, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        content.addView(appsTitle, titleParams(dp(12f)))
        grid.orientation = LinearLayout.VERTICAL
        grid.clipChildren = false
        grid.clipToPadding = false
        content.addView(grid, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        scroll.addView(content, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        addView(scroll, LayoutParams(MATCH_PARENT, MATCH_PARENT))

        moveHint.setText(R.string.hint_move)
        moveHint.gravity = Gravity.CENTER
        moveHint.background = Ui.shape(Ui.CARD, Ui.dpf(ctx, 20f), dp(1.5f), Ui.accent)
        moveHint.setPadding(dp(20f), 0, dp(20f), 0)
        moveHint.visibility = View.GONE
        addView(moveHint, LayoutParams(WRAP_CONTENT, dp(40f), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = dp(24f)
        })

        updateGreeting()
    }

    private val focusListener = android.view.ViewTreeObserver.OnGlobalFocusChangeListener { _, newFocus -> onFocusMoved(newFocus) }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnGlobalFocusChangeListener(focusListener)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnGlobalFocusChangeListener(focusListener)
        super.onDetachedFromWindow()
    }

    // ---------------------------------------------------------------- construction

    private fun header(): View {
        val box = FrameLayout(context)
        box.clipChildren = false
        box.addView(greeting, LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.START or Gravity.CENTER_VERTICAL))

        val time = LinearLayout(context)
        time.orientation = LinearLayout.VERTICAL
        time.gravity = Gravity.END
        val clock = TextClock(context).apply {
            format24Hour = "HH:mm"
            format12Hour = "h:mm"
            setTextColor(Ui.LABEL)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
            typeface = Ui.font(context, 700)
            fontFeatureSettings = "tnum"
            includeFontPadding = false
            maxLines = 1
        }
        val date = TextClock(context).apply {
            format24Hour = "EEEE d MMMM"
            format12Hour = "EEEE d MMMM"
            setTextColor(Ui.SECONDARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Ui.font(context, 500)
            includeFontPadding = false
            maxLines = 1
        }
        // Largeurs WRAP_CONTENT explicites : par défaut la colonne donnerait à l'heure la largeur
        // de la date, ce qui coupait son dernier chiffre.
        time.addView(clock, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        time.addView(date, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(4f) })

        val right = LinearLayout(context)
        right.orientation = LinearLayout.HORIZONTAL
        right.gravity = Gravity.CENTER_VERTICAL
        right.clipChildren = false
        val button = dp(RoundButton.SIZE_DP)
        val pillHeight = dp(WeatherPill.HEIGHT_DP)
        right.addView(customizeButton, LinearLayout.LayoutParams(button, button).apply { marginEnd = dp(10f) })
        right.addView(settingsButton, LinearLayout.LayoutParams(button, button).apply { marginEnd = dp(if (weatherCentered) 22f else 12f) })
        if (weatherCentered) {
            box.addView(weatherPill, LayoutParams(WRAP_CONTENT, pillHeight, Gravity.CENTER))
        } else {
            right.addView(weatherPill, LinearLayout.LayoutParams(WRAP_CONTENT, pillHeight).apply { marginEnd = dp(22f) })
        }
        right.addView(time, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        box.addView(right, LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.END or Gravity.CENTER_VERTICAL))

        weatherPill.setOnClickListener { host.openWeather() }
        customizeButton.setOnClickListener { host.openCustomize() }
        settingsButton.setOnClickListener { host.openSettings() }
        // Dans la barre du haut, gauche et droite passent d'un élément au voisin et s'arrêtent aux bouts.
        for ((index, item) in headerItems.withIndex()) {
            item.nextFocusUpId = item.id
            item.nextFocusLeftId = headerItems[maxOf(index - 1, 0)].id
            item.nextFocusRightId = headerItems[minOf(index + 1, headerItems.size - 1)].id
        }
        return box
    }

    private fun title(res: Int): TextView = Ui.text(context, 22f, 700, Ui.LABEL).apply { setText(res) }

    private fun titleParams(top: Int) = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
        setMargins(start, top, end, 0)
    }

    private fun row(left: Int, right: Int, top: Int, bottom: Int) = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        clipChildren = false
        clipToPadding = false
        setPadding(left, top, right, bottom)
    }

    private fun hScroll(row: LinearLayout) = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        isFocusable = false
        clipChildren = false
        clipToPadding = false
        addView(row, LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
    }

    private fun card(entry: AppEntry, big: Boolean): AppCard {
        val c = if (big) AppCard(context, entry, FAV_W_DP, FAV_H_DP, true) else AppCard(context, entry, gridCardW, gridCardH, false)
        c.setOnClickListener { host.openApp(entry) }
        c.setOnLongClickListener {
            host.appMenu(entry)
            true
        }
        return c
    }

    // ---------------------------------------------------------------- contenu

    /** Affiche les favoris et les autres applis, puis rend le focus à [focusPkg] ou à sa voisine. */
    fun setApps(favs: List<AppEntry>, others: List<AppEntry>, loaded: Boolean, focusPkg: String?) {
        val before = findFocus()
        val wasCard = before is AppCard
        val wasFavorite = wasCard && before?.parent === favRow
        val oldIndex = when {
            wasFavorite -> favRow.indexOfChild(before)
            wasCard -> gridCards().indexOf(before)
            else -> -1
        }

        favRow.removeAllViews()
        for (entry in favs) {
            val c = card(entry, big = true)
            favRow.addView(c, LinearLayout.LayoutParams(c.outerWidth, c.outerHeight).apply {
                marginEnd = dp(FAV_GAP_DP) - cardPad * 2
            })
        }
        linkRow(favRow)
        linkTop()
        favScroll.visibility = if (favs.isEmpty()) View.GONE else View.VISIBLE
        favEmpty.visibility = if (favs.isEmpty() && loaded) View.VISIBLE else View.GONE

        grid.removeAllViews()
        val chunks = others.chunked(COLUMNS)
        for ((index, chunk) in chunks.withIndex()) {
            val line = row(start - cardPad, 0, 0, 0)
            for (entry in chunk) {
                val c = card(entry, big = false)
                if (index == chunks.size - 1) c.nextFocusDownId = c.id
                line.addView(c, LinearLayout.LayoutParams(c.outerWidth, c.outerHeight).apply {
                    marginEnd = dp(GRID_GAP_DP) - cardPad * 2
                })
            }
            linkRow(line)
            grid.addView(line, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                if (index < chunks.size - 1) bottomMargin = -dp(8f)
            })
        }
        appsTitle.visibility = if (others.isEmpty()) View.GONE else View.VISIBLE
        linkSources()

        val target: View? = focusPkg?.let { findCard(it) }
            ?: if (!wasCard) null else if (wasFavorite) {
                favRow.getChildAt(oldIndex.coerceIn(0, maxOf(0, favRow.childCount - 1))) ?: gridCards().firstOrNull()
            } else {
                val cards = gridCards()
                cards.getOrNull(oldIndex.coerceIn(0, maxOf(0, cards.size - 1))) ?: favRow.getChildAt(favRow.childCount - 1)
            }
        target?.requestFocus()
    }

    fun setSources(sources: List<SourceEntry>) {
        val focusedIndex = srcRow.indexOfChild(findFocus())
        srcRow.removeAllViews()
        for (source in sources) {
            val parts = source.label.split(" · ", limit = 2)
            val icon = if (source.icon == R.drawable.ic_hdmi) 0 else source.icon
            val pill = Pill(context, parts[0], parts.getOrNull(1), icon)
            if (!source.connected) pill.alpha = 0.5f
            pill.setOnClickListener { host.openSource(source) }
            srcRow.addView(pill, LinearLayout.LayoutParams(WRAP_CONTENT, dp(Pill.HEIGHT_DP)).apply { marginEnd = dp(12f) })
        }
        (srcRow.getChildAt(srcRow.childCount - 1)?.layoutParams as? LinearLayout.LayoutParams)?.marginEnd = 0
        linkRow(srcRow)
        linkSources()
        val visibility = if (sources.isEmpty()) View.GONE else View.VISIBLE
        srcTitle.visibility = visibility
        srcScroll.visibility = visibility
        if (focusedIndex >= 0) srcRow.getChildAt(focusedIndex.coerceAtMost(srcRow.childCount - 1))?.requestFocus()
    }

    /** Sans favoris, les sources sont la première rangée : « haut » mène alors à la pastille météo. */
    private fun linkSources() {
        val top = favRow.childCount == 0
        val above = topTarget().id
        for (i in 0 until srcRow.childCount) {
            val pill = srcRow.getChildAt(i)
            pill.nextFocusUpId = if (top) above else View.NO_ID
        }
    }

    /** Ce qui se trouve au-dessus de la première rangée : la rangée média si elle est là, sinon la météo. */
    private fun topTarget(): View = mediaRow?.entry ?: weatherPill

    private fun linkTop() {
        val above = topTarget().id
        for (i in 0 until favRow.childCount) favRow.getChildAt(i).nextFocusUpId = above
    }

    /** Aux deux bouts d'une rangée, le focus reste sur la case au lieu de sauter ailleurs. */
    private fun linkRow(row: ViewGroup) {
        val first = row.getChildAt(0) ?: return
        val last = row.getChildAt(row.childCount - 1)
        first.nextFocusLeftId = first.id
        last.nextFocusRightId = last.id
    }

    private fun gridCards(): List<View> {
        val out = ArrayList<View>()
        for (i in 0 until grid.childCount) {
            val line = grid.getChildAt(i) as? ViewGroup ?: continue
            for (j in 0 until line.childCount) out += line.getChildAt(j)
        }
        return out
    }

    fun findCard(pkg: String): AppCard? = scroll.findViewWithTag<View>(pkg) as? AppCard

    fun focusedEntry(): AppEntry? = (findFocus() as? AppCard)?.entry

    /** Affiche le temps qu'il fait, ou à défaut un message court (ville à choisir, météo indisponible). */
    fun setWeather(now: WeatherNow?, message: CharSequence) {
        if (now != null) weatherPill.showWeather(now) else weatherPill.showMessage(message)
    }

    /** Montre ce que Breeze joue ([now]), ou à défaut la vidéo à reprendre ([video]), ou rien. */
    fun setMedia(now: NowPlaying?, video: ResumeVideo?) {
        if (now != null) player.show(now) else if (video != null) resume.show(video)
        val row: MediaRow? = if (now != null) player else if (video != null) resume else null
        val before = mediaRow
        if (row === before) return
        val hadFocus = inMedia(findFocus())
        mediaRow = row
        row?.visibility = View.VISIBLE
        linkTop()
        linkSources()
        // Le focus part avant que l'ancienne rangée disparaisse, sinon le système le pose n'importe où.
        if (hadFocus) if (row != null) row.entry.requestFocus() else backToContent()
        before?.visibility = View.GONE
        before?.clear()
    }

    fun updateGreeting() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        greeting.setText(
            when (Greeting.part(hour)) {
                Greeting.MORNING -> R.string.greet_morning
                Greeting.AFTERNOON -> R.string.greet_afternoon
                Greeting.EVENING -> R.string.greet_evening
                else -> R.string.greet_night
            },
        )
    }

    /** Mode déplacement d'un favori : cadre de la couleur d'accent et rappel des touches. */
    fun setMoving(pkg: String?, on: Boolean) {
        moveHint.visibility = if (on) View.VISIBLE else View.GONE
        if (pkg != null) findCard(pkg)?.moving = on
    }

    // ---------------------------------------------------------------- navigation

    fun focusFirst() {
        val first: View = favRow.getChildAt(0) ?: srcRow.getChildAt(0) ?: gridCards().firstOrNull() ?: weatherPill
        first.requestFocus()
    }

    /** Après un réglage qui reconstruit l'écran : on revient sur le bouton d'où l'on vient. */
    fun focusCustomize() {
        customizeButton.requestFocus()
    }

    fun goTop() {
        focusFirst()
        scrollTop()
        favScroll.post { if (favScroll.scrollX != 0) favScroll.smoothScrollTo(0, 0) }
    }

    /** Déjà en haut, on ne demande rien : un défilement sans distance redessine tout l'écran pendant 250 ms. */
    private fun scrollTop() {
        scroll.post {
            if (scroll.scrollY != 0 || pageGoal != 0) scroll.smoothScrollTo(0, 0)
            pageGoal = 0
        }
    }

    private fun inHeader(view: View?) = view != null && headerItems.contains(view)

    private fun inMedia(view: View?) = view != null && mediaRow?.items?.contains(view) == true

    private fun backToContent() {
        val target = lastContent
        if (target == null || !target.isAttachedToWindow || !target.requestFocus()) focusFirst()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val focused = findFocus()
        val header = inHeader(focused)
        if (header || inMedia(focused)) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    if (event.action == KeyEvent.ACTION_DOWN) {
                        val row = mediaRow
                        if (header && row != null) row.entry.requestFocus() else backToContent()
                    }
                    return true
                }
                KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                    if (event.action == KeyEvent.ACTION_UP) backToContent()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    /** Réagit à chaque déplacement du focus : mémorise la case quittée et fait défiler ce qu'il faut. */
    private fun onFocusMoved(view: View?) {
        if (view == null) return
        if (inHeader(view) || inMedia(view)) {
            scrollTop()
            return
        }
        lastContent = view
        val parent = view.parent
        when {
            parent === favRow -> {
                scrollTop()
                revealInRow(favScroll, favRow, view)
            }
            parent === srcRow -> {
                scrollTop()
                revealInRow(srcScroll, srcRow, view)
            }
            view is AppCard -> revealInPage(view)
        }
    }

    /** Fait défiler une rangée pour que la case garde les marges de l'écran, à gauche comme à droite. */
    private fun revealInRow(hsv: HorizontalScrollView, row: View, child: View) {
        hsv.post {
            val inset = if (child is AppCard) cardPad else 0
            var x = hsv.scrollX
            if (child.left - (start - inset) < x) x = child.left - (start - inset)
            if (child.right + (end - inset) > x + hsv.width) x = child.right + (end - inset) - hsv.width
            x = x.coerceIn(0, maxOf(0, row.width - hsv.width))
            if (x != hsv.scrollX) hsv.smoothScrollTo(x, 0)
        }
    }

    /** Fait défiler la page pour que la carte et son nom restent entièrement à l'écran. */
    private fun revealInPage(card: View) {
        scroll.post {
            val r = Rect()
            card.getDrawingRect(r)
            scroll.offsetDescendantRectToMyCoords(card, r)
            val top = r.top - scroll.scrollY
            val bottom = r.bottom - scroll.scrollY
            val lowest = scroll.height - dp(14f)
            val highest = dp(40f)
            val dy = when {
                bottom > lowest -> bottom - lowest
                top < highest -> top - highest
                else -> 0
            }
            pageGoal = scroll.scrollY + dy
            if (dy != 0) scroll.smoothScrollBy(0, dy)
        }
    }

    // ---------------------------------------------------------------- aperçus hors appareil

    /** Pour les aperçus de test : donne l'aspect « sélectionné » sans passer par le vrai focus. */
    fun previewLit(favoriteIndex: Int = -1, sourceIndex: Int = -1, gridIndex: Int = -1, weather: Boolean = false, settings: Boolean = false, media: Boolean = false) {
        if (media) mediaRow?.previewLit()
        (favRow.getChildAt(favoriteIndex) as? AppCard)?.setLit(true, animate = false)
        (srcRow.getChildAt(sourceIndex) as? Pill)?.setLit(true, animate = false)
        (gridCards().getOrNull(gridIndex) as? AppCard)?.setLit(true, animate = false)
        if (weather) weatherPill.setLit(true, animate = false)
        if (settings) settingsButton.setLit(true, animate = false)
    }

    companion object {
        private const val START_DP = 48f
        private const val END_DP = 48f
        private const val FAV_W_DP = 184f
        private const val FAV_H_DP = 104f
        private const val FAV_GAP_DP = 20f
        private const val GRID_GAP_DP = 16f
        private const val COLUMNS = 6
    }
}
