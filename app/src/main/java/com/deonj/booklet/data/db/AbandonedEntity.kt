package com.deonj.booklet.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(
    tableName = "abandoned_books",
    foreignKeys = [ForeignKey(
        entity = BookEntity::class,
        parentColumns = ["id"],
        childColumns = ["book_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["book_id"], unique = true)],
)
data class AbandonedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "book_id") val bookId: Long,
    @ColumnInfo(name = "page_at_abandonment") val pageAtAbandonment: Int? = null,
    val reason: String? = null,
    @ColumnInfo(name = "start_date") val startDate: Instant? = null,
    @ColumnInfo(name = "abandonment_date") val abandonmentDate: Instant,
)