package com.example.gotravel.common

import android.content.Context
import android.util.Log
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Загрузка обложек GoTravel через Coil.
 *
 * Каталог хранит обложки на picsum.photos, который в ряде регионов отвечает
 * «Geoblocked». Поэтому для URL вида https://picsum.photos/seed/<seed>/<w>/<h>
 * перехватчик находит реальную фотографию места в Wikimedia (Wikipedia
 * pageimages, запасной вариант — поиск по Commons) и отдаёт её Coil.
 * Готовые картинки кешируются Coil на диске по исходному URL, так что
 * повторные показы работают без сети.
 */
private const val TAG = "GotravelImages"
private const val USER_AGENT = "GoTravelAndroid/1.0 (educational travel app; photo loader)"

object GotravelImages {
    @Volatile
    private var instance: ImageLoader? = null

    fun loader(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: build(context.applicationContext).also { instance = it }
        }

    private fun build(context: Context): ImageLoader {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(PhotoResolverInterceptor())
            .build()

        return ImageLoader.Builder(context)
            .okHttpClient(client)
            .crossfade(280)
            .memoryCache {
                MemoryCache.Builder(context)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("gotravel_photos"))
                    .maxSizeBytes(160L * 1024 * 1024)
                    .build()
            }
            .build()
    }
}

private class PhotoResolverInterceptor : okhttp3.Interceptor {

    private val resolved = ConcurrentHashMap<String, String>()
    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    override fun intercept(chain: okhttp3.Interceptor.Chain): Response {
        val request = chain.request()
        val host = request.url.host.lowercase()
        if (host != "picsum.photos" && host != "fastly.picsum.photos") {
            return chain.proceed(request)
        }

        val target = resolveTarget(request.url)
        if (target.isNullOrBlank()) {
            // Не смогли найти замену — пусть Coil покажет запасную иллюстрацию.
            return chain.proceed(request)
        }

        val replacement = request.newBuilder()
            .url(target)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "image/*")
            .build()
        return try {
            chain.proceed(replacement)
        } catch (e: Exception) {
            Log.w(TAG, "Photo request failed: ${e.message}")
            chain.proceed(request)
        }
    }

    private fun resolveTarget(url: HttpUrl): String? {
        val segments = url.pathSegments
        val seedIndex = segments.indexOf("seed")
        if (seedIndex == -1 || segments.size <= seedIndex + 1) return null
        val seed = segments[seedIndex + 1]
        val width = segments.getOrNull(seedIndex + 3)?.toIntOrNull() ?: 800
        resolved[seed]?.let { return it }

        val place = seedToPlace(seed) ?: return null
        val photo = lookupWikipedia(place, width) ?: lookupCommons(place, width)
        if (photo == null) return null
        resolved[seed] = photo
        return photo
    }

    /** "ZW:Harare" / "tour-ZW:Harare" -> "Harare" */
    private fun seedToPlace(seed: String): String? {
        var value = seed.trim()
        if (value.startsWith("tour-", ignoreCase = true)) {
            value = value.substring(5).trim()
        }
        val tail = value.substringAfterLast(':').trim()
        return (if (tail.isNotBlank()) tail else value).ifBlank { null }
    }

    private fun lookupWikipedia(place: String, width: Int): String? {
        val thumbWidth = width.coerceIn(320, 960)
        for (lang in listOf("en", "ru")) {
            val url = "https://$lang.wikipedia.org/w/api.php".toHttpUrlOrNull()
                ?.newBuilder()
                ?.addQueryParameter("action", "query")
                ?.addQueryParameter("format", "json")
                ?.addQueryParameter("prop", "pageimages")
                ?.addQueryParameter("piprop", "thumbnail|name")
                ?.addQueryParameter("pithumbsize", thumbWidth.toString())
                ?.addQueryParameter("redirects", "1")
                ?.addQueryParameter("titles", place)
                ?.build() ?: continue

            val pages = getJson(url)?.optJSONObject("query")?.optJSONObject("pages") ?: continue
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                if (page.optInt("pageid", -1) <= 0) continue
                val imageName = page.optString("pageimage").lowercase()
                if (isNonPhoto(imageName)) continue
                val source = page.optJSONObject("thumbnail")?.optString("source").orEmpty()
                // Ссылку из API отдаём как есть: подмена ширины в Wikimedia
                // часто даёт 400 Bad Request, поэтому не переписываем URL.
                if (source.isNotBlank()) return source
            }
        }
        return null
    }

    private fun lookupCommons(place: String, width: Int): String? {
        val url = "https://commons.wikimedia.org/w/api.php".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("action", "query")
            ?.addQueryParameter("format", "json")
            ?.addQueryParameter("generator", "search")
            ?.addQueryParameter("gsrsearch", "$place travel")
            ?.addQueryParameter("gsrnamespace", "6")
            ?.addQueryParameter("gsrlimit", "4")
            ?.addQueryParameter("prop", "imageinfo")
            ?.addQueryParameter("iiprop", "url")
            ?.addQueryParameter("iiurlwidth", width.coerceIn(320, 960).toString())
            ?.build() ?: return null

        val pages = getJson(url)?.optJSONObject("query")?.optJSONObject("pages") ?: return null
        val keys = pages.keys()
        while (keys.hasNext()) {
            val page = pages.optJSONObject(keys.next()) ?: continue
            val title = page.optString("title")
            if (isNonPhoto(title.lowercase())) continue
            val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
            val candidate = info.optString("thumburl").ifBlank { info.optString("url") }
            if (candidate.isNotBlank()) return candidate
        }
        return null
    }

    private fun isNonPhoto(name: String): Boolean {
        if (name.isBlank()) return false
        val badExtensions = listOf(".svg", ".gif", ".ogg", ".webm", ".pdf")
        if (badExtensions.any { name.endsWith(it) }) return true
        val badWords = listOf(
            "flag", "map", "locator", "seal", "coat_of_arms", "coat of arms",
            "emblem", "logo", "banner", "icon", "diagram"
        )
        return badWords.any { name.contains(it) }
    }

    private fun getJson(url: HttpUrl): JSONObject? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()
        return try {
            apiClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                JSONObject(response.body.string())
            }
        } catch (e: Exception) {
            Log.w(TAG, "Wiki lookup failed: ${e.message}")
            null
        }
    }
}
