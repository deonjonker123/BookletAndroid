package com.deonj.booklet.data.legacy

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

object DateNormalizer {

    val ZONE: ZoneId = ZoneId.of("Africa/Johannesburg")

    private val DATE_ONLY = Regex("""\d{4}-\d{2}-\d{2}""")
    private val SQLITE_TIMESTAMP = Regex("""\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}(\.\d+)?""")

    data class DateRange(
        val start: Instant?,
        val end: Instant?,
        val timeGuessed: Boolean,
    )

    fun noonOn(date: LocalDate): Instant = date.atTime(12, 0).atZone(ZONE).toInstant()

    fun parse(raw: String?, where: String): Instant? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return try {
            when {
                DATE_ONLY.matches(value) -> noonOn(LocalDate.parse(value))
                SQLITE_TIMESTAMP.matches(value) ->
                    LocalDateTime.parse(value.replace(' ', 'T')).toInstant(ZoneOffset.UTC)
                else -> Instant.parse(value)
            }.truncatedTo(ChronoUnit.SECONDS)
        } catch (e: DateTimeParseException) {
            throw ImportException("Unrecognised date \"$value\" in $where")
        }
    }

    fun parseRange(startRaw: String?, endRaw: String?, where: String): DateRange {
        val start = startRaw?.trim()?.takeIf { it.isNotEmpty() }
        val end = endRaw?.trim()?.takeIf { it.isNotEmpty() }

        if (start != null && end != null &&
            start.length > 10 && end.length > 10 &&
            start.substring(10) == end.substring(10)
        ) {
            return try {
                DateRange(
                    start = noonOn(LocalDate.parse(start.take(10))),
                    end = noonOn(LocalDate.parse(end.take(10))),
                    timeGuessed = true,
                )
            } catch (e: DateTimeParseException) {
                throw ImportException("Unrecognised date in $where")
            }
        }

        val dateOnly = (start != null && DATE_ONLY.matches(start)) || (end != null && DATE_ONLY.matches(end))
        return DateRange(parse(start, where), parse(end, where), timeGuessed = dateOnly)
    }
}