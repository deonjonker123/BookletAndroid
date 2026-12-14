package com.deonj.booklet.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import java.time.Instant

data class BookWithStatus(
    @Embedded val book: BookEntity,
    val status: BookStatus,
    @ColumnInfo(name = "times_read") val timesRead: Int,
    @ColumnInfo(name = "latest_rating") val latestRating: Int?,
)

data class CurrentlyReadingItem(
    @Embedded val book: BookEntity,
    @ColumnInfo(name = "current_page") val currentPage: Int,
    @ColumnInfo(name = "reading_start_date") val startDate: Instant,
)

data class CompletedReadItem(
    @Embedded val book: BookEntity,
    @ColumnInfo(name = "read_id") val readId: Long,
    val rating: Int?,
    val review: String?,
    @ColumnInfo(name = "read_start_date") val startDate: Instant?,
    @ColumnInfo(name = "completion_date") val completionDate: Instant,
    @ColumnInfo(name = "times_read") val timesRead: Int,
)

data class AbandonedItem(
    @Embedded val book: BookEntity,
    @ColumnInfo(name = "dnf_id") val dnfId: Long,
    @ColumnInfo(name = "page_at_abandonment") val pageAtAbandonment: Int?,
    val reason: String?,
    @ColumnInfo(name = "dnf_start_date") val startDate: Instant?,
    @ColumnInfo(name = "abandonment_date") val abandonmentDate: Instant,
)

data class TbrListWithCount(
    @Embedded val list: TbrListEntity,
    @ColumnInfo(name = "book_count") val bookCount: Int,
)

data class TbrBookItem(
    @Embedded val book: BookEntity,
    val position: Int,
    @ColumnInfo(name = "list_date_added") val dateAdded: Instant,
    val status: BookStatus,
)

data class DashboardStats(
    val total: Int,
    val unread: Int,
    val completed: Int,
    val abandoned: Int,
    val reading: Int,
)