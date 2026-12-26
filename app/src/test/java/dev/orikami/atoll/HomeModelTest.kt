package dev.orikami.atoll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeModelTest {
    private fun item(pkg: String, label: String = pkg, system: Boolean = false) = HomeModel.Item(pkg, label, system)
    private val apps = listOf(item("b", "Breeze"), item("v", "Videos"), item("y", "YouTube", true), item("s", "Stories"))

    @Test fun seedPicksUserAppsSortedByLabel() {
        val m = HomeModel()
        m.seed(apps)
        assertEquals(listOf("b", "s", "v"), m.favorites)
    }

    @Test fun seedFallsBackToAllAppsWhenNoUserApp() {
        val m = HomeModel()
        m.seed(listOf(item("y", "YouTube", true), item("a", "Aide", true)))
        assertEquals(listOf("a", "y"), m.favorites)
    }

    @Test fun seedDoesNothingWhenFavoritesExist() {
        val m = HomeModel(listOf("y"))
        m.seed(apps)
        assertEquals(listOf("y"), m.favorites)
    }

    @Test fun favoritesKeepOrderAndSkipMissingAndHidden() {
        val m = HomeModel(listOf("v", "gone", "b", "s"), setOf("s"))
        assertEquals(listOf("v", "b"), m.favoritesOf(apps) { it.pkg }.map { it.pkg })
    }

    @Test fun othersExcludeFavoritesAndHiddenAndAreSorted() {
        val m = HomeModel(listOf("v"), setOf("y"))
        assertEquals(listOf("b", "s"), m.othersOf(apps, { it.pkg }, { it.label }).map { it.pkg })
    }

    @Test fun toggleFavoriteAddsAtEndThenRemoves() {
        val m = HomeModel(listOf("v"))
        m.toggleFavorite("b")
        assertEquals(listOf("v", "b"), m.favorites)
        m.toggleFavorite("v")
        assertEquals(listOf("b"), m.favorites)
    }

    @Test fun moveSkipsInvisibleFavorites() {
        val m = HomeModel(listOf("b", "gone", "v", "s"))
        val visible = setOf("b", "v", "s")
        assertTrue(m.move("b", 1, visible))
        assertEquals(listOf("gone", "v", "b", "s"), m.favorites)
        assertTrue(m.move("s", -2, visible))
        assertEquals(listOf("gone", "s", "v", "b"), m.favorites)
    }

    @Test fun moveStopsAtTheEnds() {
        val m = HomeModel(listOf("b", "v"))
        assertFalse(m.move("b", -1, setOf("b", "v")))
        assertFalse(m.move("v", 1, setOf("b", "v")))
        assertFalse(m.move("zz", 1, setOf("b", "v")))
        assertEquals(listOf("b", "v"), m.favorites)
    }

    @Test fun pruneForgetsUninstalledPackages() {
        val m = HomeModel(listOf("b", "gone"), setOf("old", "v"))
        assertTrue(m.prune(setOf("b", "v")))
        assertEquals(listOf("b"), m.favorites)
        assertEquals(setOf("v"), m.hidden)
        assertFalse(m.prune(setOf("b", "v")))
    }

    @Test fun hideUnhideAndReset() {
        val m = HomeModel(listOf("b"))
        m.hide("v")
        assertTrue(m.isHidden("v"))
        m.unhide("v")
        assertFalse(m.isHidden("v"))
        m.hide("v")
        m.reset()
        assertTrue(m.favorites.isEmpty())
        assertTrue(m.hidden.isEmpty())
    }
}
