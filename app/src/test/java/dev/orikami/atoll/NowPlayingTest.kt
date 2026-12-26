package dev.orikami.atoll

import android.media.session.PlaybackState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingTest {
    private fun song(playing: Boolean = true, position: Long = 10_000, duration: Long = 100_000, speed: Float = 1f) =
        NowPlaying("Titre", "Artiste", null, playing, position, duration, 5_000, speed)

    @Test fun `la position avance pendant la lecture et s'arrête en pause`() {
        assertEquals(13_000, song().positionAt(8_000))
        assertEquals(16_000, song(speed = 2f).positionAt(8_000))
        assertEquals(10_000, song(playing = false).positionAt(8_000))
        assertEquals(10_000, song(speed = 0f).positionAt(8_000))
    }

    @Test fun `la position reste dans le titre`() {
        assertEquals(100_000, song().positionAt(999_000))
        assertEquals(10_000, song().positionAt(0))
        assertEquals(0, song(position = -1).positionAt(5_000))
    }

    @Test fun `une radio sans durée n'a pas d'avancement`() {
        assertNull(song(duration = 0).progressAt(8_000))
        assertNull(song(duration = -1).progressAt(8_000))
        assertEquals(0.13f, song().progressAt(8_000)!!, 0.001f)
    }

    @Test fun `le mini lecteur suit l'écoute, la pause et les chargements, pas l'arrêt`() {
        for (s in listOf(PlaybackState.STATE_PLAYING, PlaybackState.STATE_PAUSED, PlaybackState.STATE_BUFFERING, PlaybackState.STATE_SKIPPING_TO_NEXT)) {
            assertTrue(NowPlaying.shows(s))
        }
        for (s in listOf(PlaybackState.STATE_NONE, PlaybackState.STATE_STOPPED, PlaybackState.STATE_ERROR)) {
            assertFalse(NowPlaying.shows(s))
            assertFalse(NowPlaying.isPlaying(s))
        }
        assertFalse(NowPlaying.isPlaying(PlaybackState.STATE_PAUSED))
        assertTrue(NowPlaying.isPlaying(PlaybackState.STATE_BUFFERING))
    }
}
