package dev.orikami.atoll

import android.content.Context
import android.os.SystemClock

/**
 * Le mini lecteur : pochette, titre et artiste (OK rouvre Breeze), puis précédent, lecture ou
 * pause, suivant. Un trait de la couleur d'accent montre l'avancement.
 */
class MiniPlayer(ctx: Context, host: Host) : MediaRow(ctx, ART_DP, R.drawable.ic_play) {

    interface Host {
        fun openPlayer()
        fun togglePlay()
        fun nextTrack()
        fun previousTrack()
    }

    private val previous = RoundButton(ctx, R.drawable.ic_previous, R.string.mp_previous)
    private val play = RoundButton(ctx, R.drawable.ic_pause, R.string.mp_pause)
    private val next = RoundButton(ctx, R.drawable.ic_next, R.string.mp_next)
    override val entry: RoundButton get() = play

    private var now: NowPlaying? = null
    private val tick = object : Runnable {
        override fun run() {
            showProgress(now?.progressAt(SystemClock.elapsedRealtime()))
            if (isAttachedToWindow && now?.playing == true) postDelayed(this, 1000)
        }
    }

    init {
        addButtons(previous, play, next)
        info.setOnClickListener { host.openPlayer() }
        previous.setOnClickListener { host.previousTrack() }
        play.setOnClickListener { host.togglePlay() }
        next.setOnClickListener { host.nextTrack() }
    }

    fun show(playing: NowPlaying) {
        val old = now
        now = playing
        if (old?.title != playing.title || old.artist != playing.artist) showTexts(playing.title, playing.artist)
        if (old == null || old.art !== playing.art) showArt(playing.art)
        if (playing.playing) play.setIcon(R.drawable.ic_pause, R.string.mp_pause)
        else play.setIcon(R.drawable.ic_play, R.string.mp_play)
        removeCallbacks(tick)
        tick.run()
    }

    override fun clear() {
        now = null
        removeCallbacks(tick)
        super.clear()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        removeCallbacks(tick)
        tick.run()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
    }
}
