package com.pix.dayline.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.dayline.model.DaylineItem
import com.pix.dayline.model.occursOn
import com.pix.dayline.ui.theme.composeColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
private fun MonthArrow(label: String, onClick: () -> Unit) {
    Text(label, modifier = Modifier.size(48.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick).wrapContentSize(), style = MaterialTheme.typography.titleMedium.copy(fontSize = 28.sp))
}

@Composable
private fun WeekHeader(weekStartsMonday: Boolean) {
    val days = if (weekStartsMonday) listOf("M", "T", "W", "T", "F", "S", "S") else listOf("S", "M", "T", "W", "T", "F", "S")
    Row(Modifier.fillMaxWidth()) {
        days.forEachIndexed { index, day ->
            val weekend = if (weekStartsMonday) index >= 5 else index == 0 || index == 6
            Text(day, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (weekend) .58f else 1f))
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate?,
    weekStartsMonday: Boolean,
    items: List<DaylineItem>,
    onSelect: (LocalDate) -> Unit
) {
    val first = month.atDay(1)
    val firstIndex = if (weekStartsMonday) first.dayOfWeek.value - 1 else first.dayOfWeek.value % 7
    val cells = List<LocalDate?>(42) { index ->
        val day = index - firstIndex + 1
        if (day in 1..month.lengthOfMonth()) month.atDay(day) else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(Modifier.weight(1f).height(54.dp), contentAlignment = Alignment.TopStart) {
                        if (date != null) {
                            val dayItems = items.filter { it.occursOn(date) }
                            val isToday = date == today
                            val isSelected = date == selected
                            val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
                            Surface(
                                modifier = Modifier.size(44.dp)
                                    .then(if (isToday && !isSelected && selected != null) Modifier.border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = .55f), CircleShape) else Modifier)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(date) },
                                shape = CircleShape,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onBackground
                                    isToday && selected == null -> MaterialTheme.colorScheme.onBackground
                                    else -> MaterialTheme.colorScheme.background
                                },
                                contentColor = if (isSelected || (isToday && selected == null)) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium, color = if (!isSelected && !isToday && weekend) MaterialTheme.colorScheme.onSurfaceVariant else androidx.compose.ui.graphics.Color.Unspecified)
                                    Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        dayItems.take(3).forEach { item ->
                                            Box(Modifier.size(3.dp).background(if (isSelected || (isToday && selected == null)) MaterialTheme.colorScheme.background else item.color.composeColor(), CircleShape))
                                        }
                                        if (dayItems.size > 3) {
                                            Box(Modifier.width(5.dp).height(2.dp).background(if (isSelected || (isToday && selected == null)) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(99.dp)))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A single calendar sheet. Date selection is provisional until Open day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarPickerSheet(
    items: List<DaylineItem>,
    initialDate: LocalDate,
    weekStartsMonday: Boolean,
    onDismiss: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onReturnToday: () -> Unit
) {
    val today = LocalDate.now()
    var month by remember(initialDate) { mutableStateOf(YearMonth.from(initialDate)) }
    var selected by remember(initialDate) { mutableStateOf(initialDate) }
    val count = remember(items, selected) { items.count { it.occursOn(selected) } }
    ModalBottomSheet(onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Calendar.", style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = onDismiss) { Text("Close") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                MonthArrow("‹") { month = month.minusMonths(1) }
                Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())), style = MaterialTheme.typography.titleMedium)
                MonthArrow("›") { month = month.plusMonths(1) }
            }
            Spacer(Modifier.height(8.dp))
            WeekHeader(weekStartsMonday)
            Spacer(Modifier.height(6.dp))
            MonthGrid(month, today, selected, weekStartsMonday, items) { selected = it }
            Spacer(Modifier.height(14.dp))
            Text(selected.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
                style = MaterialTheme.typography.titleMedium)
            Text("$count activities", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Button(onClick = { onOpenDay(selected) }, modifier = Modifier.fillMaxWidth()) { Text("Open day") }
            TextButton(onClick = onReturnToday, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Back to today") }
        }
    }
}
