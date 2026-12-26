package dev.orikami.atoll

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Les suites d'appels d'Android autour de la touche Accueil. */
class HomeKeyTest {

    private val key = HomeKey()

    @Test fun homeAlreadyShownGoesToTop() {
        key.onResume()
        // Android met toujours l'activité en pause avant de lui remettre l'intention, puis la reprend.
        assertTrue(key.goesToTop())
        key.onResume()
        assertTrue(key.goesToTop())
    }

    @Test fun backFromAnAppKeepsTheCard() {
        key.onResume()
        key.onStop()
        assertFalse(key.goesToTop())
        key.onResume()
        // Un second appui, une fois l'accueil affiché, remonte.
        assertTrue(key.goesToTop())
    }
}
