package com.mejme.yemektarifi.data.image

import android.content.Context
import com.mejme.yemektarifi.domain.repository.ImageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Yemeğin fotoğrafını Vikipedi'den bulur.
 * Tarifte "wiki": ["tr:Mercimek çorbası", "en:Lentil soup"] gibi aday sayfalar yazılır;
 * sırayla denenir, fotoğrafı olan ilk sayfanın görseli kullanılır.
 * Bulunan adres telefonda saklanır, bir daha internete sorulmaz.
 */
class WikiImageRepository(context: Context, private val http: OkHttpClient) : ImageRepository {

    private val prefs = context.getSharedPreferences("wiki_gorsel_onbellek", Context.MODE_PRIVATE)
    private val memory = ConcurrentHashMap<String, String>()

    override suspend fun resolveWikiImage(candidates: List<String>): String? {
        if (candidates.isEmpty()) return null
        val key = candidates.joinToString("|")
        memory[key]?.let { return it }
        prefs.getString(key, null)?.let { memory[key] = it; return it }

        val found = withContext(Dispatchers.IO) { candidates.firstNotNullOfOrNull { fetchThumb(it) } }
        // Bulunamadıysa kaydetmiyoruz: internet yoksa bir sonraki açılışta tekrar dener
        if (found != null) {
            memory[key] = found
            prefs.edit().putString(key, found).apply()
        }
        return found
    }

    /** Tek bir Vikipedi sayfasının küçük resim (thumbnail) adresini getirir */
    private fun fetchThumb(candidate: String): String? = runCatching {
        // "en:Title" -> dil = en ; dil yazılmamışsa Türkçe Vikipedi
        val (lang, title) = if (candidate.length > 3 && candidate[2] == ':') {
            candidate.substring(0, 2) to candidate.substring(3)
        } else {
            "tr" to candidate
        }
        val url = HttpUrl.Builder()
            .scheme("https").host("$lang.wikipedia.org").addPathSegments("w/api.php")
            .addQueryParameter("action", "query")
            .addQueryParameter("format", "json")
            .addQueryParameter("prop", "pageimages")
            .addQueryParameter("piprop", "thumbnail")
            .addQueryParameter("pithumbsize", "800")
            .addQueryParameter("redirects", "1")
            .addQueryParameter("titles", title)
            .build()
        http.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) return@runCatching null
            val pages = JSONObject(r.body?.string().orEmpty()).getJSONObject("query").getJSONObject("pages")
            val keys = pages.keys()
            while (keys.hasNext()) {
                val src = pages.getJSONObject(keys.next()).optJSONObject("thumbnail")?.optString("source")
                if (!src.isNullOrBlank()) return@runCatching src
            }
            null
        }
    }.getOrNull()
}
