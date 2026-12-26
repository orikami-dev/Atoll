package dev.orikami.atoll

/**
 * Logique pure de l'accueil : quels paquets sont favoris (dans l'ordre), lesquels sont masqués.
 * Aucune dépendance Android, pour pouvoir être testée sur la JVM.
 */
class HomeModel(favorites: List<String> = emptyList(), hidden: Set<String> = emptySet()) {

    data class Item(val pkg: String, val label: String, val system: Boolean)

    private val favs = ArrayList(favorites.distinct())
    private val hid = HashSet(hidden)

    val favorites: List<String> get() = favs.toList()
    val hidden: Set<String> get() = hid.toSet()

    fun isFavorite(pkg: String) = pkg in favs
    fun isHidden(pkg: String) = pkg in hid

    /** Favoris installés et visibles, dans l'ordre choisi. */
    fun <T> favoritesOf(installed: List<T>, pkgOf: (T) -> String): List<T> {
        val byPkg = installed.associateBy(pkgOf)
        return favs.filter { it !in hid }.mapNotNull { byPkg[it] }
    }

    /** Les autres applis visibles, triées par nom. */
    fun <T> othersOf(installed: List<T>, pkgOf: (T) -> String, labelOf: (T) -> String): List<T> =
        installed.filter { pkgOf(it) !in favs && pkgOf(it) !in hid }
            .sortedBy { labelOf(it).lowercase() }

    fun toggleFavorite(pkg: String) {
        if (!favs.remove(pkg)) favs.add(pkg)
    }

    /** Déplace un favori de [delta] places parmi les favoris visibles. Renvoie vrai si l'ordre a changé. */
    fun move(pkg: String, delta: Int, visible: Set<String>): Boolean {
        val from = favs.indexOf(pkg)
        if (from < 0 || delta == 0) return false
        var to = from
        var left = kotlin.math.abs(delta)
        val step = if (delta > 0) 1 else -1
        while (left > 0) {
            var next = to + step
            while (next in favs.indices && favs[next] !in visible) next += step
            if (next !in favs.indices) break
            to = next
            left--
        }
        if (to == from) return false
        favs.removeAt(from)
        favs.add(to, pkg)
        return true
    }

    fun hide(pkg: String) {
        hid.add(pkg)
    }

    fun unhide(pkg: String) {
        hid.remove(pkg)
    }

    fun reset() {
        favs.clear()
        hid.clear()
    }

    /** Premier lancement : les applis installées par l'utilisateur deviennent favorites. */
    fun seed(installed: List<Item>, max: Int = 6) {
        if (favs.isNotEmpty()) return
        val user = installed.filter { !it.system }.sortedBy { it.label.lowercase() }
        val pick = if (user.isNotEmpty()) user else installed.sortedBy { it.label.lowercase() }
        favs.addAll(pick.take(max).map { it.pkg })
    }

    /** Oublie les paquets désinstallés. Renvoie vrai si quelque chose a changé. */
    fun prune(installed: Set<String>): Boolean {
        val a = favs.retainAll(installed)
        val b = hid.retainAll(installed)
        return a || b
    }
}
