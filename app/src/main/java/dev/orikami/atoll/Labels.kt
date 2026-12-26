package dev.orikami.atoll

/** Nettoyage des noms affichés. Logique pure, testée sur la JVM. */
object Labels {

    /**
     * Nom d'une appli : le nom de l'activité s'il est exploitable, sinon celui de l'appli,
     * sinon le dernier segment du paquet. Android renvoie le nom du paquet ou de la classe
     * quand une activité n'a pas de libellé : on ne l'affiche jamais tel quel.
     */
    fun app(activityLabel: String?, appLabel: String?, pkg: String, activityName: String): String {
        fun usable(s: String?): String? {
            val t = s?.trim().orEmpty()
            return if (t.isEmpty() || t == pkg || t == activityName) null else t
        }
        return usable(activityLabel) ?: usable(appLabel) ?: pretty(pkg)
    }

    fun pretty(pkg: String): String {
        val last = pkg.substringAfterLast('.').ifEmpty { pkg }
        return last.replaceFirstChar { it.uppercase() }
    }

    /**
     * Nom d'une entrée de la télé. [base] est le nom de la prise (« HDMI 1 »). [custom] est le nom
     * donné à l'appareil branché ; certaines télés y collent un code après « & »
     * (« Console de jeux&GAME_CONSOLE ») ou y mettent le texte « null ».
     */
    fun source(base: String?, custom: String?): String? {
        fun clean(s: String?): String? {
            val t = s?.substringBefore('&')?.trim().orEmpty()
            return if (t.isEmpty() || t.equals("null", ignoreCase = true)) null else t
        }
        val b = clean(base)
        val c = clean(custom)
        return when {
            b != null && c != null && !c.equals(b, ignoreCase = true) -> "$b · $c"
            b != null -> b
            else -> c
        }
    }
}
