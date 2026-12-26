package dev.orikami.atoll

import android.graphics.Bitmap
import org.json.JSONException
import org.json.JSONObject

/** La dernière vidéo laissée en cours dans Cirrus. [leftAt] : heure à laquelle elle a été quittée. */
data class ResumeVideo(
    val id: String,
    val title: String,
    val channel: String,
    val position: Long,
    val duration: Long,
    val leftAt: Long,
    val art: Bitmap? = null,
) {
    /** Avancement de 0 à 1, ou null quand la durée est inconnue. */
    val progress: Float? get() = if (duration > 0) position.toFloat() / duration else null

    /** Minutes restantes, arrondies vers le haut, ou null quand la durée est inconnue. */
    val minutesLeft: Int? get() = if (duration > 0) ((duration - position + 59_999) / 60_000).toInt() else null

    /** Lien qui rouvre la vidéo là où elle s'est arrêtée. */
    val link: String get() = "https://www.youtube.com/watch?v=$id&t=${position / 1000}s"

    fun toJson(): String = JSONObject()
        .put("id", id).put("title", title).put("channel", channel)
        .put("position", position).put("duration", duration).put("leftAt", leftAt)
        .toString()

    companion object {
        const val MAX_TEXT = 200
        const val MAX_IMAGE = 40 * 1024
        private val ID = Regex("[A-Za-z0-9_-]{11}")

        /** Une vidéo aux valeurs vérifiées, ou null si l'identifiant ou le titre ne convient pas. */
        fun of(id: String?, title: String?, channel: String?, position: Long, duration: Long, leftAt: Long, now: Long): ResumeVideo? {
            if (id == null || !ID.matches(id)) return null
            val cleanTitle = clean(title)
            if (cleanTitle.isEmpty()) return null
            val total = duration.coerceAtLeast(0)
            val at = position.coerceAtLeast(0).let { if (total > 0) it.coerceAtMost(total) else it }
            // Une heure absente ou dans le futur ne doit pas faire passer la vidéo devant Breeze.
            return ResumeVideo(id, cleanTitle, clean(channel), at, total, if (leftAt in 1..now) leftAt else now)
        }

        fun fromJson(json: String, now: Long): ResumeVideo? = try {
            val o = JSONObject(json)
            of(
                o.optString("id"), o.optString("title"), o.optString("channel"),
                o.optLong("position"), o.optLong("duration"), o.optLong("leftAt"), now,
            )
        } catch (e: JSONException) {
            null
        }

        private fun clean(text: String?): String =
            text.orEmpty().map { if (it.isISOControl()) ' ' else it }.joinToString("").trim().take(MAX_TEXT).trim()

        /**
         * Breeze et Cirrus partagent une seule place sur l'accueil. Breeze la garde tant qu'il joue ;
         * en pause, elle revient au plus récent des deux.
         */
        fun takesPlace(video: ResumeVideo?, breezeShown: Boolean, breezePlaying: Boolean, breezePausedAt: Long): Boolean = when {
            video == null -> false
            !breezeShown -> true
            breezePlaying -> false
            else -> video.leftAt > breezePausedAt
        }
    }
}
