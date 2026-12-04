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
        assertEquals("NOW · 30m left", rhythmStatus(state))
        assertEquals("NEXT · lunch 12:00", rhythmUpcoming(state))
        val upcoming = designSnapshot(items, now, WidgetContentMode.NEXT)
        assertEquals("NEXT · in 1h 30m", rhythmStatus(upcoming))
        assertEquals("12:00 – 13:00", rhythmUpcoming(upcoming))
        assertEquals(3, state.blocks.size)
        assertEquals(600, state.blocks[1].start)
        assertEquals(660, state.blocks[1].end)
        assertEquals("lunch", designSnapshot(items, now, WidgetContentMode.NEXT).title)
        assertEquals("", designSnapshot(items, now, WidgetContentMode.CURRENT).next)
    }

    @Test fun referenceLayoutKeepsEveryRowAtRealCompactSizes() {
        for ((w, h) in listOf(180f to 40f, 200f to 56f, 240f to 70f, 280f to 82f, 300f to 140f)) {
            val g = rhythmGeometry(w, h)
            assertTrue(g.dateY < g.barTop)
            assertTrue(g.barBottom < g.endpointsY)
            assertTrue(g.endpointsY < g.titleY - g.titleSize * .75f)
            assertTrue(g.titleY < g.footerY - g.footerSize * .75f)
            assertTrue(g.footerY < h)
            assertEquals(g.left, g.xAt(0), .001f)
            assertEquals(g.right, g.xAt(1440), .001f)
            assertEquals((g.left + g.right) / 2, g.xAt(720), .001f)
            assertTrue(g.titleSize > g.footerSize)
        }
    }

    @Test fun freeDayHasNoInventedEvents() {
        val state = designSnapshot(emptyList(), date.atStartOfDay(), WidgetContentMode.SMART)
        assertEquals("FREE", state.status)
        assertTrue(state.blocks.isEmpty())
        assertEquals(WidgetDesign.CLASSIC, WidgetInstancePrefs(1).design)
    }
}
