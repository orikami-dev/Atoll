package dev.orikami.atoll

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.browse.MediaBrowser
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.IBinder

/** Ce que Breeze joue en ce moment. [position] est vraie à l'instant [updatedAt] (horloge de démarrage). */
data class NowPlaying(
    val title: String,
    val artist: String,
    val art: Bitmap?,
    val playing: Boolean,
    val position: Long,
    val duration: Long,
    val updatedAt: Long,
    val speed: Float,
) {
    fun positionAt(now: Long): Long {
        val p = if (playing) position + ((now - updatedAt).coerceAtLeast(0) * speed).toLong() else position
        return if (duration > 0) p.coerceIn(0, duration) else p.coerceAtLeast(0)
    }

    /** Avancement de 0 à 1, ou null quand la durée est inconnue (une radio, par exemple). */
    fun progressAt(now: Long): Float? = if (duration > 0) positionAt(now).toFloat() / duration else null

    companion object {
        /** Le mini lecteur s'affiche pendant l'écoute, la pause et les chargements, pas à l'arrêt. */
        fun shows(state: Int): Boolean = when (state) {
            PlaybackState.STATE_NONE, PlaybackState.STATE_STOPPED, PlaybackState.STATE_ERROR -> false
            else -> true
        }

        /** Un chargement ou un changement de titre compte comme une lecture : le bouton reste « pause ». */
        fun isPlaying(state: Int): Boolean = shows(state) && state != PlaybackState.STATE_PAUSED
    }
}

/**
 * Lien avec Breeze, sans aucune permission : Breeze laisse toute appli voir ce qu'il joue et
 * utiliser lecture, pause et titre suivant ou précédent par son service multimédia.
 *
 * L'accueil ne doit jamais réveiller Breeze. On s'accroche donc à son service sans demander sa
 * création (aucun BIND_AUTO_CREATE) : le système ne répond que si Breeze tourne déjà. Alors
 * seulement on lui demande sa session, et la connexion est refermée aussitôt.
 */
class BreezeLink(private val ctx: Context, private val onChange: (NowPlaying?) -> Unit) {

    private val service = ComponentName(PACKAGE, "com.ryanheise.audioservice.AudioService")
    private var started = false
    private var bound = false
    private var browser: MediaBrowser? = null
    private var controller: MediaController? = null

    private val watcher = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder?) {
            if (started && controller == null) askSession()
        }

        override fun onServiceDisconnected(name: ComponentName) = drop()

        override fun onBindingDied(name: ComponentName) {
            drop()
            unbind()
            if (started) bind()
        }
    }

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onSessionDestroyed() = drop()
    }

    /** L'accueil devient visible. */
    fun start() {
        if (started) return
        started = true
        val known = controller
        if (known != null && known.playbackState != null) {
            known.registerCallback(callback)
            publish()
        } else {
            controller = null
            onChange(null)
        }
        bind()
    }

    /** L'accueil n'est plus visible : on n'écoute plus rien. */
    fun stop() {
        if (!started) return
        started = false
        controller?.unregisterCallback(callback)
        browser?.disconnect()
        browser = null
        unbind()
    }

    fun togglePlay() {
        val c = controller ?: return
        if (NowPlaying.isPlaying(c.playbackState?.state ?: PlaybackState.STATE_NONE)) c.transportControls.pause()
        else c.transportControls.play()
    }

    fun next() {
        controller?.transportControls?.skipToNext()
    }

    fun previous() {
        controller?.transportControls?.skipToPrevious()
    }

    private fun bind() {
        if (bound) return
        val intent = Intent("android.media.browse.MediaBrowserService").setComponent(service)
        bound = try {
            // Pas de création, et pas de priorité prêtée à Breeze : il reste libre de s'arrêter.
            ctx.bindService(intent, watcher, Context.BIND_WAIVE_PRIORITY)
        } catch (e: SecurityException) {
            false
        }
        // Un refus laisse quand même l'accroche enregistrée : on la retire.
        if (!bound) release()
    }

    private fun unbind() {
        if (!bound) return
        bound = false
        release()
    }

    private fun release() {
        try {
            ctx.unbindService(watcher)
        } catch (e: IllegalArgumentException) {
            // jamais accroché
        }
    }

    private fun askSession() {
        browser?.disconnect()
        var asked: MediaBrowser? = null
        asked = MediaBrowser(
            ctx,
            service,
            object : MediaBrowser.ConnectionCallback() {
                override fun onConnected() {
                    val b = asked ?: return
                    val token = b.sessionToken
                    b.disconnect()
                    if (browser === b) browser = null
                    if (!started || controller != null) return
                    controller = MediaController(ctx, token).also { it.registerCallback(callback) }
                    publish()
                }

                override fun onConnectionFailed() {
                    if (browser === asked) browser = null
                }
            },
            null,
        )
        browser = asked
        asked.connect()
    }

    private fun drop() {
        controller?.unregisterCallback(callback)
        controller = null
        if (started) onChange(null)
    }

    private fun publish() {
        if (!started) return
        val c = controller
        val state = c?.playbackState
        val meta = c?.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
        if (state == null || meta == null || title.isNullOrBlank() || !NowPlaying.shows(state.state)) {
            onChange(null)
            return
        }
        onChange(
            NowPlaying(
                title = title,
                artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: "",
                art = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
                playing = NowPlaying.isPlaying(state.state),
                position = state.position,
                duration = meta.getLong(MediaMetadata.METADATA_KEY_DURATION),
                updatedAt = state.lastPositionUpdateTime,
                // Pendant un chargement la vitesse vaut 0 : la barre attend.
                speed = if (state.state == PlaybackState.STATE_PLAYING) state.playbackSpeed else 0f,
            ),
        )
    }

    companion object {
        const val PACKAGE = "dev.orikami.breeze"
    }
}
