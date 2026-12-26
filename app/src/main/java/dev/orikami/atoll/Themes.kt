package dev.orikami.atoll

/**
 * Un thème : sa couleur d'accent, une seconde couleur pour la lumière du fond, et sa propre nuit
 * (fond, cartes, boutons, traits, texte secondaire) teintée par l'accent.
 */
class Theme(
    val id: String,
    val label: String,
    val accent: Int,
    val second: Int,
    val bg: Int,
    val card: Int,
    val fill: Int,
    val separator: Int,
    val secondary: Int,
)

/**
 * Thèmes de l'interface commune : celui de l'appli d'abord (le lagon d'Atoll), puis ceux de Breeze.
 * Logique pure, testée sur la JVM.
 */
object Themes {
    val ALL = listOf(
        Theme("atoll", "Atoll", 0xFF2CC6D6.toInt(), 0xFF2F6BFF.toInt(), 0xFF010F11.toInt(), 0xFF051F22.toInt(), 0xFF0E3135.toInt(), 0xFF1B4146.toInt(), 0xFF97B8BC.toInt()),
        Theme("breeze", "Breeze", 0xFFFF2E7E.toInt(), 0xFF8A3DFF.toInt(), 0xFF130712.toInt(), 0xFF251424.toInt(), 0xFF392237.toInt(), 0xFF4B3048.toInt(), 0xFFC2A7BF.toInt()),
        Theme("sunset", "Sunset", 0xFFFF5A40.toInt(), 0xFFFFA63D.toInt(), 0xFF170705.toInt(), 0xFF2B130F.toInt(), 0xFF41211B.toInt(), 0xFF542F28.toInt(), 0xFFCCA7A0.toInt()),
        Theme("dusk", "Dusk", 0xFFA993F5.toInt(), 0xFF4F6BFF.toInt(), 0xFF0D0A18.toInt(), 0xFF1C172C.toInt(), 0xFF2C2642.toInt(), 0xFF3B3555.toInt(), 0xFFB1ACCC.toInt()),
        Theme("ocean", "Ocean", 0xFF7A9DE8.toInt(), 0xFF2BB8C9.toInt(), 0xFF060C19.toInt(), 0xFF121A2E.toInt(), 0xFF1F2B44.toInt(), 0xFF2C3A57.toInt(), 0xFFA3B1CF.toInt()),
        Theme("meadow", "Meadow", 0xFF8DC26A.toInt(), 0xFF1FA88C.toInt(), 0xFF080F04.toInt(), 0xFF141F0D.toInt(), 0xFF223019.toInt(), 0xFF304025.toInt(), 0xFFA7B79D.toInt()),
        Theme("blossom", "Blossom", 0xFFF28DAB.toInt(), 0xFFA66BF0.toInt(), 0xFF15070F.toInt(), 0xFF28131F.toInt(), 0xFF3D2130.toInt(), 0xFF4F2E40.toInt(), 0xFFC8A6B7.toInt()),
        Theme("amber", "Amber", 0xFFE8B931.toInt(), 0xFFF0703A.toInt(), 0xFF130A02.toInt(), 0xFF251808.toInt(), 0xFF392812.toInt(), 0xFF4A361E.toInt(), 0xFFC1AD97.toInt()),
    )
    val DEFAULT = ALL[0]

    fun byId(id: String?): Theme = ALL.firstOrNull { it.id == id } ?: DEFAULT

    /** Vrai si la couleur est assez claire pour demander un texte sombre par-dessus. */
    fun isLight(color: Int): Boolean {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        return (0.299 * r + 0.587 * g + 0.114 * b) / 255.0 > 0.55
    }
}
