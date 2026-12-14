package com.deonj.booklet.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.deonj.booklet.MainActivity

sealed interface WidgetTarget {
    data class Book(val bookId: Long) : WidgetTarget
    data object Home : WidgetTarget
    data object Library : WidgetTarget

    fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setAction(ACTION_OPEN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val requestCode = when (this) {
            is Book -> {
                intent.putExtra(EXTRA_TARGET, TARGET_BOOK).putExtra(EXTRA_BOOK_ID, bookId)
                3
            }
            Home -> {
                intent.putExtra(EXTRA_TARGET, TARGET_HOME)
                1
            }
            Library -> {
                intent.putExtra(EXTRA_TARGET, TARGET_LIBRARY)
                2
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        private const val ACTION_OPEN = "com.deonj.booklet.action.OPEN_FROM_WIDGET"
        private const val EXTRA_TARGET = "widget_target"
        private const val EXTRA_BOOK_ID = "widget_book_id"
        private const val TARGET_BOOK = "book"
        private const val TARGET_HOME = "home"
        private const val TARGET_LIBRARY = "library"

        fun fromIntent(intent: Intent?): WidgetTarget? {
            if (intent == null || intent.action != ACTION_OPEN) return null
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
            return when (intent.getStringExtra(EXTRA_TARGET)) {
                TARGET_BOOK -> intent.getLongExtra(EXTRA_BOOK_ID, -1L).takeIf { it > 0 }?.let { Book(it) }
                TARGET_HOME -> Home
                TARGET_LIBRARY -> Library
                else -> null
            }
        }
    }
}