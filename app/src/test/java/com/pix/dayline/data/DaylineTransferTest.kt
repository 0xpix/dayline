package com.pix.dayline.data

import com.pix.dayline.model.AgendaKind
import com.pix.dayline.model.DaylineItem
import com.pix.dayline.model.Recurrence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class DaylineTransferTest {
    @Test
    fun largeProgrammeParsesAndReimportsWithoutDuplicates() {
        val raw = buildString {
            appendLine("BEGIN:VCALENDAR")
            repeat(3000) { i ->
                val date = LocalDate.of(2026, 12, 7).plusDays((i / 12).toLong())
                val stamp = date.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
                val hour = (i % 12 + 6).toString().padStart(2, '0')
                appendLine("BEGIN:VEVENT")
                appendLine("UID:stress-$i")
                appendLine("DTSTART;TZID=Europe/Berlin:${stamp}T${hour}0000")
                appendLine("DTEND;TZID=Europe/Berlin:${stamp}T${hour}3000")
                appendLine("SUMMARY:Activity $i")
                appendLine("CATEGORIES:Technical learning")
                appendLine("END:VEVENT")
            }
            appendLine("END:VCALENDAR")
        }
        val preview = DaylineTransfer.previewIcs(raw)
        assertEquals(3000, preview.sourceEvents)
        assertEquals(0, preview.skippedEvents)
        val first = DaylineTransfer.prepareImport(preview, emptyList(), emptyList())
        assertEquals(3000, first.items.size)
        assertEquals(1, first.spaces.size)
        val second = DaylineTransfer.prepareImport(DaylineTransfer.previewIcs(raw), first.items, first.spaces)
        assertTrue(second.items.isEmpty())
    }

    @Test
    fun programmeImportMapsCategoriesAndDeduplicates() {
        val raw = """
            BEGIN:VCALENDAR
            X-WR-CALNAME:Study programme
            BEGIN:VEVENT
            UID:example-1
            DTSTART;TZID=Europe/Berlin:20261207T163000
            DTEND;TZID=Europe/Berlin:20261207T171500
            SUMMARY:Python: Variables\, types
            CATEGORIES:Technical learning
            DESCRIPTION:Study and
              practise\; take notes.
            END:VEVENT
            BEGIN:VEVENT
            UID:example-2
            DTSTART;TZID=Europe/Berlin:20261207T210000
            DTEND;TZID=Europe/Berlin:20261208T053000
            SUMMARY:Sleep
            CATEGORIES:Recovery
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()
        val preview = DaylineTransfer.previewIcs(raw)
        assertEquals("Study programme", preview.name)
        assertEquals(2, preview.sourceEvents)
        assertEquals(0, preview.skippedEvents)
        assertEquals(3, preview.blocks.size)
        val result = DaylineTransfer.prepareImport(preview, emptyList(), emptyList())
        assertEquals(2, result.spaces.size)
        val study = result.items.first()
        assertEquals("Python: Variables, types", study.title)
        assertEquals("Study and practise; take notes.", study.notes)
        assertEquals("Europe/Berlin", study.timeZoneId)
        assertEquals("Technical learning", result.spaces.single { it.id == study.spaceId }.name)
        val sleep = result.items.filter { it.title == "Sleep" }
        assertEquals(LocalTime.of(23, 59, 59), sleep.first().endTime)
        assertEquals(LocalDate.of(2026, 12, 8), sleep.last().startDate)
        assertEquals(LocalTime.MIDNIGHT, sleep.last().startTime)
        assertEquals(LocalTime.of(5, 30), sleep.last().endTime)
        val second = DaylineTransfer.prepareImport(DaylineTransfer.previewIcs(raw), result.items, result.spaces)
        assertTrue(second.items.isEmpty())
        assertEquals(result.spaces, second.spaces)
        val onlyStudy = DaylineTransfer.prepareImport(preview, emptyList(), emptyList(), setOf("Technical learning"))
        assertEquals(1, onlyStudy.items.size)
        assertEquals(1, onlyStudy.spaces.size)
    }

    @Test
    fun icsRoundTripPreservesNotes() {
        val item = DaylineItem(
            id = "event-1",
            title = "LUMEN review",
            kind = AgendaKind.EVENT,
            startDate = LocalDate.of(2026, 9, 28),
            startTime = LocalTime.of(11, 0),
            endTime = LocalTime.of(12, 30),
            recurrence = Recurrence.ONCE,
            notes = "Bring model sketch, paper notes, and the validation questions."
        )

        val exported = DaylineTransfer.exportIcs(listOf(item))

        assertTrue(exported.contains("DESCRIPTION:Bring model sketch"))
        val imported = DaylineTransfer.importIcs(exported).single()
        assertEquals(item.title, imported.title)
        assertEquals(item.notes, imported.notes)
        assertEquals(item.startDate, imported.startDate)
        assertEquals(item.startTime, imported.startTime)
        assertEquals(item.endTime, imported.endTime)
    }
}
