package dev.orikami.atoll

/**
 * La touche Accueil : elle remonte en haut quand l'accueil est déjà affiché, et garde la carte
 * quittée quand on revient d'une appli.
 *
 * On ne peut pas se fier à « l'activité est-elle active ? » : Android la met toujours en pause avant
 * de lui remettre l'intention. Seul un passage par onStop dit qu'une appli la couvrait.
 */
class HomeKey {
    private var away = false

    fun onStop() {
        away = true
    }

    fun onResume() {
        away = false
    }

    fun goesToTop(): Boolean = !away
}
