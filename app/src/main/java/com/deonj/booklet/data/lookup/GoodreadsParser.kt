package com.deonj.booklet.data.lookup

import com.deonj.booklet.data.db.MetadataSource
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import org.jsoup.parser.Parser
import java.net.URI
import java.time.Instant
import java.time.ZoneOffset

data class ParsedBook(
    val title: String?,
    val author: String?,
    val series: String?,
    val seriesNumber: Double?,
    val pageCount: Int?,
    val synopsis: String?,
    val genre: String?,
    val coverUrl: String?,
    val isbn: String?,
    val goodreadsUrl: String?,
    val bestEditionUrl: String?,
) {
    val hasGaps: Boolean
        get() = pageCount == null || coverUrl == null || synopsis == null || series == null || seriesNumber == null

    fun fillFrom(other: ParsedBook): ParsedBook = copy(
        title = title ?: other.title,
        author = author ?: other.author,
        series = series ?: other.series,
        seriesNumber = seriesNumber ?: other.seriesNumber,
        pageCount = pageCount ?: other.pageCount,
        synopsis = synopsis ?: other.synopsis,
        genre = genre ?: other.genre,
        coverUrl = coverUrl ?: other.coverUrl,
        isbn = isbn ?: other.isbn,
        goodreadsUrl = goodreadsUrl ?: other.goodreadsUrl,
        bestEditionUrl = bestEditionUrl ?: other.bestEditionUrl,
    )

    fun fillGapsFrom(other: ParsedBook): ParsedBook = copy(
        pageCount = pageCount ?: other.pageCount,
        coverUrl = coverUrl ?: other.coverUrl,
        synopsis = synopsis ?: other.synopsis,
        series = series ?: other.series,
        seriesNumber = seriesNumber ?: other.seriesNumber,
    )
}

object GoodreadsParser {

    const val BASE_URL = "https://www.goodreads.com"

    private val WafMarkers = listOf("awsWafCookieDomainList", "AwsWafIntegration", "gokuProps", "challenge.js")
    private const val PUSH_MARKER = "self.__next_f.push([1,"

    private val NextDataRegex = Regex("""<script id="__NEXT_DATA__" type="application/json">(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
    private val JsonLdRegex = Regex("""<script type="application/ld\+json">(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
    private val RscRowRegex = Regex("""(?:^|\n)([0-9a-f]+):(?=[\[{])""")
    private val RscRefRegex = Regex("""\$[@L]?([0-9a-f]+)""")
    private val BookMarkerRegex = Regex(""""book":\s*\{"__typename":"Book"""")
    private val HtmlRowRegex = Regex("""<tr[^>]*itemtype="http://schema.org/Book"[^>]*>(.*?)</tr>""", RegexOption.DOT_MATCHES_ALL)
    private val HtmlLinkRegex = Regex("""<a[^>]*class="bookTitle"[^>]*href="([^"]+)"""")
    private val HtmlTitleRegex = Regex("""class="bookTitle".*?<span[^>]*itemprop=["']name["'][^>]*>(.*?)</span>""", RegexOption.DOT_MATCHES_ALL)
    private val HtmlAuthorRegex = Regex("""class="authorName".*?<span[^>]*itemprop=["']name["'][^>]*>(.*?)</span>""", RegexOption.DOT_MATCHES_ALL)
    private val HtmlCoverRegex = Regex("""<img[^>]*class="bookCover"[^>]*src="([^"]+)"""")
    private val TagRegex = Regex("""<[^>]+>""")
    private val WhitespaceRegex = Regex("""\s+""")
    private val BrRegex = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
    private val ParagraphEndRegex = Regex("""</p\s*>""", RegexOption.IGNORE_CASE)
    private val SpacesRegex = Regex("""[ \t]+""")
    private val BlankLinesRegex = Regex("""\n{3,}""")
    private val SeriesTitleRegex = Regex("""^(.*?)\s*\(([^()]+?),?\s*#([\d.]+)\)$""")
    private val CoverSizeRegex = Regex("""\._[A-Z0-9_,]+_(?=\.(jpg|jpeg|png|webp)$)""", RegexOption.IGNORE_CASE)
    private val BookIdRegex = Regex("""/book/show/(\d+)""")
    private val HostRegex = Regex("""^(https?://)?(www\.|m\.)?goodreads\.com""", RegexOption.IGNORE_CASE)

    fun isWafChallenge(status: Int?, wafAction: String?, body: String): Boolean {
        val action = wafAction?.lowercase().orEmpty()
        if (action == "challenge" || action == "captcha") return true
        if ((status == 202 || status == 405) && body.length < 20_000) return true
        return body.length < 20_000 && WafMarkers.any { body.contains(it) }
    }

    fun isBookPage(url: String): Boolean =
        runCatching { URI(url).path }.getOrNull()?.contains("/book/show/") == true

    fun normalizeBookUrl(input: String): String? {
        var url = input.trim()
        if (url.startsWith("/")) url = BASE_URL + url
        url = HostRegex.replace(url, BASE_URL)
        if (!url.startsWith(BASE_URL) || !isBookPage(url)) return null
        return url.substringBefore('?').substringBefore('#')
    }

    fun isGoodreadsUrl(text: String): Boolean = normalizeBookUrl(text) != null

    fun goodreadsId(url: String): String? = BookIdRegex.find(url)?.groupValues?.get(1)

    fun toLookup(book: ParsedBook, fallbackIsbn: String? = null): BookLookup? {
        val title = book.title ?: return null
        return BookLookup(
            source = MetadataSource.GOODREADS,
            sourceId = book.goodreadsUrl?.let(::goodreadsId),
            title = title,
            author = book.author,
            series = book.series,
            seriesNumber = book.seriesNumber,
            pageCount = book.pageCount,
            synopsis = book.synopsis,
            genre = book.genre,
            coverUrl = book.coverUrl,
            isbn = book.isbn ?: fallbackIsbn,
        )
    }

    fun toSearchHit(book: ParsedBook): SearchHit? {
        val title = book.title ?: return null
        val url = book.goodreadsUrl ?: return null
        return SearchHit(
            source = MetadataSource.GOODREADS,
            ref = url,
            title = title,
            author = book.author,
            series = book.series,
            seriesNumber = book.seriesNumber,
            coverUrl = book.coverUrl,
            year = null,
        )
    }

    fun parseBookPage(body: String, url: String): ParsedBook? {
        val next = NextDataRegex.find(body)?.let { match ->
            try {
                parseNextData(JSONObject(match.groupValues[1]))
            } catch (e: Exception) {
                null
            }
        }
        val fallback = parseJsonLd(body)
        val book = if (next == null || next.title == null) {
            fallback
        } else if (fallback != null) {
            next.fillFrom(fallback)
        } else {
            next
        }
        if (book == null || book.title == null) return null
        return book.copy(goodreadsUrl = book.goodreadsUrl ?: url.substringBefore('?'))
    }

    fun parseSearchResults(body: String, limit: Int): List<SearchHit> {
        val data = nextPushChunks(body).joinToString("")
        val rows = RscRows(data)
        val results = mutableListOf<SearchHit>()
        val seen = mutableSetOf<String>()
        for (match in BookMarkerRegex.findAll(data)) {
            val start = match.range.first + match.value.indexOf('{')
            val book = parseJsonAt(data, start) as? JSONObject ?: continue
            val key = idText(book.opt("legacyId")) ?: book.text("id").orEmpty()
            if (book.opt("title") == null || book.opt("title") == JSONObject.NULL || key in seen) continue
            seen += key
            val hit = searchHit(book, rows) ?: continue
            results += hit
            if (results.size >= limit) break
        }
        return results
    }

    fun parseSearchResultsHtml(body: String, limit: Int): List<SearchHit> {
        val results = mutableListOf<SearchHit>()
        for (row in HtmlRowRegex.findAll(body)) {
            val html = row.groupValues[1]
            val link = HtmlLinkRegex.find(html) ?: continue
            val title = HtmlTitleRegex.find(html)?.let { cleanText(it.groupValues[1]) } ?: continue
            results += SearchHit(
                source = MetadataSource.GOODREADS,
                ref = BASE_URL + link.groupValues[1].substringBefore('?'),
                title = title,
                author = HtmlAuthorRegex.find(html)?.let { cleanText(it.groupValues[1]) },
                series = null,
                seriesNumber = null,
                coverUrl = HtmlCoverRegex.find(html)?.let { fullSizeCover(it.groupValues[1]) },
                year = null,
            )
            if (results.size >= limit) break
        }
        return results
    }

    fun cleanText(value: String?): String? {
        if (value.isNullOrEmpty()) return null
        val text = Parser.unescapeEntities(TagRegex.replace(value, ""), false)
        return WhitespaceRegex.replace(text, " ").trim().ifEmpty { null }
    }

    fun htmlToText(value: String?): String? {
        if (value.isNullOrEmpty()) return null
        var text = BrRegex.replace(value, "\n")
        text = ParagraphEndRegex.replace(text, "\n\n")
        text = Parser.unescapeEntities(TagRegex.replace(text, ""), false)
        text = SpacesRegex.replace(text, " ")
        text = BlankLinesRegex.replace(text, "\n\n")
        return text.trim().ifEmpty { null }
    }

    fun fullSizeCover(url: String?): String? {
        if (url.isNullOrEmpty()) return null
        return CoverSizeRegex.replace(url, "")
    }

    private fun parseNextData(root: JSONObject): ParsedBook? {
        val state = root.optJSONObject("props")?.optJSONObject("pageProps")?.optJSONObject("apolloState") ?: return null
        if (state.length() == 0) return null

        fun deref(value: Any?): JSONObject {
            val ref = (value as? JSONObject)?.text("__ref")
            return if (ref != null) state.opt(ref).asObject() else value.asObject()
        }

        val rootQuery = state.opt("ROOT_QUERY").asObject()
        var book: JSONObject? = rootQuery.keys().asSequence()
            .firstOrNull { it.startsWith("getBookByLegacyId") }
            ?.let { deref(rootQuery.opt(it)) }
        if (book == null || book.length() == 0) {
            book = state.keys().asSequence()
                .filter { it.startsWith("Book:") }
                .map { state.opt(it).asObject() }
                .filter { !it.text("title").isNullOrEmpty() }
                .sortedBy { if ((it.optJSONArray("bookGenres")?.length() ?: 0) > 0) 0 else 1 }
                .firstOrNull()
        }
        if (book == null || book.length() == 0) return null

        val author = deref(deref(book.opt("primaryContributorEdge")).opt("node")).text("name")

        var series: String? = null
        var seriesNumber: Double? = null
        for (entry in book.opt("bookSeries").asArray()) {
            val item = deref(entry)
            series = deref(item.opt("series")).text("title")
            seriesNumber = toDouble(item.opt("userPosition"))
            if (!series.isNullOrEmpty()) break
        }

        val genre = book.opt("bookGenres").asArray().firstNotNullOfOrNull { entry ->
            deref(deref(entry).opt("genre")).text("name")?.takeIf { it.isNotEmpty() }
        }

        val descriptionKeys = listOf("description") +
                book.keys().asSequence().filter { it.startsWith("description") && it != "description" }.toList()
        val description = descriptionKeys.firstNotNullOfOrNull { book.text(it) }

        val details = book.opt("details").asObject()
        val work = deref(book.opt("work"))
        val best = deref(work.opt("bestBook"))
        val legacyId = idText(book.opt("legacyId"))
        val bestUrl = (best.text("webUrl")?.takeIf { it.isNotEmpty() }
            ?: idText(best.opt("legacyId"))?.let { "$BASE_URL/book/show/$it" })
            ?.takeUnless { legacyId != null && it.contains(legacyId) }

        val rawIsbn = listOf("isbn13", "isbn").firstNotNullOfOrNull { key ->
            details.opt(key)?.takeIf { it != JSONObject.NULL }?.toString()?.takeIf { it.isNotEmpty() }
        }

        return ParsedBook(
            title = cleanText(book.text("title")),
            author = cleanText(author),
            series = cleanText(series),
            seriesNumber = seriesNumber,
            pageCount = toInt(details.opt("numPages")),
            synopsis = htmlToText(description),
            genre = genre,
            coverUrl = fullSizeCover(book.text("imageUrl")),
            isbn = Isbn.normalize(rawIsbn),
            goodreadsUrl = book.text("webUrl"),
            bestEditionUrl = bestUrl,
        )
    }

    private fun parseJsonLd(body: String): ParsedBook? {
        for (match in JsonLdRegex.findAll(body)) {
            val parsed = try {
                JSONTokener(match.groupValues[1]).nextValue()
            } catch (e: JSONException) {
                continue
            }
            val data = when (parsed) {
                is JSONArray -> parsed.asArray().filterIsInstance<JSONObject>().firstOrNull { it.text("@type") == "Book" }
                is JSONObject -> parsed
                else -> null
            } ?: continue
            if (data.text("@type") != "Book") continue

            val authors = when (val raw = data.opt("author")) {
                is JSONObject -> listOf(raw)
                is JSONArray -> raw.asArray().filterIsInstance<JSONObject>()
                else -> emptyList()
            }

            var image: Any? = data.opt("image")
            if (image is JSONArray) image = image.opt(0)
            if (image is JSONObject) image = image.opt("url")

            val (title, series, seriesNumber) = splitSeries(cleanText(data.text("name")))
            return ParsedBook(
                title = title,
                author = cleanText(authors.firstOrNull()?.text("name")),
                series = series,
                seriesNumber = seriesNumber,
                pageCount = toInt(data.opt("numberOfPages")),
                synopsis = null,
                genre = null,
                coverUrl = fullSizeCover(image as? String),
                isbn = Isbn.normalize(data.opt("isbn")?.takeIf { it != JSONObject.NULL }?.toString()),
                goodreadsUrl = null,
                bestEditionUrl = null,
            )
        }
        return null
    }

    private fun splitSeries(title: String?): Triple<String?, String?, Double?> {
        if (title == null) return Triple(null, null, null)
        val match = SeriesTitleRegex.find(title) ?: return Triple(title, null, null)
        return Triple(match.groupValues[1].trim(), match.groupValues[2].trim(), match.groupValues[3].toDoubleOrNull())
    }

    private fun yearFromMs(value: Any?): Int? {
        val ms = when (value) {
            is Number -> value.toLong()
            is String -> value.trim().toLongOrNull()
            else -> null
        } ?: return null
        return runCatching { Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).year }.getOrNull()
    }

    private fun nextPushChunks(body: String): List<String> {
        val chunks = mutableListOf<String>()
        var index = body.indexOf(PUSH_MARKER)
        while (index >= 0) {
            var i = index + PUSH_MARKER.length
            while (i < body.length && body[i].isWhitespace()) i++
            var next = i
            if (i < body.length && body[i] == '"') {
                val end = jsonStringEnd(body, i)
                if (end > 0) {
                    try {
                        (JSONTokener(body.substring(i, end)).nextValue() as? String)?.let(chunks::add)
                    } catch (e: JSONException) {
                        next = end
                    }
                    next = end
                }
            }
            index = body.indexOf(PUSH_MARKER, next)
        }
        return chunks
    }

    private fun searchHit(book: JSONObject, rows: RscRows): SearchHit? {
        fun resolve(value: Any?): Any? {
            if (value is String) {
                val ref = RscRefRegex.matchEntire(value)
                if (ref != null) return rows[ref.groupValues[1]]
            }
            return value
        }

        val author = resolve(resolve(book.opt("primaryContributorEdge")).asObject().opt("node")).asObject().text("name")

        var series: String? = null
        var seriesNumber: Double? = null
        for (entry in resolve(book.opt("bookSeries")).asArray()) {
            val item = resolve(entry).asObject()
            series = resolve(item.opt("series")).asObject().text("title")
            seriesNumber = toDouble(item.opt("userPosition"))
            if (!series.isNullOrEmpty()) break
        }

        val title = cleanText(resolve(book.opt("title")) as? String) ?: return null
        val image = resolve(book.opt("imageUrl")) as? String
        val webUrl = resolve(book.opt("webUrl")) as? String
        val url = (webUrl?.takeIf { it.isNotEmpty() } ?: "$BASE_URL/book/show/${idText(book.opt("legacyId"))}").substringBefore('?')

        return SearchHit(
            source = MetadataSource.GOODREADS,
            ref = url,
            title = title,
            author = cleanText(author),
            series = cleanText(series),
            seriesNumber = seriesNumber,
            coverUrl = fullSizeCover(image),
            year = yearFromMs(resolve(book.opt("details")).asObject().opt("publicationTime")),
        )
    }

    private class RscRows(private val data: String) {
        private val offsets = HashMap<String, Int>()
        private val cache = HashMap<String, Any?>()

        init {
            for (match in RscRowRegex.findAll(data)) offsets[match.groupValues[1]] = match.range.last + 1
        }

        operator fun get(key: String): Any? {
            if (cache.containsKey(key)) return cache[key]
            val value = offsets[key]?.let { parseJsonAt(data, it) }
            cache[key] = value
            return value
        }
    }
}