package com.deonj.booklet.data.lookup

import com.deonj.booklet.data.db.MetadataSource
import com.deonj.booklet.data.secure.SecretStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CookieJar
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HardcoverClient @Inject constructor(
    httpClient: OkHttpClient,
    private val secrets: SecretStore,
) {
    private val client = httpClient.newBuilder().cookieJar(CookieJar.NO_COOKIES).build()

    val isConfigured: Boolean
        get() = secrets.hasHardcoverToken.value

    suspend fun lookupIsbn(isbn: String): BookLookup? {
        val clean = Isbn.normalize(isbn) ?: throw LookupException("Not a valid ISBN")
        val data = query(ISBN_QUERY, JSONObject().put("isbn", clean))
        val edition = data.optJSONArray("editions")?.optJSONObject(0) ?: return null
        val book = edition.optJSONObject("book") ?: return null
        return toLookup(book, edition, clean)
    }

    suspend fun book(id: String): BookLookup? {
        val numericId = id.toIntOrNull() ?: return null
        val data = query(BOOK_QUERY, JSONObject().put("id", numericId))
        val book = data.optJSONArray("books")?.optJSONObject(0) ?: return null
        return toLookup(book, book.optJSONArray("editions")?.optJSONObject(0), null)
    }

    suspend fun search(text: String, limit: Int = 10): List<SearchHit> {
        val q = text.trim()
        if (q.isEmpty()) return emptyList()
        val data = query(SEARCH_QUERY, JSONObject().put("q", q).put("perPage", limit))
        val results = jsonish(data.optJSONObject("search")?.opt("results")).asObject()
        return results.opt("hits").asArray()
            .mapNotNull { hitFrom(it.asObject().opt("document").asObject()) }
            .take(limit)
    }

    private suspend fun query(query: String, variables: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val token = secrets.hardcoverToken() ?: throw LookupException("No Hardcover API token set")
        val auth = if (token.startsWith("Bearer ", ignoreCase = true)) token else "Bearer $token"
        val payload = JSONObject().put("query", query).put("variables", variables).toString()
        val request = Request.Builder()
            .url(ENDPOINT)
            .header("authorization", auth)
            .header("User-Agent", "Booklet/1.0")
            .post(payload.toRequestBody(JSON_TYPE.toMediaType()))
            .build()
        val (code, body) = try {
            client.newCall(request).execute().use { it.code to it.body?.string().orEmpty() }
        } catch (e: IOException) {
            throw LookupException("Couldn't reach Hardcover: ${e.message ?: e.javaClass.simpleName}")
        }
        if (code == 401 || code == 403) throw LookupException("Hardcover rejected the API token (HTTP $code)")
        if (code !in 200..299) throw LookupException("Hardcover returned HTTP $code")
        val json = try {
            JSONObject(body)
        } catch (e: JSONException) {
            throw LookupException("Hardcover sent a response Booklet couldn't read")
        }
        val errors = json.optJSONArray("errors")
        if (errors != null && errors.length() > 0) {
            val message = errors.optJSONObject(0)?.optString("message").orEmpty().ifBlank { "query failed" }
            throw LookupException("Hardcover: $message")
        }
        json.optJSONObject("data") ?: throw LookupException("Hardcover sent no data")
    }

    private fun toLookup(book: JSONObject, edition: JSONObject?, isbn: String?): BookLookup? {
        val title = GoodreadsParser.cleanText(book.text("title")) ?: return null
        val (series, position) = seriesOf(book)
        return BookLookup(
            source = MetadataSource.HARDCOVER,
            sourceId = idText(book.opt("id")),
            title = title,
            author = authorOf(book.opt("cached_contributors")),
            series = series,
            seriesNumber = position,
            pageCount = toInt(edition?.opt("pages")) ?: toInt(book.opt("pages")),
            synopsis = GoodreadsParser.htmlToText(book.text("description")),
            genre = genreOf(book.opt("cached_tags")),
            coverUrl = book.optJSONObject("image")?.text("url") ?: edition?.optJSONObject("image")?.text("url"),
            isbn = isbn ?: Isbn.normalize(edition?.text("isbn_13")) ?: Isbn.normalize(edition?.text("isbn_10")),
        )
    }

    private fun seriesOf(book: JSONObject): Pair<String?, Double?> {
        for (entry in book.opt("book_series").asArray()) {
            val item = entry.asObject()
            val name = GoodreadsParser.cleanText(item.opt("series").asObject().text("name"))
            if (name != null) return name to toDouble(item.opt("position"))
        }
        return null to null
    }

    private fun authorOf(value: Any?): String? {
        val contributors = jsonish(value).asArray().map { it.asObject() }
        val main = contributors.firstOrNull {
            val role = it.opt("contribution")
            role == null || role == org.json.JSONObject.NULL || role == "Author"
        } ?: contributors.firstOrNull()
        return GoodreadsParser.cleanText(main?.opt("author").asObject().text("name"))
    }

    private fun genreOf(value: Any?): String? =
        jsonish(value).asObject().opt("Genre").asArray().firstNotNullOfOrNull { entry ->
            (entry as? JSONObject)?.text("tag") ?: entry as? String
        }

    private fun hitFrom(document: JSONObject): SearchHit? {
        val title = GoodreadsParser.cleanText(document.text("title")) ?: return null
        val id = idText(document.opt("id")) ?: return null
        val featured = document.opt("featured_series").asObject()
        val featuredName = featured.opt("series").asObject().text("name")
        return SearchHit(
            source = MetadataSource.HARDCOVER,
            ref = id,
            title = title,
            author = document.opt("author_names").asArray().firstOrNull() as? String,
            series = featuredName ?: document.opt("series_names").asArray().firstOrNull() as? String,
            seriesNumber = if (featuredName != null) toDouble(featured.opt("position")) else null,
            coverUrl = document.opt("image").asObject().text("url"),
            year = toInt(document.opt("release_year")),
        )
    }

    private companion object {
        const val ENDPOINT = "https://api.hardcover.app/v1/graphql"
        const val JSON_TYPE = "application/json"
        const val BOOK_FIELDS = "id title pages description cached_contributors cached_tags image { url } book_series { position series { name } }"
        const val EDITION_FIELDS = "isbn_13 isbn_10 pages image { url }"
        const val ISBN_QUERY = "query BookByIsbn(\$isbn: String!) { editions(where: {isbn_13: {_eq: \$isbn}}, limit: 1) { $EDITION_FIELDS book { $BOOK_FIELDS } } }"
        const val BOOK_QUERY = "query BookById(\$id: Int!) { books(where: {id: {_eq: \$id}}, limit: 1) { $BOOK_FIELDS editions(where: {isbn_13: {_is_null: false}}, limit: 1) { $EDITION_FIELDS } } }"
        const val SEARCH_QUERY = "query Search(\$q: String!, \$perPage: Int!) { search(query: \$q, query_type: \"Book\", per_page: \$perPage, page: 1) { results } }"
    }
}