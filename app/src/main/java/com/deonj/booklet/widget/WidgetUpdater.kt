package com.deonj.booklet.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.view.View
import android.widget.RemoteViews
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.deonj.booklet.R
import com.deonj.booklet.data.db.CurrentlyReadingItem
import com.deonj.booklet.data.db.dao.ReadingDao
import com.deonj.booklet.ui.format.seriesLabel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val readingDao: ReadingDao,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun start() {
        scope.launch {
            readingDao.observeCurrentlyReading()
                .catch { }
                .collectLatest { render(it) }
        }
    }

    suspend fun refresh() {
        render(readingDao.observeCurrentlyReading().first())
    }

    private suspend fun render(items: List<CurrentlyReadingItem>) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, CurrentlyReadingWidget::class.java))
        if (ids.isEmpty()) return
        val current = items.firstOrNull()
        val cover = current?.book?.coverUrl?.takeIf { it.isNotBlank() }?.let { loadCover(it) }
        manager.updateAppWidget(ids, buildViews(current, items.size - 1, cover))
    }

    private suspend fun loadCover(url: String): Bitmap? {
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(COVER_WIDTH, COVER_HEIGHT)
            .allowHardware(false)
            .build()
        val result = SingletonImageLoader.get(context).execute(request)
        return (result as? SuccessResult)?.image?.toBitmap()
    }

    private fun buildViews(item: CurrentlyReadingItem?, others: Int, cover: Bitmap?): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_currently_reading)
        views.setOnClickPendingIntent(R.id.widget_open, WidgetTarget.Home.pendingIntent(context))

        if (item == null) {
            views.setViewVisibility(R.id.widget_book, View.GONE)
            views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
            views.setOnClickPendingIntent(android.R.id.background, WidgetTarget.Library.pendingIntent(context))
            return views
        }

        val book = item.book
        val pages = book.pageCount
        val percent = if (pages > 0) (item.currentPage * 100 / pages).coerceIn(0, 100) else 0
        val byline = listOfNotNull("by ${book.author}", seriesLabel(book.series, book.seriesNumber)).joinToString(" · ")

        views.setViewVisibility(R.id.widget_empty, View.GONE)
        views.setViewVisibility(R.id.widget_book, View.VISIBLE)
        views.setTextViewText(R.id.widget_title, book.title)
        views.setTextViewText(R.id.widget_author, byline)
        views.setProgressBar(R.id.widget_progress, 100, percent, false)
        views.setTextViewText(
            R.id.widget_pages,
            if (pages > 0) "${item.currentPage} / $pages · $percent%" else "Page ${item.currentPage}",
        )
        if (cover != null) {
            views.setImageViewBitmap(R.id.widget_cover, cover)
        } else {
            views.setImageViewResource(R.id.widget_cover, R.drawable.widget_cover_placeholder)
        }
        views.setOnClickPendingIntent(android.R.id.background, WidgetTarget.Book(book.id).pendingIntent(context))
        views.setTextViewText(R.id.widget_more, "+$others more")
        views.setViewVisibility(R.id.widget_more, if (others > 0) View.VISIBLE else View.GONE)
        views.setOnClickPendingIntent(R.id.widget_more, WidgetTarget.Home.pendingIntent(context))
        return views
    }

    private companion object {
        const val COVER_WIDTH = 180
        const val COVER_HEIGHT = 270
    }
}