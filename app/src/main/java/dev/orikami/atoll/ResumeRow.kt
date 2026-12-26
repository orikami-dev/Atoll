package dev.orikami.atoll

import android.content.Context

/** « Reprendre » : la dernière vidéo laissée en cours dans Cirrus. OK la rouvre au bon endroit. */
class ResumeRow(ctx: Context, host: Host) : MediaRow(ctx, ART_DP * 16 / 9, R.drawable.ic_play) {

    interface Host {
        fun resumeVideo()
        fun removeVideo()
    }

    private val play = RoundButton(ctx, R.drawable.ic_play, R.string.rv_resume)
    private val remove = RoundButton(ctx, R.drawable.ic_close, R.string.rv_remove)
    override val entry: RoundButton get() = play

    init {
        addButtons(play, remove)
        info.setOnClickListener { host.resumeVideo() }
        play.setOnClickListener { host.resumeVideo() }
        remove.setOnClickListener { host.removeVideo() }
    }

    fun show(video: ResumeVideo) {
        val left = video.minutesLeft?.let {
            if (it < 60) resources.getString(R.string.rv_minutes, it) else resources.getString(R.string.rv_hours, it / 60, it % 60)
        }
        val parts = listOf(resources.getString(R.string.rv_resume), video.channel, left.orEmpty())
        showTexts(video.title, parts.filter { it.isNotEmpty() }.joinToString("  ·  "))
        showArt(video.art)
        showProgress(video.progress)
    }
}
