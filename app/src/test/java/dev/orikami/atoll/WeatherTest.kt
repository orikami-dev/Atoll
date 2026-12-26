package dev.orikami.atoll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherTest {

    /** Réponse réelle d'Open-Meteo (Paris, 19 décembre 2026), relevée telle quelle. */
    private val forecast = """{"latitude":48.853382,"longitude":2.355208,"generationtime_ms":0.81,"utc_offset_seconds":3600,"timezone":"Europe/Paris","timezone_abbreviation":"GMT+1","elevation":46.0,"current_units":{"time":"iso8601","interval":"seconds","temperature_2m":"°C","apparent_temperature":"°C","relative_humidity_2m":"%","weather_code":"wmo code","is_day":"","wind_speed_10m":"km/h"},"current":{"time":"2026-12-19T21:45","interval":900,"temperature_2m":9.6,"apparent_temperature":6.0,"relative_humidity_2m":74,"weather_code":3,"is_day":0,"wind_speed_10m":16.7},"daily_units":{"time":"iso8601","weather_code":"wmo code","temperature_2m_max":"°C","temperature_2m_min":"°C","precipitation_probability_max":"%"},"daily":{"time":["2026-12-19","2026-12-20","2026-12-21","2026-12-22"],"weather_code":[80,80,80,61],"temperature_2m_max":[12.0,9.4,9.3,7.6],"temperature_2m_min":[8.3,8.6,5.9,5.0],"precipitation_probability_max":[100,88,100,92]}}"""

    private val search = """{"results":[{"id":2988507,"name":"Paris","latitude":48.85341,"longitude":2.3488,"elevation":42.0,"feature_code":"PPLC","country_code":"FR","timezone":"Europe/Paris","population":2138551,"country":"France","admin1":"Île-de-France","admin2":"Département de Paris"},{"id":4717560,"name":"Paris","latitude":33.66094,"longitude":-95.55551,"country_code":"US","country":"États-Unis","admin1":"Texas"}],"generationtime_ms":0.13}"""

    @Test fun `la prévision donne le temps actuel et les jours`() {
        val w = WeatherApi.parseForecast(forecast)!!
        assertEquals(WeatherNow(9.6, 6.0, 74, 3, false, 16.7), w.now)
        assertEquals(4, w.days.size)
        assertEquals(WeatherDay("2026-12-19", 80, 8.3, 12.0, 100), w.days[0])
        assertEquals(WeatherDay("2026-12-22", 61, 5.0, 7.6, 92), w.days[3])
    }

    @Test fun `une probabilité de pluie absente ne fait pas échouer la lecture`() {
        val json = forecast.replace("[100,88,100,92]", "[null,88,null,92]")
        val w = WeatherApi.parseForecast(json)!!
        assertEquals(listOf(-1, 88, -1, 92), w.days.map { it.rain })
    }

    @Test fun `une réponse illisible ou incomplète rend null`() {
        assertNull(WeatherApi.parseForecast("<html>erreur</html>"))
        assertNull(WeatherApi.parseForecast("""{"error":true,"reason":"Latitude must be in range"}"""))
        assertNull(WeatherApi.parseForecast(""))
    }

    @Test fun `la recherche liste les villes avec leur région`() {
        val cities = WeatherApi.parseSearch(search, CityQuery.of("Paris"), "FR")
        assertEquals(2, cities.size)
        assertEquals(City("Paris", "Île-de-France, France", 48.85341, 2.3488), cities[0])
        assertEquals("Texas, États-Unis", cities[1].region)
    }

    @Test fun `une recherche sans résultat rend une liste vide`() {
        assertTrue(WeatherApi.parseSearch("""{"generationtime_ms":0.2}""", CityQuery.of("x"), "FR").isEmpty())
        assertTrue(WeatherApi.parseSearch("pas du json", CityQuery.of("x"), "FR").isEmpty())
    }

    @Test fun `l'adresse de prévision arrondit les coordonnées et ne porte rien d'autre`() {
        val url = WeatherApi.forecastUrl(48.853412345, 2.348812345)
        assertTrue(url.startsWith("https://api.open-meteo.com/v1/forecast?latitude=48.85&longitude=2.35&"))
        assertFalse(url.contains("48.853"))
        assertTrue(url.endsWith("&timezone=auto&forecast_days=4"))
        assertEquals("-0.13", WeatherApi.coord(-0.1278))
    }

    @Test fun `l'adresse de recherche encode le nom saisi`() {
        val url = WeatherApi.searchUrl(CityQuery.of("  Saint-Étienne & co "), "fr")
        assertEquals(
            "https://geocoding-api.open-meteo.com/v1/search?name=Saint-%C3%89tienne+%26+co&count=8&language=fr&format=json",
            url,
        )
        assertTrue(WeatherApi.searchUrl(CityQuery.of("Nantes"), "fr&x=1").contains("&language=en&"))
    }

    @Test fun `seules les adresses https d'Open-Meteo sont permises`() {
        assertTrue(WeatherApi.allowed(WeatherApi.forecastUrl(1.0, 2.0)))
        assertTrue(WeatherApi.allowed(WeatherApi.searchUrl(CityQuery.of("Nantes"), "fr")))
        assertFalse(WeatherApi.allowed("http://api.open-meteo.com/v1/forecast"))
        assertFalse(WeatherApi.allowed("https://api.open-meteo.com.exemple.net/v1/forecast"))
        assertFalse(WeatherApi.allowed("https://exemple.net/?u=https://api.open-meteo.com/"))
        assertFalse(WeatherApi.allowed("https://user@api.open-meteo.com/"))
    }

    @Test fun `chaque code a son genre de temps`() {
        assertEquals(WeatherCodes.Kind.CLEAR, WeatherCodes.kind(0))
        assertEquals(WeatherCodes.Kind.PARTLY, WeatherCodes.kind(2))
        assertEquals(WeatherCodes.Kind.CLOUDY, WeatherCodes.kind(3))
        assertEquals(WeatherCodes.Kind.FOG, WeatherCodes.kind(48))
        assertEquals(WeatherCodes.Kind.DRIZZLE, WeatherCodes.kind(55))
        assertEquals(WeatherCodes.Kind.RAIN, WeatherCodes.kind(81))
        assertEquals(WeatherCodes.Kind.SNOW, WeatherCodes.kind(86))
        assertEquals(WeatherCodes.Kind.THUNDER, WeatherCodes.kind(99))
        assertEquals(WeatherCodes.Kind.CLOUDY, WeatherCodes.kind(1234))
    }

    @Test fun `le ciel dégagé a une icône de jour et une de nuit`() {
        assertEquals(R.drawable.ic_wx_sun, WeatherCodes.icon(0, isDay = true))
        assertEquals(R.drawable.ic_wx_moon, WeatherCodes.icon(0, isDay = false))
        assertEquals(R.drawable.ic_wx_partly_night, WeatherCodes.icon(2, isDay = false))
        assertEquals(R.drawable.ic_wx_rain, WeatherCodes.icon(63, isDay = false))
        assertEquals(R.string.wx_showers, WeatherCodes.label(80))
        assertEquals(R.string.wx_overcast, WeatherCodes.label(3))
    }

    @Test fun `la météo est redemandée après 30 minutes, pas plus d'une fois toutes les 5 minutes`() {
        val t = 1_000_000_000L
        assertTrue(Freshness.shouldFetch(t, 0, 0))
        assertFalse(Freshness.shouldFetch(t, t - 29 * 60_000, 0))
        assertTrue(Freshness.shouldFetch(t, t - 30 * 60_000, 0))
        assertFalse(Freshness.shouldFetch(t, 0, t - 4 * 60_000))
        assertTrue(Freshness.shouldFetch(t, 0, t - 5 * 60_000))
        // Horloge reculée : on relit plutôt que d'attendre.
        assertTrue(Freshness.shouldFetch(t, t + 60_000, t + 60_000))
    }

    @Test fun `une météo gardée s'affiche trois heures au plus`() {
        val t = 1_000_000_000L
        assertFalse(Freshness.usable(t, 0))
        assertTrue(Freshness.usable(t, t - 2 * 3_600_000))
        assertFalse(Freshness.usable(t, t - 3 * 3_600_000))
        assertFalse(Freshness.usable(t, t + 1))
    }

    @Test fun `les valeurs sont arrondies pour l'affichage`() {
        assertEquals("10°", WeatherText.degrees(9.6))
        assertEquals("0°", WeatherText.degrees(-0.4))
        assertEquals("-3°", WeatherText.degrees(-3.2))
        assertEquals("17 km/h", WeatherText.wind(16.7))
        assertEquals("88 %", WeatherText.percent(88))
        assertEquals("–", WeatherText.percent(-1))
    }

    @Test fun `la saisie accepte un nom, un code postal ou les deux`() {
        assertEquals(CityQuery("Nantes", null), CityQuery.of("  Nantes "))
        assertEquals(CityQuery("", "44000"), CityQuery.of("44000"))
        assertEquals(CityQuery("", "44000"), CityQuery.of("44 000"))
        assertEquals(CityQuery("Nantes", "44000"), CityQuery.of("44000 Nantes"))
        assertEquals(CityQuery("Nantes", "44000"), CityQuery.of("Nantes (44000)"))
        assertEquals(CityQuery("Paris 15", null), CityQuery.of("Paris 15"))
        assertTrue(WeatherApi.searchUrl(CityQuery.of("44000 Nantes"), "fr").contains("?name=44000&count=40&"))
    }

    /** Réponses bâties sur le format d'Open-Meteo : le même code existe dans plusieurs pays. */
    private val carnac = """{"results":[{"name":"Kollam","latitude":8.8811,"longitude":76.5847,"country_code":"IN","postcodes":["563400"],"country":"Inde","admin1":"Kerala"},{"name":"Carnac","latitude":47.5846,"longitude":-3.0785,"country_code":"FR","postcodes":["56340","56342 CEDEX"],"country":"France","admin1":"Bretagne"},{"name":"Buique","latitude":-8.6228,"longitude":-37.1558,"country_code":"BR","postcodes":["56340-000"],"country":"Brésil","admin1":"Pernambouc"},{"name":"Plouharnel","latitude":47.5981,"longitude":-3.1136,"country_code":"FR","postcodes":["56340"],"country":"France","admin1":"Bretagne"}]}"""

    @Test fun `un code postal ne garde que ses communes`() {
        val cities = WeatherApi.parseSearch(carnac, CityQuery.of("56340"), "FR")
        assertEquals(listOf("Carnac", "Plouharnel"), cities.map { it.name })
        assertEquals("56340 · Bretagne, France", cities[0].region)
    }

    @Test fun `un nom tapé avec le code passe en premier`() {
        val cities = WeatherApi.parseSearch(carnac, CityQuery.of("56340 plouharnel"), "FR")
        assertEquals("Plouharnel", cities[0].name)
    }

    @Test fun `les communes du pays de la télé passent avant les autres`() {
        val json = """{"results":[{"name":"Addison","latitude":32.96,"longitude":-96.83,"country_code":"US","postcodes":["75001"],"country":"États-Unis","admin1":"Texas"},{"name":"Paris 01 Louvre","latitude":48.8592,"longitude":2.3417,"country_code":"FR","postcodes":["75001","75021 CEDEX 01"],"country":"France","admin1":"Île-de-France"}]}"""
        assertEquals("Paris 01 Louvre", WeatherApi.parseSearch(json, CityQuery.of("75001"), "FR")[0].name)
        assertEquals("Addison", WeatherApi.parseSearch(json, CityQuery.of("75001"), "US")[0].name)
    }

    @Test fun `sans commune portant le code exact, les réponses proches restent proposées`() {
        assertEquals(4, WeatherApi.parseSearch(carnac, CityQuery.of("5634"), "FR").size)
    }
}
