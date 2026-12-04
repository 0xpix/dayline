package com.pix.dayline.widgets

import com.pix.dayline.model.*
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun WidgetDesign.displayName(): String = when (this) {
    WidgetDesign.CLASSIC -> "Classic"
    WidgetDesign.ACTIVITY_TICKET -> "Activity Ticket"
    WidgetDesign.DAY_RHYTHM -> "Day Rhythm"
}

internal data class RhythmBlock(val start: Int, val end: Int, val color: ItemColor)
internal data class DesignSnapshot(
    val date: String, val clock: String, val minute: Int,
    val status: String, val title: String, val range: String,
    val timing: String, val next: String, val progress: Float,
    val blocks: List<RhythmBlock>,
    val rhythmNext: String = "",
    val rhythmNowTitle: String? = null,
    val rhythmNowRemaining: String = "",
    val rhythmNextTitle: String? = null,
    val rhythmNextTime: String = ""
) {
    val description: String get() = "$date. $status: $title. $range. $timing. $next"
}

private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")
private fun minuteOfDay(time: java.time.LocalTime): Int = time.hour * 60 + time.minute

internal fun designSnapshot(
    items: List<DaylineItem>,
    now: LocalDateTime,
    mode: WidgetContentMode
): DesignSnapshot {
    val today = now.toLocalDate()
    val minute = minuteOfDay(now.toLocalTime())
    val occurrences = items.asSequence().filter { !it.allDay && it.startTime != null }.flatMap { item ->
        val dates = if (item.recurrence == Recurrence.ONCE) sequenceOf(item.startDate)
            .filter { it >= today && it <= today.plusDays(30) }
        else (0L..30L).asSequence().map { today.plusDays(it) }
        dates.filter { item.occursOn(it) && !item.isCompletedOn(it) }.map { date ->
            val start = date.atTime(requireNotNull(item.startTime))
            val explicitEnd = item.endTime
            val end = when {
                item.kind == AgendaKind.EVENT && explicitEnd == java.time.LocalTime.of(23, 59, 59) ->
                    date.plusDays(1).atStartOfDay()
                item.kind == AgendaKind.EVENT && explicitEnd != null && explicitEnd.isAfter(start.toLocalTime()) ->
                    date.atTime(explicitEnd)
                else -> start.plusMinutes(item.resolvedDurationMinutes.toLong())
            }
            Triple(item, start, end)
        }
    }.filter { it.third.isAfter(now) }.toList().sortedBy { it.second }
    val current = occurrences.firstOrNull { !it.second.isAfter(now) }
    val future = occurrences.filter { it.second.isAfter(now) }
    val primary = when (mode) {
        WidgetContentMode.SMART -> current ?: future.firstOrNull()
        WidgetContentMode.CURRENT -> current
        WidgetContentMode.NEXT -> future.firstOrNull()
    }
    val active = primary != null && primary == current
    val following = if (mode == WidgetContentMode.CURRENT || !active) null else future.firstOrNull { it != primary }
    val remaining = primary?.let {
        val target = if (active) it.third else it.second
        ((Duration.between(now, target).seconds + 59) / 60).coerceAtLeast(0)
    }
    val progress = if (active && primary != null) {
        (Duration.between(primary.second, now).seconds.toFloat() /
            Duration.between(primary.second, primary.third).seconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    } else 0f
    val blocks = rhythmBlocks(items, today)
    val range = primary?.let {
        val prefix = if (it.second.toLocalDate() != today) it.second.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())) + " · " else ""
        prefix + it.second.format(clockFormat) + " – " + it.third.format(clockFormat)
    }.orEmpty()
    val next = following?.let {
        val prefix = if (it.second.toLocalDate() != today) it.second.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())) + " " else ""
        "NEXT · " + prefix + it.second.format(clockFormat) + " " + it.first.title
    }.orEmpty()
    val rhythmNext = following?.let {
        val dateLabel = if (it.second.toLocalDate() != today)
            it.second.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())) + " " else ""
        "NEXT · " + it.first.title + " " + dateLabel + it.second.format(clockFormat)
    }.orEmpty()
    // Day Rhythm is always a true NOW + NEXT overview, independent of the
    // single-activity display mode used by Classic and Activity Ticket.
    val rhythmUpcoming = future.firstOrNull()
    val currentMinutes = current?.let {
        ((Duration.between(now, it.third).seconds + 59) / 60).coerceAtLeast(0)
    }
    val nowRemaining = currentMinutes?.let {
        if (it >= 60) "${it / 60}h ${it % 60}m" else "${it}m"
    }.orEmpty()
    val nextTime = rhythmUpcoming?.let {
        val prefix = when (it.second.toLocalDate()) {
            today -> ""
            today.plusDays(1) -> "Tomorrow "
            else -> it.second.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())) + " "
        }
        prefix + it.second.format(clockFormat)
    }.orEmpty()
    return DesignSnapshot(
        now.format(DateTimeFormatter.ofPattern("EEE dd MMM", Locale.getDefault())).uppercase(Locale.getDefault()),
        now.format(clockFormat), minute,
        if (active) "NOW" else if (primary != null) "NEXT" else "FREE",
        primary?.first?.title ?: "Your time is yours",
        range,
        remaining?.let {
            val label = if (it >= 60) "${it / 60}h ${it % 60}m" else "${it}m"
            if (active) "$label left" else "in $label"
        }.orEmpty(),
        next, progress, blocks, rhythmNext,
        current?.first?.title, nowRemaining, rhythmUpcoming?.first?.title, nextTime
    )
}

/** Shared timeline segments used by the home screen and widget. */
internal fun rhythmBlocks(items: List<DaylineItem>, date: java.time.LocalDate): List<RhythmBlock> =
    items.filter { it.occursOn(date) && !it.allDay && it.startTime != null }
        .mapNotNull { item ->
            val start = minuteOfDay(requireNotNull(item.startTime))
            val end = item.endTime?.let {
                if (it.hour == 23 && it.minute == 59 && it.second == 59) 1440 else minuteOfDay(it)
            }?.takeIf { it > start } ?: (start + item.resolvedDurationMinutes).coerceAtMost(1440)
            if (end > start) RhythmBlock(start, end, item.color) else null
        }.sortedBy { it.start }

/** The widget and app intentionally use the same activity palette. */
internal fun rhythmArgb(color: ItemColor, dark: Boolean): Int = when (color) {
    ItemColor.BLUE -> 0xFF7295D0.toInt()
    ItemColor.SAGE -> 0xFF82AC88.toInt()
    ItemColor.AMBER -> 0xFFC7A466.toInt()
    ItemColor.ROSE -> 0xFFC58F88.toInt()
    ItemColor.VIOLET -> 0xFFA58CC4.toInt()
    ItemColor.MONO -> if (dark) 0xFF888C91.toInt() else 0xFF9A9D98.toInt()
}
