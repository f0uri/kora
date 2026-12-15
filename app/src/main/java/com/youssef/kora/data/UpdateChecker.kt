package com.youssef.kora.data

import com.youssef.kora.data.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request

/**
 * Over-the-air updates the way his other apps do it: the published release is the source of truth,
 * and a newer version shows a quiet banner that opens the APK.
 */
class UpdateChecker(
    private val endpoint: String = DEFAULT_ENDPOINT,
) {

    data class Update(val versionName: String, val apkUrl: String)

    suspend fun check(currentVersion: String): Update? = withContext(Dispatchers.IO) {
        val age = System.currentTimeMillis() - cachedAt
        if (cachedAt > 0 && age in 0 until CACHE_MILLIS) return@withContext cached
        try {
            val request = Request.Builder()
                .url(endpoint)
                .header("User-Agent", Http.USER_AGENT)
                .header("Accept", "application/vnd.github+json")
                .build()
            val body = Http.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                response.body?.string().orEmpty()
            }
            if (body.isBlank()) return@withContext null
            val root = Json.parseToJsonElement(body).jsonObject
            val tag = root["tag_name"]?.jsonPrimitive?.content ?: return@withContext null
            val apk = root["assets"]?.jsonArray
                ?.firstOrNull { asset ->
                    asset.jsonObject["name"]?.jsonPrimitive?.content?.endsWith(".apk") == true
                }
                ?.jsonObject?.get("browser_download_url")?.jsonPrimitive?.content
                ?: return@withContext null
            val version = tag.removePrefix("v").trim()
            val found = if (isNewer(version, currentVersion)) Update(version, apk) else null
            cached = found
            cachedAt = System.currentTimeMillis()
            found
        } catch (failure: Throwable) {
            null
        }
    }

    companion object {
        const val DEFAULT_ENDPOINT = "https://api.github.com/repos/f0uri/kora/releases/latest"

        /** One request per six hours at most, shared by every screen that asks. */
        private const val CACHE_MILLIS = 6 * 60 * 60 * 1000L

        @Volatile
        private var cachedAt: Long = 0L

        @Volatile
        private var cached: Update? = null

        fun isNewer(candidate: String, current: String): Boolean {
            val a = parts(candidate)
            val b = parts(current)
            for (index in 0 until maxOf(a.size, b.size)) {
                val left = a.getOrElse(index) { 0 }
                val right = b.getOrElse(index) { 0 }
                if (left != right) return left > right
            }
            return false
        }

        private fun parts(version: String): List<Int> = version
            .trim()
            .removePrefix("v")
            .split('.', '-', '+')
            .mapNotNull { piece -> piece.takeWhile { it.isDigit() }.toIntOrNull() }
    }
}
