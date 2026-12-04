package com.pix.dayline.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.dayline.model.DaylineItem
import com.pix.dayline.model.WidgetContentMode
import com.pix.dayline.widgets.designSnapshot
import com.pix.dayline.widgets.rhythmArgb
import com.pix.dayline.widgets.rhythmBlocks
import com.pix.dayline.widgets.rhythmStatus
import com.pix.dayline.widgets.rhythmUpcoming
import java.time.LocalDate
import java.time.LocalDateTime

/** Full-width, cardless Day Rhythm. The data/palette match the widget. */
@Composable
fun DayRhythmHeader(items: List<DaylineItem>, date: LocalDate, now: LocalDateTime, modifier: Modifier = Modifier) {
    val isToday = date == now.toLocalDate()
    val state = remember(items, now, isToday) {
        if (isToday) designSnapshot(items, now, WidgetContentMode.SMART) else null
    }
    val blocks = remember(items, date) { rhythmBlocks(items, date) }
    val ink = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    val track = if (dark) Color(0xFF292929) else Color(0xFFE3E1DC)
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(23.dp).semantics {
            contentDescription = "24-hour activity timeline"
        }) {
            val top = 4.dp.toPx()
            val height = 15.dp.toPx()
            val radius = CornerRadius(4.dp.toPx())
            drawRoundRect(track, Offset(0f, top), Size(size.width, height), radius)
            blocks.forEach { block ->
                val x = size.width * block.start / 1440f
                val end = size.width * block.end / 1440f
                val w = (end - x - 1.dp.toPx()).coerceAtLeast(.5f)
                    .coerceAtMost((size.width - x).coerceAtLeast(0f))
                if (w > 0) drawRoundRect(Color(rhythmArgb(block.color, dark)), Offset(x,top),
                    Size(w,height), CornerRadius(2.dp.toPx()))
            }
            if (isToday) {
                val x = (size.width * (now.hour * 60 + now.minute) / 1440f).coerceIn(1.dp.toPx(), (size.width-1.dp.toPx()).coerceAtLeast(1.dp.toPx()))
                drawLine(ink, Offset(x,0f), Offset(x,size.height), strokeWidth = 2.dp.toPx())
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("00:00", color = muted, style = MaterialTheme.typography.labelSmall)
            Text("24:00", color = muted, style = MaterialTheme.typography.labelSmall)
        }
        if (state != null) {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                RhythmActivity(rhythmStatus(state), state.rhythmNowTitle ?: "FREE", Modifier.weight(1f))
                RhythmActivity(rhythmUpcoming(state).ifBlank { "NEXT" }, state.rhythmNextTitle ?: "—", Modifier.weight(1f), true)
            }
        }
    }
}

@Composable
private fun RhythmActivity(label: String, title: String, modifier: Modifier, right: Boolean = false) {
    val align = if (right) TextAlign.End else TextAlign.Start
    Column(modifier) {
        Text(label.ifBlank { " " }, color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = align, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.titleLarge.copy(fontSize = 23.sp, lineHeight = 27.sp),
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = align, modifier = Modifier.fillMaxWidth())
    }
}
