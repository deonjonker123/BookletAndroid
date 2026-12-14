package com.deonj.booklet.data.db

internal const val BOOK_STATUS_SQL =
    "CASE " +
            "WHEN EXISTS (SELECT 1 FROM reading_tracker t WHERE t.book_id = b.id) THEN 'READING' " +
            "WHEN (SELECT MAX(a.abandonment_date) FROM abandoned_books a WHERE a.book_id = b.id) > " +
            "COALESCE((SELECT MAX(c.completion_date) FROM completed_books c WHERE c.book_id = b.id), '') THEN 'ABANDONED' " +
            "WHEN EXISTS (SELECT 1 FROM completed_books c WHERE c.book_id = b.id) THEN 'COMPLETED' " +
            "ELSE 'LIBRARY' " +
            "END"

internal const val LIBRARY_ONLY_SQL =
    "NOT EXISTS (SELECT 1 FROM reading_tracker t WHERE t.book_id = b.id) " +
            "AND NOT EXISTS (SELECT 1 FROM completed_books c WHERE c.book_id = b.id) " +
            "AND NOT EXISTS (SELECT 1 FROM abandoned_books a WHERE a.book_id = b.id)"

internal const val BOOK_SEARCH_SQL =
    "(:query IS NULL " +
            "OR b.title LIKE '%' || :query || '%' " +
            "OR b.author LIKE '%' || :query || '%' " +
            "OR b.series LIKE '%' || :query || '%' " +
            "OR b.genre LIKE '%' || :query || '%')"

internal const val LOCAL_COMPLETION_YEAR_SQL =
    "CAST(strftime('%Y', c.completion_date, '+2 hours') AS INTEGER)"

internal const val COMPLETED_SELECT =
    "SELECT b.*, c.id AS read_id, c.rating AS rating, c.review AS review, " +
            "c.start_date AS read_start_date, c.completion_date AS completion_date, " +
            "(SELECT COUNT(*) FROM completed_books c2 WHERE c2.book_id = b.id) AS times_read " +
            "FROM completed_books c JOIN books b ON b.id = c.book_id"

internal const val ABANDONED_SELECT =
    "SELECT b.*, a.id AS dnf_id, a.page_at_abandonment AS page_at_abandonment, a.reason AS reason, " +
            "a.start_date AS dnf_start_date, a.abandonment_date AS abandonment_date " +
            "FROM abandoned_books a JOIN books b ON b.id = a.book_id"