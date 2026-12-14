package com.deonj.booklet.ui.format

import com.deonj.booklet.data.db.BookEntity
import java.math.BigDecimal

fun formatSeriesNumber(number: Double): String =
    BigDecimal.valueOf(number).stripTrailingZeros().toPlainString()

fun seriesLabel(series: String?, number: Double?): String? {
    if (series.isNullOrBlank()) return null
    return if (number == null) series else "$series #${formatSeriesNumber(number)}"
}

fun bookMeta(book: BookEntity): String =
    listOfNotNull(
        book.author,
        book.genre?.takeIf { it.isNotBlank() },
        "${book.pageCount} pages",
    ).joinToString(" · ")