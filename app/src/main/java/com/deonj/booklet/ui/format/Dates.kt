package com.deonj.booklet.ui.format

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

val BookletZone: ZoneId = ZoneId.of("Africa/Johannesburg")

private val DateFormat: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

fun Instant.localDate(): LocalDate = atZone(BookletZone).toLocalDate()

fun today(): LocalDate = LocalDate.now(BookletZone)

fun formatDate(date: LocalDate?): String = date?.format(DateFormat) ?: "-"

fun formatInstantDate(instant: Instant?): String = formatDate(instant?.localDate())

fun noonOn(date: LocalDate): Instant = date.atTime(12, 0).atZone(BookletZone).toInstant()

fun resolveDate(date: LocalDate, original: Instant?, now: Instant): Instant = when {
    original != null && original.localDate() == date -> original
    date == now.localDate() -> now
    else -> noonOn(date)
}

fun resolveRange(
    start: LocalDate?,
    originalStart: Instant?,
    end: LocalDate,
    originalEnd: Instant?,
    now: Instant,
): Pair<Instant?, Instant> {
    require(start == null || !start.isAfter(end)) { "Start date is after the finish date" }
    val endInstant = resolveDate(end, originalEnd, now)
    val startInstant = start
        ?.let { resolveDate(it, originalStart, now) }
        ?.let { if (it.isAfter(endInstant)) endInstant else it }
    return startInstant to endInstant
}

fun daysBetween(start: Instant?, end: Instant): Long? =
    start?.let { ChronoUnit.DAYS.between(it.localDate(), end.localDate()) }

fun formatDays(days: Long?): String = when (days) {
    null -> "-"
    1L -> "1 day"
    else -> "$days days"
}

fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun pickerMillisToDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()