package com.deonj.booklet.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(
    tableName = "completed_books",
    foreignKeys = [ForeignKey(
        entity = BookEntity::class,
        parentColumns = ["id"],
        childColumns = ["book_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("book_id"), Index("completion_date")],
)
data class CompletedReadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "book_id") val bookId: Long,
    val rating: Int? = null,
    val review: String? = null,
    @ColumnInfo(name = "start_date") val startDate: Instant? = null,
    @ColumnInfo(name = "completion_date") val completionDate: Instant,
)