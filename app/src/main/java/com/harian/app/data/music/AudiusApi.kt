package com.harian.app.data.music

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Musik online legal dari Audius (https://docs.audius.org).
 * Audius adalah platform musik terdesentralisasi: lagu diunggah oleh artis sendiri
 * dan API publiknya gratis tanpa API key. Tidak ada scraping atau DRM bypass.
 */
object AudiusApi {
    private const val APP_NAME = "harian"
    private const val DISCOVERY_URL = "https://api.audius.co"

    private val fallbackHosts = listOf(
        "https://discoveryprovider.audius.co",
        "https://discoveryprovider2.audius.co",
        "https://discoveryprovider3.audius.co"
    )

    private val json = Json { ignoreUnknownKeys = true }
    @Volatile private var cachedHost: String? = null

    suspend fun resolveHost(): String? = withContext(Dispatchers.IO) {
        cachedHost?.let { return@withContext it }
        val discovered = httpGet(DISCOVERY_URL)?.let { body ->
            runCatching {
                json.parseToJsonElement(body).jsonObject["data"]?.jsonArray
                    ?.mapNotNull { it.jsonPrimitive.content.takeIf { url -> url.startsWith("http") } }
            }.getOrNull()
        }
        val host = discovered?.firstOrNull()?.trimEnd('/')
            ?: fallbackHosts.firstOrNull { httpGet("$it/v1/tracks/trending?app_name=$APP_NAME&limit=1") != null }
        cachedHost = host
        host
    }

    fun streamUrl(trackId: String): String {
        val host = cachedHost ?: DISCOVERY_URL
        return "$host/v1/tracks/$trackId/stream?app_name=$APP_NAME"
    }

    suspend fun trending(limit: Int = 25): Result<List<OnlineTrack>> = load(
        path = "/v1/tracks/trending?app_name=$APP_NAME&limit=$limit"
    )

    suspend fun search(query: String, limit: Int = 20): Result<List<OnlineTrack>> = load(
        path = "/v1/tracks/search?app_name=$APP_NAME&query=${URLEncoder.encode(query, "UTF-8")}&limit=$limit"
    )

    private suspend fun load(path: String): Result<List<OnlineTrack>> = withContext(Dispatchers.IO) {
        val host = resolveHost() ?: return@withContext Result.failure(IllegalStateException("Tidak dapat menghubungi Audius."))
        val body = httpGet("$host$path")
            ?: return@withContext Result.failure(IllegalStateException("Gagal memuat musik online. Periksa koneksi internet."))
        val tracks = runCatching {
            val data = json.parseToJsonElement(body).jsonObject["data"]?.jsonArray ?: return@runCatching emptyList()
            data.mapNotNull { element ->
                val obj = element as? JsonObject ?: return@mapNotNull null
                parseTrack(obj)
            }
        }
        tracks.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(IllegalStateException("Format respons musik tidak dikenali.")) }
        )
    }

    private fun parseTrack(obj: JsonObject): OnlineTrack? {
        val id = obj["id"]?.jsonPrimitive?.content ?: return null
        val title = obj["title"]?.jsonPrimitive?.content ?: return null
        if (obj["is_streamable"]?.jsonPrimitive?.content == "false") return null
        val artist = obj["user"]?.jsonObject?.get("name")?.jsonPrimitive?.content
            ?: obj["user"]?.jsonObject?.get("handle")?.jsonPrimitive?.content
            ?: "Artis Audius"
        val artwork = obj["artwork"]?.jsonObject?.let { art ->
            listOf("480x480", "1000x1000", "150x150").firstNotNullOfOrNull { size ->
                art[size]?.jsonPrimitive?.content
            }
        }
        val duration = obj["duration"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L
        return OnlineTrack(
            id = id,
            title = title,
            artist = artist,
            artworkUrl = artwork,
            durationMs = duration * 1000L,
            streamUrl = streamUrl(id)
        )
    }

    private fun httpGet(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 12_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}

data class OnlineTrack(
    val id: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val durationMs: Long,
    val streamUrl: String
) {
    companion object {
        val EMPTY = OnlineTrack("", "", "", null, 0L, "")
    }
}
