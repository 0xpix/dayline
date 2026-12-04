package com.pix.dayline.data

import com.pix.dayline.model.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

data class IcsImportBlock(val item: DaylineItem, val category: String)
data class IcsImportPreview(
    val name: String,
    val sourceEvents: Int,
    val skippedEvents: Int,
    val blocks: List<IcsImportBlock>
) {
    val categories: Map<String, Int> get() = blocks.groupingBy { it.category }.eachCount().toSortedMap()
}
data class IcsImportResult(val items: List<DaylineItem>, val spaces: List<DaylineSpace>)

object DaylineTransfer {
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val dateFormatter = DateTimeFormatter.BASIC_ISO_DATE

    fun exportIcs(items: List<DaylineItem>): String = buildString {
        appendLine("BEGIN:VCALENDAR")
        appendLine("VERSION:2.0")
        appendLine("PRODID:-//Dayline//Calendar//EN")
        appendLine("CALSCALE:GREGORIAN")

        items.filter { it.kind == AgendaKind.EVENT }.forEach { item ->
            appendLine("BEGIN:VEVENT")
            appendLine("UID:${escape(item.id)}@dayline")
            appendLine("SUMMARY:${escape(item.title)}")
            if (item.notes.isNotBlank()) {
                appendLine("DESCRIPTION:${escape(item.notes)}")
            }

            if (item.startTime == null) {
                appendLine("DTSTART;VALUE=DATE:${item.startDate.format(dateFormatter)}")
                appendLine("DTEND;VALUE=DATE:${item.startDate.plusDays(1).format(dateFormatter)}")
            } else {
                val start = LocalDateTime.of(item.startDate, item.startTime)
                val end = LocalDateTime.of(
                    item.startDate,
                    item.endTime?.takeIf { it.isAfter(item.startTime) }
                        ?: item.startTime.plusHours(1)
                )
                appendLine("DTSTART:${start.format(dateTimeFormatter)}")
                appendLine("DTEND:${end.format(dateTimeFormatter)}")
            }

            recurrenceRule(item)?.let { appendLine("RRULE:$it") }
            appendLine("END:VEVENT")
        }

        appendLine("END:VCALENDAR")
    }

    fun importIcs(raw: String): List<DaylineItem> = previewIcs(raw).blocks.map { it.item }

    fun previewIcs(raw: String): IcsImportPreview {
        val unfolded = raw.removePrefix("\uFEFF").replace(Regex("\\r?\\n[ \\t]"), "")
        val name = unfolded.lineSequence()
            .firstOrNull { it.startsWith("X-WR-CALNAME:", ignoreCase = true) }
            ?.substringAfter(':')?.trimEnd('\r')?.let(::unescape)?.ifBlank { "Imported calendar" }
            ?: "Imported calendar"
        val events = mutableListOf<List<String>>()
        var current: MutableList<String>? = null

        unfolded.lineSequence().forEach { rawLine ->
            val line = rawLine.trimEnd('\r')
            when (line) {
                "BEGIN:VEVENT" -> current = mutableListOf()
                "END:VEVENT" -> current?.let(events::add).also { current = null }
                else -> current?.add(line)
            }
        }

        val parsed = events.map { lines -> runCatching { parseEvent(lines) }.getOrNull().orEmpty() }
        return IcsImportPreview(name, events.size, parsed.count { it.isEmpty() }, parsed.flatten().distinctBy { it.item.id })
    }

    fun prepareImport(
        preview: IcsImportPreview,
        existingItems: List<DaylineItem>,
        existingSpaces: List<DaylineSpace>,
        selectedCategories: Set<String> = preview.categories.keys
    ): IcsImportResult {
        val knownIds = existingItems.mapTo(mutableSetOf()) { it.id }
        val spaces = existingSpaces.toMutableList()
        val added = preview.blocks.filter { it.category in selectedCategories && knownIds.add(it.item.id) }.map { block ->
            val category = block.category
            if (category.isBlank()) block.item else {
                val space = spaces.firstOrNull { it.name.equals(category, ignoreCase = true) }
                    ?: DaylineSpace(stableId("space:" + category.lowercase(java.util.Locale.ROOT)), category, categoryColor(category))
                        .also { spaces.add(it) }
                block.item.copy(spaceId = space.id, color = space.color)
            }
        }
        return IcsImportResult(added, spaces)
    }

    private fun categoryColor(category: String): ItemColor = when (category.lowercase(java.util.Locale.ROOT)) {
        "work" -> ItemColor.ROSE
        "technical learning", "learning" -> ItemColor.BLUE
        "fitness" -> ItemColor.SAGE
        "languages" -> ItemColor.AMBER
        "cs2", "planning" -> ItemColor.VIOLET
        "travel" -> ItemColor.BLUE
        else -> ItemColor.MONO
    }

    private fun stableId(key: String): String =
        UUID.nameUUIDFromBytes(key.toByteArray(Charsets.UTF_8)).toString()

    private fun parseEvent(lines: List<String>): List<IcsImportBlock> {
        val summary = property(lines, "SUMMARY")?.let(::unescape)?.ifBlank { "Imported event" }
            ?: "Imported event"
        val notes = property(lines, "DESCRIPTION")?.let(::unescape).orEmpty()
        val startLine = lines.firstOrNull { it.startsWith("DTSTART") } ?: return emptyList()
        val endLine = lines.firstOrNull { it.startsWith("DTEND") }
        val rrule = property(lines, "RRULE")

        val dateOnly = startLine.substringBefore(':').contains("VALUE=DATE")
        val startValue = startLine.substringAfter(':').trim()
        val endValue = endLine?.substringAfter(':')?.trim()

        val date: LocalDate
        val startTime: LocalTime?
        val endTime: LocalTime?
        var endDate: LocalDate? = null
        val category = property(lines, "CATEGORIES")?.let(::unescape)?.trim().orEmpty()
        val uid = property(lines, "UID")?.takeIf { it.isNotBlank() }
            ?: lines.filterNot { it.startsWith("DTSTAMP") }.joinToString("\n")
        val recurrenceId = property(lines, "RECURRENCE-ID").orEmpty()
        val id = stableId("ics:" + uid + ":" + recurrenceId)
        val timeZone = if (startValue.endsWith("Z")) "UTC" else
            startLine.substringBefore(':').split(';').firstOrNull { it.startsWith("TZID=") }
                ?.substringAfter('=')?.trim('"')?.let { runCatching { ZoneId.of(it).id }.getOrNull() }

        if (dateOnly || startValue.length == 8) {
            date = LocalDate.parse(startValue.take(8), dateFormatter)
            startTime = null
            endTime = null
        } else {
            val start = parseDateTime(startValue) ?: return emptyList()
            val end = endValue?.let(::parseDateTime)
            if (endValue != null && (end == null || !end.isAfter(start))) return emptyList()
            date = start.toLocalDate()
            startTime = start.toLocalTime()
            endTime = end?.toLocalTime()
            endDate = end?.toLocalDate()
        }

        val byDays =
            parseByDay(rrule)

        val recurrence = when {
            rrule?.contains("FREQ=DAILY") == true ->
                Recurrence.DAILY

            rrule?.contains("FREQ=MONTHLY") == true ->
                Recurrence.MONTHLY

            rrule?.contains("FREQ=WEEKLY") == true &&
                byDays == setOf(1, 2, 3, 4, 5) ->
                Recurrence.WEEKDAYS

            rrule?.contains("FREQ=WEEKLY") == true &&
                byDays == setOf(6, 7) ->
                Recurrence.WEEKENDS

            rrule?.contains("FREQ=WEEKLY") == true &&
                byDays.isNotEmpty() ->
                Recurrence.CUSTOM

            rrule?.contains("FREQ=WEEKLY") == true ->
                Recurrence.WEEKLY

            else ->
                Recurrence.ONCE
        }

        val item = DaylineItem(
            id = id,
            title = summary,
            kind = AgendaKind.EVENT,
            startDate = date,
            startTime = startTime,
            endTime = endTime,
            recurrence = recurrence,
            notes = notes,
            allDay = startTime == null,
            timeZoneId = timeZone,
            repeatDays =
                if (recurrence == Recurrence.CUSTOM) {
                    byDays
                } else {
                    emptySet()
                }
        )
        // Dayline's current event model stores a single date. Split explicit
        // overnight blocks at the end of the day so both days are populated.
        if (endDate != null && endDate.isAfter(date)) {
            if (recurrence != Recurrence.ONCE || endDate != date.plusDays(1) ||
                startTime == null || endTime == null) return emptyList()
            val first = IcsImportBlock(item.copy(endTime = LocalTime.of(23, 59, 59)), category)
            if (endTime == LocalTime.MIDNIGHT) return listOf(first)
            return listOf(first, IcsImportBlock(item.copy(
                id = stableId("ics-continuation:" + id),
                startDate = endDate,
                startTime = LocalTime.MIDNIGHT
            ), category))
        }
        return listOf(IcsImportBlock(item, category))
    }

    private fun property(lines: List<String>, name: String): String? =
        lines.firstOrNull { it.startsWith("$name:") || it.startsWith("$name;") }
            ?.substringAfter(':')

    private fun parseDateTime(value: String): LocalDateTime? {
        val clean = value.removeSuffix("Z")
        return runCatching {
            LocalDateTime.parse(clean.take(15), dateTimeFormatter)
        }.getOrNull()
    }

    private fun recurrenceRule(
        item: DaylineItem
    ): String? = when (item.recurrence) {
        Recurrence.ONCE ->
            null

        Recurrence.DAILY ->
            "FREQ=DAILY"

        Recurrence.WEEKDAYS ->
            "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR"

        Recurrence.WEEKENDS ->
            "FREQ=WEEKLY;BYDAY=SA,SU"

        Recurrence.CUSTOM -> {
            val days =
                item.repeatDays
                    .ifEmpty {
                        setOf(
                            item.startDate
                                .dayOfWeek
                                .value
                        )
                    }

            "FREQ=WEEKLY;BYDAY=" +
                days.toRruleDays()
        }

        Recurrence.WEEKLY ->
            "FREQ=WEEKLY"

        Recurrence.MONTHLY ->
            "FREQ=MONTHLY;BYMONTHDAY=" +
                item.startDate.dayOfMonth
    }

    private fun parseByDay(
        rrule: String?
    ): Set<Int> {
        val raw =
            rrule
                ?.substringAfter("BYDAY=", "")
                ?.substringBefore(';')
                ?.takeIf { it.isNotBlank() }
                ?: return emptySet()

        return raw
            .split(',')
            .mapNotNull { token ->
                when (token.trim()) {
                    "MO" -> 1
                    "TU" -> 2
                    "WE" -> 3
                    "TH" -> 4
                    "FR" -> 5
                    "SA" -> 6
                    "SU" -> 7
                    else -> null
                }
            }
            .toSet()
    }

    private fun Set<Int>.toRruleDays(): String =
        sorted()
            .mapNotNull { value ->
                when (value) {
                    1 -> "MO"
                    2 -> "TU"
                    3 -> "WE"
                    4 -> "TH"
                    5 -> "FR"
                    6 -> "SA"
                    7 -> "SU"
                    else -> null
                }
            }
            .joinToString(",")

    private fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\n", "\\n")

    private fun unescape(value: String): String = value
        .replace("\\n", "\n")
        .replace("\\,", ",")
        .replace("\\;", ";")
        .replace("\\\\", "\\")
}
