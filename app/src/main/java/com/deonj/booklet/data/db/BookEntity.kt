package com.deonj.booklet.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(
    tableName = "books",
    indices = [Index("isbn"), Index("goodreads_id"), Index("hardcover_id")],
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "cover_url") val coverUrl: String? = null,
    val title: String,
    val series: String? = null,
    @ColumnInfo(name = "series_number") val seriesNumber: Double? = null,
    val author: String,
    @ColumnInfo(name = "page_count") val pageCount: Int,
    val synopsis: String? = null,
    val genre: String? = null,
    @ColumnInfo(name = "date_added") val dateAdded: Instant = Instant.now(),
    val isbn: String? = null,
    @ColumnInfo(name = "goodreads_id") val goodreadsId: String? = null,
    @ColumnInfo(name = "hardcover_id") val hardcoverId: String? = null,
    @ColumnInfo(name = "metadata_source") val metadataSource: MetadataSource? = null,
)