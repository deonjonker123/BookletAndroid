package com.deonj.booklet.data.lookup

import android.annotation.SuppressLint
import android.content.Context
import android.os.SystemClock
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONTokener
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class GoodreadsClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val httpClient: OkHttpClient,
) {
    private data class Page(val body: String, val finalUrl: String)

    private data class RawResponse(val status: Int, val wafAction: String?, val body: String, val finalUrl: String)

    private val mutex = Mutex()
    private var lastRequest = 0L
    private val cache = ConcurrentHashMap<String, BookLookup>()

    suspend fun lookupIsbn(isbn: String): BookLookup? {
        val clean = Isbn.normalize(isbn) ?: throw LookupException("Not a valid ISBN")
        cache["isbn:$clean"]?.let { return it }
        var page = fetch("${GoodreadsParser.BASE_URL}/book/isbn/$clean")
        if (!GoodreadsParser.isBookPage(page.finalUrl)) {
            page = fetch("${GoodreadsParser.BASE_URL}/search?q=$clean")
        }
        val parsed = if (GoodreadsParser.isBookPage(page.finalUrl)) parseBook(page) else null
        val book = fillFromBestEdition(parsed)?.let { GoodreadsParser.toLookup(it, clean) } ?: return null
        cache["isbn:$clean"] = book
        return book
    }

    suspend fun lookupUrl(input: String): BookLookup? {
        val url = GoodreadsParser.normalizeBookUrl(input) ?: throw LookupException("Not a Goodreads book URL")
        cache["url:$url"]?.let { return it }
        val page = fetch(url)
        val parsed = if (page.body.isNotEmpty()) parseBook(page) else null
        val book = fillFromBestEdition(parsed)?.let { GoodreadsParser.toLookup(it) } ?: return null
        cache["url:$url"] = book
        return book
    }

    suspend fun search(query: String, limit: Int = 10): List<SearchHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val page = fetch("${GoodreadsParser.BASE_URL}/search?q=${URLEncoder.encode(q, "UTF-8")}")
        if (GoodreadsParser.isBookPage(page.finalUrl)) {
            val parsed = fillFromBestEdition(parseBook(page)) ?: return emptyList()
            val hit = GoodreadsParser.toSearchHit(parsed) ?: return emptyList()
            GoodreadsParser.toLookup(parsed)?.let { cache["url:${hit.ref}"] = it }
            return listOf(hit)
        }
        return withContext(Dispatchers.Default) {
            GoodreadsParser.parseSearchResults(page.body, limit)
                .ifEmpty { GoodreadsParser.parseSearchResultsHtml(page.body, limit) }
        }
    }

    private suspend fun parseBook(page: Page): ParsedBook? =
        withContext(Dispatchers.Default) { GoodreadsParser.parseBookPage(page.body, page.finalUrl) }

    private suspend fun fillFromBestEdition(book: ParsedBook?): ParsedBook? {
        if (book == null) return null
        val bestUrl = book.bestEditionUrl
        if (bestUrl == null || !book.hasGaps) return book
        val page = try {
            fetch(bestUrl)
        } catch (e: LookupException) {
            return book
        }
        val best = if (page.body.isNotEmpty()) parseBook(page) else null
        return if (best != null) book.fillGapsFrom(best) else book
    }

    private suspend fun fetch(url: String): Page = mutex.withLock {
        val wait = MIN_INTERVAL_MS - (SystemClock.elapsedRealtime() - lastRequest)
        if (wait > 0) delay(wait)
        try {
            load(url)
        } finally {
            lastRequest = SystemClock.elapsedRealtime()
        }
    }

    private suspend fun load(url: String): Page {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()
        val response = withContext(Dispatchers.IO) {
            try {
                httpClient.newCall(request).execute().use { r ->
                    RawResponse(r.code, r.header("x-amzn-waf-action"), r.body?.string().orEmpty(), r.request.url.toString())
                }
            } catch (e: IOException) {
                throw LookupException("Couldn't reach Goodreads: ${e.message ?: e.javaClass.simpleName}")
            }
        }
        if (GoodreadsParser.isWafChallenge(response.status, response.wafAction, response.body)) {
            val page = browserFetch(url)
                ?: throw LookupException("Goodreads asked for a bot check that didn't clear. Sign in to Goodreads in Settings and try again.")
            if (!GoodreadsParser.isBookPage(page.finalUrl) && page.body.contains("<title>Page not found")) return Page("", url)
            return page
        }
        if (response.status == 404) return Page("", url)
        if (response.status !in 200..299) throw LookupException("Goodreads returned HTTP ${response.status}")
        return Page(response.body, response.finalUrl)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun browserFetch(url: String): Page? = withContext(Dispatchers.Main) {
        val webView = WebView(context)
        try {
            withTimeoutOrNull(BROWSER_TIMEOUT_MS) {
                suspendCancellableCoroutine<Page> { continuation ->
                    webView.settings.javaScriptEnabled = true
                    webView.settings.domStorageEnabled = true
                    webView.settings.userAgentString = USER_AGENT
                    CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
                    webView.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                            view?.evaluateJavascript(OUTER_HTML_SCRIPT) { result ->
                                val html = decodeJsString(result)
                                if (continuation.isActive && html != null && !GoodreadsParser.isWafChallenge(null, null, html)) {
                                    continuation.resume(Page(html, view.url ?: loadedUrl ?: url))
                                }
                            }
                        }
                    }
                    webView.loadUrl(url)
                }
            }
        } finally {
            webView.stopLoading()
            webView.destroy()
            CookieManager.getInstance().flush()
        }
    }

    private fun decodeJsString(value: String?): String? {
        if (value == null) return null
        return try {
            JSONTokener(value).nextValue() as? String
        } catch (e: JSONException) {
            null
        }
    }

    private companion object {
        const val MIN_INTERVAL_MS = 2_000L
        const val BROWSER_TIMEOUT_MS = 30_000L
        const val OUTER_HTML_SCRIPT = "document.documentElement.outerHTML"
        const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"
    }
}