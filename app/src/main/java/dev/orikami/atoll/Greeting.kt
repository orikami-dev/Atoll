package dev.orikami.atoll

/** Salutation selon l'heure. Logique pure, testée sur la JVM. */
object Greeting {
    const val MORNING = 0
    const val AFTERNOON = 1
    const val EVENING = 2
    const val NIGHT = 3

    fun part(hour: Int): Int = when (hour) {
        in 5..11 -> MORNING
        in 12..17 -> AFTERNOON
        in 18..22 -> EVENING
        else -> NIGHT
    }
}
