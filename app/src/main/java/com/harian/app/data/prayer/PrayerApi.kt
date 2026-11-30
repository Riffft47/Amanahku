package com.harian.app.data.prayer

import com.harian.app.data.local.entity.PrayerCacheEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate

/**
 * Jadwal sholat dari API publik Aladhan (https://aladhan.com/prayer-times-api).
 * Hasil disimpan ke cache Room agar tetap dapat dilihat saat offline.
 */
object PrayerApi {
    private val json = Json { ignoreUnknownKeys = true }

    val METHODS: Map<Int, String> = mapOf(
        20 to "Kemenag Indonesia",
        4 to "Muslim World League",
        5 to "Umm al-Qura",
        2 to "Egyptian General Authority",
        3 to "ISNA",
        14 to "Malaysia (JAKIM)",
        11 to "Singapore (MUIS)"
    )

    suspend fun fetch(
        method: Int,
        city: String,
        country: String,
        latitude: Double?,
        longitude: Double?,
        date: LocalDate = LocalDate.now()
    ): PrayerCacheEntity? = withContext(Dispatchers.IO) {
        val url = if (latitude != null && longitude != null) {
            "https://api.aladhan.com/v1/timings/${date.dayOfMonth}-${date.monthValue}-${date.year}" +
                "?latitude=$latitude&longitude=$longitude&method=$method"
        } else {
            val c = URLEncoder.encode(city, "UTF-8")
            val co = URLEncoder.encode(country, "UTF-8")
            "https://api.aladhan.com/v1/timingsByCity/${date.dayOfMonth}-${date.monthValue}-${date.year}" +
                "?city=$c&country=$co&method=$method"
        }
        try {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 15000
            }
            if (connection.responseCode != 200) return@withContext null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val timings = json.parseToJsonElement(body).jsonObject["data"]
                ?.jsonObject?.get("timings")?.jsonObject ?: return@withContext null
            fun t(key: String): String = timings[key]?.jsonPrimitive?.content?.take(5) ?: "--:--"
            PrayerCacheEntity(
                dateEpochDay = date.toEpochDay(),
                fajr = t("Fajr"),
                dhuhr = t("Dhuhr"),
                asr = t("Asr"),
                maghrib = t("Maghrib"),
                isha = t("Isha"),
                fetchedAt = System.currentTimeMillis()
            )
        } catch (_: Exception) {
            null
        }
    }

    /** Daftar waktu sholat hari ini dalam urutan. */
    fun timesOf(cache: PrayerCacheEntity): List<Pair<String, String>> = listOf(
        "Subuh" to cache.fajr,
        "Dzuhur" to cache.dhuhr,
        "Ashar" to cache.asr,
        "Maghrib" to cache.maghrib,
        "Isya" to cache.isha
    )

    /** Waktu sholat berikutnya (nama, "HH:mm", millis menuju waktu tersebut). */
    fun nextPrayer(cache: PrayerCacheEntity, now: java.time.LocalDateTime): Triple<String, String, Long>? {
        val date = now.toLocalDate()
        for ((name, hhmm) in timesOf(cache)) {
            val parts = hhmm.split(":")
            if (parts.size != 2) continue
            val time = java.time.LocalTime.of(parts[0].toIntOrNull() ?: 0, parts[1].toIntOrNull() ?: 0)
            val target = java.time.LocalDateTime.of(date, time)
            if (target.isAfter(now)) {
                val millis = java.time.Duration.between(now, target).toMillis()
                return Triple(name, hhmm, millis)
            }
        }
        // Lewat Isya -> Subuh besok (estimasi dari Subuh hari ini + 24 jam)
        val fajrParts = cache.fajr.split(":")
        val fajrTime = java.time.LocalTime.of(fajrParts.getOrNull(0)?.toIntOrNull() ?: 5, fajrParts.getOrNull(1)?.toIntOrNull() ?: 0)
        val target = java.time.LocalDateTime.of(date.plusDays(1), fajrTime)
        val millis = java.time.Duration.between(now, target).toMillis()
        return Triple("Subuh", cache.fajr, millis)
    }
}
