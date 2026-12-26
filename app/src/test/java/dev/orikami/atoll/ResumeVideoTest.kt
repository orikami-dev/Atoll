package dev.orikami.atoll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeVideoTest {
    private val now = 1_000_000_000L

    private fun video(
        id: String? = "dQw4w9_-gXc",
        title: String? = "Titre",
        channel: String? = "Chaîne",
        position: Long = 90_500,
        duration: Long = 600_000,
        leftAt: Long = now - 5_000,
    ) = ResumeVideo.of(id, title, channel, position, duration, leftAt, now)

    @Test fun `seul un identifiant YouTube est accepté`() {
        assertNotNull(video())
        for (bad in listOf(null, "", "court", "dQw4w9WgXcQQ", "dQw4w9WgXc ", "abc&v=12345", "../../../..")) assertNull(bad, video(id = bad))
    }

    @Test fun `sans titre, rien à montrer`() {
        assertNull(video(title = null))
        assertNull(video(title = " \n "))
        assertEquals("", video(channel = null)!!.channel)
    }

    @Test fun `les textes sont nettoyés et coupés`() {
        assertEquals("a b", video(title = " a\nb ")!!.title)
        assertEquals(ResumeVideo.MAX_TEXT, video(title = "x".repeat(5_000))!!.title.length)
    }

    @Test fun `la position reste dans la vidéo`() {
        assertEquals(600_000, video(position = 700_000)!!.position)
        assertEquals(0, video(position = -4)!!.position)
        assertEquals(700_000, video(position = 700_000, duration = 0)!!.position)
    }

    @Test fun `avancement et temps restant`() {
        assertEquals(0.25f, video(position = 150_000)!!.progress!!, 0.001f)
        assertEquals(8, video(position = 150_000)!!.minutesLeft)
        assertEquals(1, video(position = 599_000)!!.minutesLeft)
        assertNull(video(duration = 0)!!.progress)
        assertNull(video(duration = -1)!!.minutesLeft)
    }

    @Test fun `le lien reprend à la bonne seconde`() {
        assertEquals("https://www.youtube.com/watch?v=dQw4w9_-gXc&t=90s", video()!!.link)
    }

    @Test fun `une heure absente ou future devient l'heure de réception`() {
        assertEquals(now, video(leftAt = 0)!!.leftAt)
        assertEquals(now, video(leftAt = now + 1)!!.leftAt)
        assertEquals(now - 5_000, video()!!.leftAt)
    }

    @Test fun `l'enregistrement se relit à l'identique`() {
        val v = video(title = "L'été « 100 % » \"calme\"")!!
        assertEquals(v, ResumeVideo.fromJson(v.toJson(), now))
        assertNull(ResumeVideo.fromJson("pas du json", now))
        assertNull(ResumeVideo.fromJson("{}", now))
    }

    @Test fun `Breeze garde la place tant qu'il joue, puis le plus récent l'emporte`() {
        val v = video(leftAt = 5_000)
        fun wins(shown: Boolean, playing: Boolean, pausedAt: Long) = ResumeVideo.takesPlace(v, shown, playing, pausedAt)
        assertTrue(wins(shown = false, playing = false, pausedAt = 0))
        assertFalse(wins(shown = true, playing = true, pausedAt = 0))
        assertTrue(wins(shown = true, playing = false, pausedAt = 4_000))
        assertFalse(wins(shown = true, playing = false, pausedAt = 6_000))
        assertFalse(ResumeVideo.takesPlace(null, breezeShown = false, breezePlaying = false, breezePausedAt = 0))
    }
}
