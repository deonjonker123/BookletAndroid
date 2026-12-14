package com.deonj.booklet.data.db

import androidx.room.ColumnInfo

data class YearSummary(
    val completed: Int,
    val pages: Long,
    val abandoned: Int,
    @ColumnInfo(name = "avg_days") val avgDays: Double?,
)

data class MonthCount(
    val month: Int,
    val books: Int,
    val pages: Long,
)

data class NameCount(
    val name: String,
    val count: Int,
)

data class RatingCount(
    val rating: Int,
    val count: Int,
)