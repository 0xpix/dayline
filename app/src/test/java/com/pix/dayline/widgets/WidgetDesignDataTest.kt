package com.pix.dayline.widgets

import com.pix.dayline.model.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class WidgetDesignDataTest {
    private val date = LocalDate.of(2026, 12, 7)
    private fun item(id: String, start: Int, end: Int) = DaylineItem(
        id = id, title = id, kind = AgendaKind.EVENT, startDate = date,
        startTime = LocalTime.of(start, 0), endTime = LocalTime.of(end, 0),
        recurrence = Recurrence.ONCE, color = ItemColor.BLUE
    )

    @Test fun smartShowsActiveAndActualUpcoming() {
        val items = listOf(item("past", 8, 9), item("study", 10, 11), item("lunch", 12, 13))
        val now = LocalDateTime.of(date, LocalTime.of(10, 30))
        val state = designSnapshot(items, now, WidgetContentMode.SMART)
        assertEquals("study", state.title)
        assertEquals("NOW", state.status)
        assertEquals("30m left", state.timing)
        assertEquals(.5f, state.progress, .001f)
        assertTrue(state.next.contains("lunch"))
        assertEquals(3, state.blocks.size)
        assertEquals(600, state.blocks[1].start)
        assertEquals(660, state.blocks[1].end)
        assertEquals("lunch", designSnapshot(items, now, WidgetContentMode.NEXT).title)
        assertEquals("", designSnapshot(items, now, WidgetContentMode.CURRENT).next)
    }

    @Test fun freeDayHasNoInventedEvents() {
        val state = designSnapshot(emptyList(), date.atStartOfDay(), WidgetContentMode.SMART)
        assertEquals("FREE", state.status)
        assertTrue(state.blocks.isEmpty())
        assertEquals(WidgetDesign.CLASSIC, WidgetInstancePrefs(1).design)
    }
}
