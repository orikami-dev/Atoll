package dev.orikami.atoll

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToInt

/** Temps qu'il fait maintenant. Températures en °C, vent en km/h, humidité en %. */
data class WeatherNow(
    val temp: Double,
    val feels: Double,
    val humidity: Int,
    val code: Int,
    val isDay: Boolean,
    val wind: Double,
)

/** Prévision d'un jour. [rain] est la probabilité de pluie en %, ou -1 si elle manque. */
data class WeatherDay(val date: String, val code: Int, val min: Double, val max: Double, val rain: Int)

data class Weather(val now: WeatherNow, val days: List<WeatherDay>)

/** Ville choisie par l'utilisateur. [region] précise laquelle (« Île-de-France, France »). */
data class City(val name: String, val region: String, val lat: Double, val lon: Double)

/**
 * Ce que l'utilisateur a tapé pour trouver sa ville : un nom, un code postal (« 44000 »), ou les
 * deux (« 44000 Nantes »). Avec un code postal, c'est lui qui part au service ; le nom sert à trier.
 */
data class CityQuery(val name: String, val postcode: String?) {
    /** Le texte envoyé au service. */
    val term: String get() = postcode ?: name

    companion object {
        private val CODE = Regex("(?<![0-9])[0-9]{4,6}(?![0-9])")

        fun of(input: String): CityQuery {
            val text = input.trim().replace(Regex("\\s+"), " ")
            // « 44 000 » : un code écrit avec une espace reste un code.
            val joined = if (Regex("[0-9]{2} [0-9]{3}").matches(text)) text.replace(" ", "") else text
            val code = CODE.find(joined) ?: return CityQuery(joined, null)
            val rest = joined.removeRange(code.range).trim(' ', ',', '-', '(', ')')
            return CityQuery(rest, code.value)
        }
    }
}

/** Codes météo de l'OMM, tels qu'Open-Meteo les renvoie, traduits en icône et en libellé. */
object WeatherCodes {
    enum class Kind { CLEAR, PARTLY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, THUNDER }

    fun kind(code: Int): Kind = when (code) {
        0, 1 -> Kind.CLEAR
        2 -> Kind.PARTLY
        45, 48 -> Kind.FOG
        51, 53, 55, 56, 57 -> Kind.DRIZZLE
        61, 63, 65, 66, 67, 80, 81, 82 -> Kind.RAIN
        71, 73, 75, 77, 85, 86 -> Kind.SNOW
        95, 96, 99 -> Kind.THUNDER
        else -> Kind.CLOUDY
    }

    fun icon(code: Int, isDay: Boolean): Int = when (kind(code)) {
        Kind.CLEAR -> if (isDay) R.drawable.ic_wx_sun else R.drawable.ic_wx_moon
        Kind.PARTLY -> if (isDay) R.drawable.ic_wx_partly_day else R.drawable.ic_wx_partly_night
        Kind.CLOUDY -> R.drawable.ic_wx_cloud
        Kind.FOG -> R.drawable.ic_wx_fog
        Kind.DRIZZLE -> R.drawable.ic_wx_drizzle
        Kind.RAIN -> R.drawable.ic_wx_rain
        Kind.SNOW -> R.drawable.ic_wx_snow
        Kind.THUNDER -> R.drawable.ic_wx_thunder
    }

    fun label(code: Int): Int = when (code) {
        0 -> R.string.wx_clear
        1 -> R.string.wx_mostly_clear
        2 -> R.string.wx_partly
        45 -> R.string.wx_fog
        48 -> R.string.wx_rime_fog
        51, 53, 55 -> R.string.wx_drizzle
        56, 57 -> R.string.wx_freezing_drizzle
        61 -> R.string.wx_rain_light
        63 -> R.string.wx_rain
        65 -> R.string.wx_rain_heavy
        66, 67 -> R.string.wx_freezing_rain
        71 -> R.string.wx_snow_light
        73 -> R.string.wx_snow
        75 -> R.string.wx_snow_heavy
        77 -> R.string.wx_snow_grains
        80, 81 -> R.string.wx_showers
        82 -> R.string.wx_showers_heavy
        85, 86 -> R.string.wx_snow_showers
        95 -> R.string.wx_thunder
        96, 99 -> R.string.wx_thunder_hail
        else -> R.string.wx_overcast
    }
}

/**
 * Les deux seules adresses que l'appli appelle, toutes deux chez Open-Meteo : la prévision d'un
 * point et la recherche d'une ville par son nom. Aucune clé, aucun compte, aucun identifiant.
 */
object WeatherApi {

    /** Coordonnées arrondies au centième de degré (environ 1 km) : assez pour la météo d'une ville. */
    fun coord(v: Double): String = String.format(Locale.US, "%.2f", v)

    fun forecastUrl(lat: Double, lon: Double): String =
        "https://api.open-meteo.com/v1/forecast?latitude=${coord(lat)}&longitude=${coord(lon)}" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,is_day,wind_speed_10m" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&timezone=auto&forecast_days=4"

    fun searchUrl(query: CityQuery, language: String): String {
        val lang = if (Regex("[a-z]{2}").matches(language)) language else "en"
        return "https://geocoding-api.open-meteo.com/v1/search?name=" +
            URLEncoder.encode(query.term, "UTF-8") +
            // Un même code postal peut couvrir une vingtaine de communes, et exister dans d'autres pays.
            "&count=${if (query.postcode == null) 8 else 40}&language=$lang&format=json"
    }

    /** Vrai seulement pour une adresse https d'Open-Meteo : toute autre destination est refusée. */
    fun allowed(url: String): Boolean {
        val rest = url.removePrefix("https://")
        if (rest.length == url.length) return false
        val host = rest.substringBefore('/').substringBefore('?')
        return host == "api.open-meteo.com" || host == "geocoding-api.open-meteo.com"
    }

    /** Lit la réponse de la prévision. Rend null si elle est incomplète ou illisible. */
    fun parseForecast(json: String): Weather? = try {
        val root = JSONObject(json)
        val cur = root.getJSONObject("current")
        val now = WeatherNow(
            temp = cur.getDouble("temperature_2m"),
            feels = cur.optDouble("apparent_temperature", cur.getDouble("temperature_2m")),
            humidity = cur.optInt("relative_humidity_2m", -1),
            code = cur.getInt("weather_code"),
            isDay = cur.optInt("is_day", 1) != 0,
            wind = cur.optDouble("wind_speed_10m", 0.0),
        )
        val days = ArrayList<WeatherDay>()
        val daily = root.optJSONObject("daily")
        if (daily != null) {
            val time = daily.getJSONArray("time")
            val codes = daily.getJSONArray("weather_code")
            val max = daily.getJSONArray("temperature_2m_max")
            val min = daily.getJSONArray("temperature_2m_min")
            val rain = daily.optJSONArray("precipitation_probability_max")
            for (i in 0 until time.length()) {
                if (codes.isNull(i) || max.isNull(i) || min.isNull(i)) continue
                days += WeatherDay(time.getString(i), codes.getInt(i), min.getDouble(i), max.getDouble(i), intAt(rain, i))
            }
        }
        Weather(now, days)
    } catch (e: JSONException) {
        null
    }

    private fun intAt(array: JSONArray?, i: Int): Int =
        if (array == null || i >= array.length() || array.isNull(i)) -1 else array.optInt(i, -1)

    private class Found(val city: City, val exact: Boolean, val named: Boolean, val local: Boolean)

    /**
     * Lit la réponse de la recherche de ville. Liste vide si rien n'est trouvé. Pour un code postal,
     * ne garde que les communes qui le portent vraiment, celles du pays [country] (« FR ») d'abord.
     */
    fun parseSearch(json: String, query: CityQuery, country: String): List<City> = try {
        val results = JSONObject(json).optJSONArray("results")
        val out = ArrayList<Found>()
        if (results != null) {
            for (i in 0 until results.length()) {
                val r = results.getJSONObject(i)
                val name = r.optString("name")
                if (name.isEmpty() || r.isNull("latitude") || r.isNull("longitude")) continue
                val region = listOf(r.optString("admin1"), r.optString("country"))
                    .filter { it.isNotEmpty() && it != name }
                    .joinToString(", ")
                val codes = postcodes(r.optJSONArray("postcodes"))
                val exact = query.postcode != null && query.postcode in codes
                // Le code tapé, ou celui de la commune si elle n'en a qu'un : utile entre homonymes.
                val shown = if (exact) query.postcode else codes.singleOrNull()
                out += Found(
                    City(
                        name,
                        listOfNotNull(shown, region.ifEmpty { null }).joinToString(" · "),
                        r.getDouble("latitude"),
                        r.getDouble("longitude"),
                    ),
                    exact,
                    query.name.isNotEmpty() && name.startsWith(query.name, ignoreCase = true),
                    r.optString("country_code").equals(country, ignoreCase = true),
                )
            }
        }
        if (query.postcode == null) {
            out.map { it.city }
        } else {
            out.filter { it.exact }.ifEmpty { out }
                .sortedWith(compareByDescending<Found> { it.local }.thenByDescending { it.named })
                .map { it.city }
        }
    } catch (e: JSONException) {
        emptyList()
    }

    /** Les codes postaux d'une commune, sans les codes CEDEX réservés aux entreprises. */
    private fun postcodes(array: JSONArray?): List<String> =
        if (array == null) emptyList() else (0 until array.length()).map { array.optString(it) }.filter { ' ' !in it }
}

/** Quand redemander la météo, et jusqu'à quand une réponse gardée reste affichable. */
object Freshness {
    const val REFRESH_MS = 30 * 60_000L
    const val RETRY_MS = 5 * 60_000L
    const val KEEP_MS = 3 * 3_600_000L

    /** [fetchedAt] et [lastTryAt] valent 0 tant qu'il n'y a rien eu. Une horloge reculée force la relecture. */
    fun shouldFetch(now: Long, fetchedAt: Long, lastTryAt: Long): Boolean {
        val stale = fetchedAt == 0L || now < fetchedAt || now - fetchedAt >= REFRESH_MS
        val mayTry = lastTryAt == 0L || now < lastTryAt || now - lastTryAt >= RETRY_MS
        return stale && mayTry
    }

    fun usable(now: Long, fetchedAt: Long): Boolean = fetchedAt != 0L && now >= fetchedAt && now - fetchedAt < KEEP_MS
}

/** Mise en forme des valeurs affichées. */
object WeatherText {
    /** « 9° », arrondi au degré ; jamais « -0° ». */
    fun degrees(v: Double): String {
        val r = v.roundToInt()
        return "$r°"
    }

    fun wind(v: Double): String = "${v.roundToInt()} km/h"

    fun percent(v: Int): String = if (v < 0) "–" else "$v %"
}
