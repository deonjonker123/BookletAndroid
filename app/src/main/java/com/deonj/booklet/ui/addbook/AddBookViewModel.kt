package com.deonj.booklet.ui.addbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deonj.booklet.data.db.BookEntity
import com.deonj.booklet.data.db.MetadataSource
import com.deonj.booklet.data.db.dao.BookDao
import com.deonj.booklet.data.lookup.BookLookup
import com.deonj.booklet.data.lookup.GoodreadsClient
import com.deonj.booklet.data.lookup.GoodreadsParser
import com.deonj.booklet.data.lookup.HardcoverClient
import com.deonj.booklet.data.lookup.Isbn
import com.deonj.booklet.data.lookup.SearchHit
import com.deonj.booklet.ui.format.formatSeriesNumber
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

const val SCANNED_ISBN_KEY = "scanned_isbn"

data class BookDraft(
    val source: MetadataSource,
    val sourceId: String?,
    val title: String = "",
    val author: String = "",
    val series: String = "",
    val seriesNumber: String = "",
    val genre: String = "",
    val pages: String = "",
    val isbn: String = "",
    val coverUrl: String = "",
    val synopsis: String = "",
) {
    val pagesValue: Int?
        get() = pages.trim().toIntOrNull()

    val seriesNumberValue: Double?
        get() = seriesNumber.trim().replace(',', '.').toDoubleOrNull()

    val isValid: Boolean
        get() = title.isNotBlank() &&
                author.isNotBlank() &&
                (pagesValue ?: 0) > 0 &&
                (seriesNumber.isBlank() || seriesNumberValue != null)

    fun fillBlanksFrom(other: BookDraft): BookDraft = copy(
        title = title.ifBlank { other.title },
        author = author.ifBlank { other.author },
        series = series.ifBlank { other.series },
        seriesNumber = seriesNumber.ifBlank { other.seriesNumber },
        genre = genre.ifBlank { other.genre },
        pages = pages.ifBlank { other.pages },
        isbn = isbn.ifBlank { other.isbn },
        coverUrl = coverUrl.ifBlank { other.coverUrl },
        synopsis = synopsis.ifBlank { other.synopsis },
    )

    fun toEntity(now: Instant): BookEntity {
        val seriesName = series.trim().ifBlank { null }
        return BookEntity(
            title = title.trim(),
            author = author.trim(),
            series = seriesName,
            seriesNumber = if (seriesName == null) null else seriesNumberValue,
            genre = genre.trim().ifBlank { null },
            pageCount = pagesValue ?: 0,
            isbn = Isbn.normalize(isbn) ?: isbn.trim().ifBlank { null },
            coverUrl = coverUrl.trim().ifBlank { null },
            synopsis = synopsis.trim().ifBlank { null },
            dateAdded = now,
            goodreadsId = sourceId.takeIf { source == MetadataSource.GOODREADS },
            hardcoverId = sourceId.takeIf { source == MetadataSource.HARDCOVER },
            metadataSource = source,
        )
    }

    companion object {
        fun from(lookup: BookLookup): BookDraft = BookDraft(
            source = lookup.source,
            sourceId = lookup.sourceId,
            title = lookup.title,
            author = lookup.author.orEmpty(),
            series = lookup.series.orEmpty(),
            seriesNumber = lookup.seriesNumber?.let(::formatSeriesNumber).orEmpty(),
            genre = lookup.genre.orEmpty(),
            pages = lookup.pageCount?.toString().orEmpty(),
            isbn = lookup.isbn.orEmpty(),
            coverUrl = lookup.coverUrl.orEmpty(),
            synopsis = lookup.synopsis.orEmpty(),
        )
    }
}

data class AddBookUiState(
    val query: String = "",
    val busy: Boolean = false,
    val message: String? = null,
    val results: List<SearchHit> = emptyList(),
    val draft: BookDraft? = null,
    val duplicate: BookEntity? = null,
    val savedBookId: Long? = null,
)

@HiltViewModel
class AddBookViewModel @Inject constructor(
    private val goodreads: GoodreadsClient,
    private val hardcover: HardcoverClient,
    private val bookDao: BookDao,
) : ViewModel() {

    private val _state = MutableStateFlow(AddBookUiState())
    val state: StateFlow<AddBookUiState> = _state.asStateFlow()

    private var job: Job? = null
    private var generation = 0

    fun onQueryChange(text: String) {
        _state.update { it.copy(query = text) }
    }

    fun onScanned(isbn: String) {
        _state.update { it.copy(query = isbn, draft = null, results = emptyList()) }
        launchLookup { lookupIsbn(isbn) }
    }

    fun submit() {
        val query = _state.value.query.trim()
        if (query.isEmpty()) return
        launchLookup {
            when {
                Isbn.looksLike(query) -> lookupIsbn(query)
                GoodreadsParser.isGoodreadsUrl(query) -> {
                    val book = goodreads.lookupUrl(query)
                    if (book != null) openDraft(book) else _state.update { it.copy(message = "Goodreads couldn't read that book page.") }
                }
                else -> search(query)
            }
        }
    }

    fun pick(hit: SearchHit) {
        launchLookup {
            val book = when (hit.source) {
                MetadataSource.HARDCOVER -> hardcover.book(hit.ref)
                else -> goodreads.lookupUrl(hit.ref)
            }
            if (book != null) openDraft(book) else _state.update { it.copy(message = "Couldn't load that book.") }
        }
    }

    fun startManual() {
        val query = _state.value.query.trim()
        val isbn = if (Isbn.looksLike(query)) Isbn.normalize(query).orEmpty() else ""
        val title = if (isbn.isEmpty() && !GoodreadsParser.isGoodreadsUrl(query)) query else ""
        _state.update {
            it.copy(
                draft = BookDraft(source = MetadataSource.MANUAL, sourceId = null, title = title, isbn = isbn),
                message = null,
            )
        }
    }

    fun tryOtherSource() {
        val draft = _state.value.draft ?: return
        if (draft.source == MetadataSource.MANUAL) return
        launchLookup {
            val isbn = Isbn.normalize(draft.isbn)
            val query = "${draft.title} ${draft.author}".trim()
            val errors = mutableListOf<String>()
            val found = if (draft.source == MetadataSource.HARDCOVER) {
                attempt("Goodreads", errors) {
                    isbn?.let { goodreads.lookupIsbn(it) }
                        ?: goodreads.search(query, 1).firstOrNull()?.let { goodreads.lookupUrl(it.ref) }
                }
            } else {
                attempt("Hardcover", errors) {
                    isbn?.let { hardcover.lookupIsbn(it) }
                        ?: hardcover.search(query, 1).firstOrNull()?.let { hardcover.book(it.ref) }
                }
            }
            if (found != null) {
                _state.update { it.copy(draft = BookDraft.from(found).fillBlanksFrom(draft), message = null) }
            } else {
                _state.update { it.copy(message = notFound("The other source has no match.", errors)) }
            }
        }
    }

    fun onDraftChange(draft: BookDraft) {
        _state.update { it.copy(draft = draft) }
    }

    fun closeDraft() {
        _state.update { it.copy(draft = null, message = null) }
    }

    fun save(force: Boolean = false) {
        val draft = _state.value.draft ?: return
        if (!draft.isValid) return
        viewModelScope.launch {
            val entity = draft.toEntity(Instant.now())
            if (!force) {
                val existing = entity.goodreadsId?.let { bookDao.findByGoodreadsId(it) }
                    ?: entity.hardcoverId?.let { bookDao.findByHardcoverId(it) }
                    ?: entity.isbn?.let { bookDao.findByIsbn(it) }
                    ?: bookDao.findByTitleAndAuthor(entity.title, entity.author)
                if (existing != null) {
                    _state.update { it.copy(duplicate = existing) }
                    return@launch
                }
            }
            val id = bookDao.insert(entity)
            _state.update { it.copy(duplicate = null, savedBookId = id) }
        }
    }

    fun dismissDuplicate() {
        _state.update { it.copy(duplicate = null) }
    }

    fun onSavedHandled() {
        _state.update { it.copy(savedBookId = null) }
    }

    private suspend fun lookupIsbn(isbn: String) {
        val errors = mutableListOf<String>()
        val found = attempt("Goodreads", errors) { goodreads.lookupIsbn(isbn) }
            ?: if (hardcover.isConfigured) attempt("Hardcover", errors) { hardcover.lookupIsbn(isbn) } else null
        if (found != null) {
            openDraft(found)
        } else {
            _state.update { it.copy(message = notFound("No book found for ISBN $isbn.", errors)) }
        }
    }

    private suspend fun search(query: String) {
        val errors = mutableListOf<String>()
        var hits = attempt("Goodreads", errors) { goodreads.search(query) }.orEmpty()
        if (hits.isEmpty() && hardcover.isConfigured) {
            hits = attempt("Hardcover", errors) { hardcover.search(query) }.orEmpty()
        }
        _state.update {
            it.copy(
                results = hits,
                message = if (hits.isEmpty()) notFound("No results for \"$query\".", errors) else null,
            )
        }
    }

    private fun openDraft(book: BookLookup) {
        _state.update { it.copy(draft = BookDraft.from(book), message = null, duplicate = null) }
    }

    private suspend fun <T> attempt(source: String, errors: MutableList<String>, block: suspend () -> T?): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errors += "$source: ${e.message ?: e.javaClass.simpleName}"
            null
        }

    private fun notFound(base: String, errors: List<String>): String =
        (listOf(base) + errors).joinToString("\n")

    private fun launchLookup(block: suspend () -> Unit) {
        job?.cancel()
        val token = ++generation
        job = viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(message = e.message ?: "Lookup failed") }
            } finally {
                if (token == generation) _state.update { it.copy(busy = false) }
            }
        }
    }
}