package dev.orikami.atoll

import android.os.Handler
import android.os.Looper
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * Va chercher la météo chez Open-Meteo et la garde pour l'afficher tout de suite au retour sur
 * l'accueil. C'est le seul endroit de l'appli qui se connecte à Internet, et seulement une fois
 * qu'une ville a été choisie.
 */
class WeatherRepo(private val store: Store, private val onChange: () -> Unit) {

    private val main = Handler(Looper.getMainLooper())
    private var busy = false
    private var lastTryAt = 0L
    private var parsedAt = 0L
    private var parsed: Weather? = null

    /** Vrai quand la dernière tentative a échoué et qu'il n'y a rien d'assez récent à montrer. */
    var failed = false
        private set

    /** La météo à afficher, ou null s'il n'y en a pas d'assez récente. */
    fun current(): Weather? {
        val at = store.weatherAt
        if (!Freshness.usable(System.currentTimeMillis(), at)) return null
        if (at != parsedAt) {
            parsed = store.weatherJson?.let { WeatherApi.parseForecast(it) }
            parsedAt = at
        }
        return parsed
    }

    /** Redemande la météo si elle a plus de 30 minutes, ou tout de suite avec [force]. */
    fun refresh(force: Boolean) {
        val city = store.city ?: return
        val now = System.currentTimeMillis()
        if (busy) return
        if (!force && !Freshness.shouldFetch(now, store.weatherAt, lastTryAt)) return
        busy = true
        lastTryAt = now
        Thread {
            val body = get(WeatherApi.forecastUrl(city.lat, city.lon))
            val ok = body != null && WeatherApi.parseForecast(body) != null
            main.post {
                busy = false
                // La ville a pu changer pendant l'appel : sa réponse ne vaut plus rien.
                if (store.city == city) {
                    if (ok) store.saveWeather(body!!, now)
                    failed = !ok
                    onChange()
                }
            }
        }.start()
    }

    /** Cherche les villes par nom ou code postal. [done] reçoit null si la connexion a échoué. */
    fun search(query: CityQuery, language: String, country: String, done: (List<City>?) -> Unit) {
        Thread {
            val body = get(WeatherApi.searchUrl(query, language))
            val cities = body?.let { WeatherApi.parseSearch(it, query, country) }
            main.post { done(cities) }
        }.start()
    }

    /** Oublie l'état en mémoire après un changement de ville. */
    fun reset() {
        lastTryAt = 0L
        parsedAt = 0L
        parsed = null
        failed = false
    }

    private fun get(url: String): String? {
        if (!WeatherApi.allowed(url)) return null
        var connection: HttpsURLConnection? = null
        return try {
            connection = URL(url).openConnection() as HttpsURLConnection
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.setRequestProperty("User-Agent", "Atoll")
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode != 200) return null
            connection.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > MAX_BYTES) return null
                }
                out.toString("UTF-8")
            }
        } catch (e: IOException) {
            null
        } catch (e: RuntimeException) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        private const val TIMEOUT_MS = 8000
        private const val MAX_BYTES = 256 * 1024
    }
}
