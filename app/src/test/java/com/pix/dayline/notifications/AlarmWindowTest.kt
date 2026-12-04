package com.pix.dayline.notifications

import com.pix.dayline.model.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class AlarmWindowTest {
    @Test fun largeProgrammeOnlySchedulesNearestBoundedWindow() {
        val now = LocalDateTime.of(2026, 12, 4, 19, 0)
        val items = (0 until 3000).map { i ->
            val start = now.plusMinutes(i * 5L)
            DaylineItem(id = "event-$i", title = "Event $i", kind = AgendaKind.EVENT,
                startDate = start.toLocalDate(), startTime = start.toLocalTime(),
                endTime = start.toLocalTime().plusMinutes(4), recurrence = Recurrence.ONCE)
        }.reversed()
        val selected = boundedAlarmCandidates(items, now) { item, _ ->
            item.startDate.atTime(requireNotNull(item.startTime))
        }
        assertEquals(MAX_WINDOW_ITEMS, selected.size)
        assertEquals("event-0", selected.first().id)
        assertEquals("event-47", selected.last().id)
        assertEquals(3000, items.size)
    }
}
