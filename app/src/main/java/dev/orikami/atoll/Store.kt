package dev.orikami.atoll

import android.content.Context

/**
 * Sauvegarde locale : disposition (favoris, applis masquées, thème), ville choisie pour la météo
 * et dernière météo reçue. Rien de tout cela ne quitte l'appareil, hormis les coordonnées de la
 * ville envoyées au service météo.
 */
class Store(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("home", Context.MODE_PRIVATE)

    val seeded: Boolean get() = prefs.getBoolean("seeded", false)

    var theme: String?
        get() = prefs.getString("theme", null)
        set(value) {
            prefs.edit().putString("theme", value).apply()
        }

    fun load(): HomeModel {
        val favs = prefs.getString("favorites", "").orEmpty().split('\n').filter { it.isNotBlank() }
        val hidden = prefs.getStringSet("hidden", emptySet()).orEmpty()
        return HomeModel(favs, hidden)
    }

    fun save(model: HomeModel) {
        prefs.edit()
            .putString("favorites", model.favorites.joinToString("\n"))
            .putStringSet("hidden", HashSet(model.hidden))
            .putBoolean("seeded", true)
            .apply()
    }

    /** Montrer sur l'accueil la dernière vidéo laissée en cours dans Cirrus (vrai par défaut). */
    var resumeShown: Boolean
        get() = prefs.getBoolean("resume_shown", true)
        set(value) {
            prefs.edit().putBoolean("resume_shown", value).apply()
        }

    // ---------------------------------------------------------------- météo

    /** La ville de la météo, ou null tant qu'aucune n'est choisie : l'appli ne se connecte alors jamais. */
    var city: City?
        get() {
            val name = prefs.getString("city_name", null) ?: return null
            if (!prefs.contains("city_lat") || !prefs.contains("city_lon")) return null
            return City(
                name,
                prefs.getString("city_region", "").orEmpty(),
                prefs.getFloat("city_lat", 0f).toDouble(),
                prefs.getFloat("city_lon", 0f).toDouble(),
            )
        }
        set(value) {
            val edit = prefs.edit().remove("weather_json").remove("weather_at")
            if (value == null) {
                edit.remove("city_name").remove("city_region").remove("city_lat").remove("city_lon")
            } else {
                edit.putString("city_name", value.name)
                    .putString("city_region", value.region)
                    .putFloat("city_lat", value.lat.toFloat())
                    .putFloat("city_lon", value.lon.toFloat())
            }
            edit.apply()
        }

    /** Pastille météo au milieu du haut de l'écran (vrai) ou à côté de l'heure (faux, par défaut). */
    var weatherCentered: Boolean
        get() = prefs.getBoolean("weather_centered", false)
        set(value) {
            prefs.edit().putBoolean("weather_centered", value).apply()
        }

    val weatherJson: String? get() = prefs.getString("weather_json", null)

    val weatherAt: Long get() = prefs.getLong("weather_at", 0L)

    fun saveWeather(json: String, at: Long) {
        prefs.edit().putString("weather_json", json).putLong("weather_at", at).apply()
    }
}
