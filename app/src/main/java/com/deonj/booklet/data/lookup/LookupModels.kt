package com.deonj.booklet.data.lookup

import com.deonj.booklet.data.db.MetadataSource

data class BookLookup(
    val source: MetadataSource,
    val sourceId: String?,
    val title: String,
    val author: String?,
    val series: String?,
    val seriesNumber: Double?,
    val pageCount: Int?,
    val synopsis: String?,
    val genre: String?,
    val coverUrl: String?,
    val isbn: String?,
)

data class SearchHit(
    val source: MetadataSource,
    val ref: String,
    val title: String,
    val author: String?,
    val series: String?,
    val seriesNumber: Double?,
    val coverUrl: String?,
    val year: Int?,
)

class LookupException(message: String) : Exception(message)