package com.deonj.booklet.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded

data class TbrCover(
    @ColumnInfo(name = "list_id") val listId: Long,
    @ColumnInfo(name = "cover_url") val coverUrl: String?,
)

data class TbrPickerItem(
    @Embedded val book: BookEntity,
    @ColumnInfo(name = "tbr_list_id") val listId: Long?,
    @ColumnInfo(name = "tbr_list_name") val listName: String?,
)