package com.pix.dayline.widgets

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.unit.ColorProvider
import com.pix.dayline.MainActivity
import com.pix.dayline.R
import com.pix.dayline.data.AndroidCalendarSync
import com.pix.dayline.data.DaylineStore
import com.pix.dayline.data.WidgetEmojiChoice
import com.pix.dayline.data.WidgetFontChoice
import com.pix.dayline.data.symbol
import com.pix.dayline.data.label
import com.pix.dayline.notifications.NowActivityScheduler
import com.pix.dayline.model.*
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val WidgetRefreshKey = longPreferencesKey("dayline_refresh_token")
private val WidgetTaskIdKey = ActionParameters.Key<String>("dayline_widget_task_id")
private val WidgetTaskDateKey = ActionParameters.Key<String>("dayline_widget_task_date")
private val WidgetLaunchActionKey = ActionParameters.Key<String>(MainActivity.EXTRA_ACTION)

class ToggleWidgetTaskAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[WidgetTaskIdKey] ?: return
        val date = parameters[WidgetTaskDateKey]
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: LocalDate.now()

        val store = DaylineStore(context)
        val items = store.loadItems()
        val task = items.firstOrNull {
            it.id == taskId &&
                it.kind == AgendaKind.TASK &&
                !it.calendarReadOnly
        } ?: return

        val updated = task.copy(
            completedDates = if (date in task.completedDates) {
                task.completedDates - date
            } else {
                task.completedDates + date
            }
        )

        store.saveItems(
            items.map { if (it.id == task.id) updated else it }
        )
        DaylineWidgetUpdater.updateAll(context)
    }
}



private fun applyWidgetFilters(
    items: List<DaylineItem>,
    preferences: WidgetInstancePrefs
): List<DaylineItem> = items.filter { item ->
    val kindVisible = when (item.kind) {
        AgendaKind.EVENT -> preferences.showEvents
        AgendaKind.TASK -> preferences.showTasks
    }
    val spaceVisible = preferences.spaceId == null || item.spaceId == preferences.spaceId
    val calendarVisible = preferences.calendarId == null || item.calendarId == preferences.calendarId
    kindVisible && spaceVisible && calendarVisible
}

private fun resolveWidgetEmoji(
    preferences: WidgetInstancePrefs,
    fallback: WidgetEmojiChoice
): String {
    val saved = preferences.emoji
        ?.takeIf { it.isNotBlank() }
        ?: return fallback.symbol

    return runCatching {
        WidgetEmojiChoice.valueOf(saved).symbol
    }.getOrDefault(saved)
}

private fun resolveWidgetFont(
    preferences: WidgetInstancePrefs,
    fallback: WidgetFontChoice
): WidgetFontChoice = runCatching {
    WidgetFontChoice.valueOf(preferences.font.orEmpty())
}.getOrDefault(fallback)

private fun liveWidgetLabel(
    context: Context,
    items: List<DaylineItem>,
    now: LocalDateTime,
    preferences: WidgetInstancePrefs
): Pair<DaylineItem, String>? {
    if (preferences.contentMode == WidgetContentMode.NEXT) return null
    val live = items.firstNotNullOfOrNull { item ->
        NowActivityScheduler.liveState(context, item, now)
    } ?: return null

    val label = when {
        live.paused &&
            preferences.showFocusState ->
            "PAUSED > ${compactTitleUnicode(live.item.title, 14)}"

        live.focus == true &&
            preferences.showFocusState ->
            "FOCUS > ${compactTitleUnicode(live.item.title, 14)}"

        live.focus == false &&
            preferences.showFocusState ->
            "REST > ${compactTitleUnicode(live.item.title, 14)}"

        else ->
            compactTitleUnicode(
                live.item.title,
                18
            )
    }
    return live.item to label
}

private data class Occurrence(
    val item: DaylineItem,
    val date: LocalDate
)

private fun todayItems(items: List<DaylineItem>, date: LocalDate): List<DaylineItem> =
    items
        .filter { it.occursOn(date) }
        .sortedWith(compareBy<DaylineItem> { it.startTime == null }.thenBy { it.startTime })

private fun nextOccurrence(items: List<DaylineItem>, now: LocalDateTime): Occurrence? {
    for (offset in 0L..30L) {
        val date = now.toLocalDate().plusDays(offset)
        val candidate = todayItems(items, date).firstOrNull { item ->
            if (date.isAfter(now.toLocalDate())) {
                true
            } else {
                val start = item.startTime
                val end = item.endTime
                when {
                    start == null -> true
                    end != null && end.isAfter(now.toLocalTime()) -> true
                    else -> !start.isBefore(now.toLocalTime())
                }
            }
        }
        if (candidate != null) return Occurrence(candidate, date)
    }
    return null
}

private fun itemLead(item: DaylineItem): String =
    when {
        item.startTime != null -> item.startTime.format(timeFormatter)
        item.kind == AgendaKind.TASK -> "TODO"
        else -> "ALL"
    }

private fun compactTitle(title: String, max: Int): String =
    compactTitleUnicode(title, max)

private fun compactTitleUnicode(
    title: String,
    maxCodePoints: Int
): String {
    val count = title.codePointCount(0, title.length)

    if (count <= maxCodePoints) {
        return title
    }

    val end = title.offsetByCodePoints(
        0,
        (maxCodePoints - 1).coerceAtLeast(1)
    )

    return title.substring(0, end) + "…"
}

private fun splitForSlide(text: String, maxChars: Int = 14): List<String> {
    val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty()) return listOf("")

    val chunks = mutableListOf<String>()
    var current = ""

    fun flush() {
        if (current.isNotBlank()) {
            chunks += current
            current = ""
        }
    }

    for (word in words) {
        if (word.length > maxChars) {
            flush()
            word.chunked(maxChars).forEach { chunks += it }
            continue
        }

        val candidate = if (current.isBlank()) word else "$current $word"
        if (candidate.length <= maxChars) {
            current = candidate
        } else {
            flush()
            current = word
        }
    }
    flush()

    return chunks.take(4)
}

private fun tintMask(bitmap: Bitmap, color: Int): Bitmap {
    val out = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
    }
    canvas.drawBitmap(bitmap, 0f, 0f, paint)
    return out
}

private fun animatedPillTextColor(context: Context): Int =
    if (
        context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
        Configuration.UI_MODE_NIGHT_YES
    ) {
        0xFFF9F5F1.toInt()
    } else {
        0xFF2D2926.toInt()
    }

private fun nextStatus(next: Occurrence?, now: LocalDateTime): String {
    if (next == null) return "OPEN"

    val start = next.item.startTime
        ?: return if (next.date == now.toLocalDate()) "TODAY"
        else next.date.dayOfWeek
            .getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
            .uppercase()

    val startDateTime = LocalDateTime.of(next.date, start)
    val minutes = Duration.between(now, startDateTime).toMinutes()

    return when {
        minutes <= 0 -> "NOW"
        minutes < 60 -> "${minutes}M"
        minutes < 24 * 60 -> "${minutes / 60}H"
        else -> next.date.dayOfWeek
            .getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
            .uppercase()
    }
}

private fun isHourBusy(items: List<DaylineItem>, date: LocalDate, hour: Int): Boolean {
    val hourStart = hour * 60
    val hourEnd = hourStart + 60

    return items.any { item ->
        if (!item.occursOn(date) || item.startTime == null) return@any false

        val start = item.startTime.hour * 60 + item.startTime.minute
        val endTime = item.endTime
        val end = if (endTime != null && endTime.isAfter(item.startTime)) {
            endTime.hour * 60 + endTime.minute
        } else {
            start + 60
        }

        start < hourEnd && end > hourStart
    }
}

@Composable
private fun WidgetText(
    text: String,
    fontChoice: WidgetFontChoice,
    scale: Float = 1f,
    color: androidx.glance.unit.ColorProvider,
    maxChars: Int = 24
) {
    if (fontChoice == WidgetFontChoice.MONO) {
        Text(
            text = text,
            style = TextStyle(
                color = color,
                fontSize = (10f * scale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        )
        return
    }

    val context = LocalContext.current
    val rendered = DotMatrixRenderer.render(
        context = context,
        rawText = text,
        fontChoice = fontChoice,
        scale = scale,
        maxChars = maxChars
    )

    Image(
        provider = ImageProvider(rendered.bitmap),
        contentDescription = text,
        modifier = GlanceModifier
            .width(rendered.widthDp.dp)
            .height(rendered.heightDp.dp),
        contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.tint(color)
    )
}


@Composable
private fun ConfiguredWidgetSurface(
    horizontalPadding: Int,
    verticalPadding: Int,
    content: @Composable () -> Unit
) {
    GlanceTheme {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(ColorProvider(R.color.widget_system_surface))
                .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                .clickable(actionStartActivity<MainActivity>())
                .padding(
                    horizontal = horizontalPadding.dp,
                    vertical = verticalPadding.dp
                )
        ) {
            content()
        }
    }
}

@Composable
private fun WidgetEmojiMark(
    emoji: String,
    size: Int
) {
    val context = LocalContext.current
    val bitmap = NotoEmojiRenderer.render(
        context = context,
        glyph = emoji,
        sizeDp = size
    )

    Image(
        provider = ImageProvider(bitmap),
        contentDescription = "Widget emoji",
        modifier = GlanceModifier.size(size.dp),
        contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface)
    )
}


@Composable
private fun SystemPill(
    strong: Boolean = false,
    horizontalPadding: Int = 7,
    verticalPadding: Int = 3,
    content: @Composable () -> Unit
) {
    Box(
        modifier = GlanceModifier
            .background(
                ColorProvider(
                    R.color.widget_event_surface
                )
            )
            .cornerRadius(30.dp)
            .padding(
                horizontal = horizontalPadding.dp,
                vertical = verticalPadding.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun DayTrack(
    items: List<DaylineItem>,
    date: LocalDate
) {
    val now = LocalDateTime.now()

    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
        repeat(8) { index ->
            val startHour = index * 3
            val endHour = startHour + 3
            val current = date == now.toLocalDate() && now.hour in startHour until endHour

            var busy = false
            for (hour in startHour until endHour) {
                if (isHourBusy(items, date, hour)) {
                    busy = true
                    break
                }
            }

            val color = when {
                current ->
                    GlanceTheme.colors.onSurface

                busy ->
                    GlanceTheme.colors.onSurfaceVariant

                else ->
                    ColorProvider(
                        R.color.widget_track_empty
                    )
            }

            Box(
                modifier = GlanceModifier.size(11.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(if (current) 9.dp else if (busy) 7.dp else 5.dp)
                        .background(color)
                        .cornerRadius(20.dp)
                ) { }
            }
        }
    }
}

@Composable
private fun AnimatedEventText(
    fullText: String,
    fontChoice: WidgetFontChoice,
    width: Int
) {
    val context = LocalContext.current
    val chunks = splitForSlide(fullText, maxChars = 14)

    if (chunks.size <= 1) {
        WidgetText(
            text = fullText,
            fontChoice = fontChoice,
            scale = 0.72f,
            color = GlanceTheme.colors.onSurface,
            maxChars = 18
        )
        return
    }

    val remoteViews = RemoteViews(context.packageName, R.layout.widget_event_flipper)
    val frameIds = intArrayOf(
        R.id.event_frame_1,
        R.id.event_frame_2,
        R.id.event_frame_3,
        R.id.event_frame_4
    )

    val color = animatedPillTextColor(context)

    frameIds.forEachIndexed { index, viewId ->
        val chunk = chunks.getOrElse(index) { chunks[index % chunks.size] }
        val rendered = DotMatrixRenderer.render(
            context = context,
            rawText = chunk,
            fontChoice = fontChoice,
            scale = 0.72f,
            maxChars = 14
        )
        remoteViews.setImageViewBitmap(viewId, tintMask(rendered.bitmap, color))
    }

    AndroidRemoteViews(
        remoteViews = remoteViews,
        modifier = GlanceModifier
            .width(width.dp)
            .height(18.dp)
    )
}

@Composable
private fun SystemEventPill(
    item: DaylineItem,
    strong: Boolean,
    fontChoice: WidgetFontChoice,
    autoSlide: Boolean,
    width: Int? = null,
    overrideText: String? = null,
    occurrenceDate: LocalDate = LocalDate.now()
) {
    val isTask = item.kind == AgendaKind.TASK

    val base = GlanceModifier
        .background(
            ColorProvider(
                R.color.widget_event_surface
            )
        )
        .cornerRadius(30.dp)
        .padding(
            horizontal = 10.dp,
            vertical = 5.dp
        )

    val sizedModifier =
        if (width != null) {
            base.width(width.dp)
        } else {
            base.fillMaxWidth()
        }

    val modifier = if (isTask && !item.calendarReadOnly) {
        sizedModifier.clickable(
            actionRunCallback<ToggleWidgetTaskAction>(
                actionParametersOf(
                    WidgetTaskIdKey to item.id,
                    WidgetTaskDateKey to occurrenceDate.toString()
                )
            )
        )
    } else {
        sizedModifier
    }

    val complete =
        overrideText
            ?: "${if (isTask) "+" else ">"} " +
                "${item.title} ${itemLead(item)}"

    val compact =
        overrideText
            ?: "${if (isTask) "+" else ">"} " +
                "${compactTitleUnicode(item.title, 13)} " +
                itemLead(item)

    val dotSafe =
        DotMatrixRenderer.canRender(complete)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        when {
            autoSlide &&
                complete.length > 18 &&
                strong &&
                !isTask &&
                dotSafe -> {
                AnimatedEventText(
                    fullText = complete,
                    fontChoice = fontChoice,
                    width = (width ?: 154) - 20
                )
            }

            dotSafe -> {
                WidgetText(
                    text = compact,
                    fontChoice = fontChoice,
                    scale = 0.80f,
                    color =
                        GlanceTheme.colors.onSurface,
                    maxChars = 22
                )
            }

            else -> {
                // Native Glance Text preserves &, emoji, accented names,
                // Arabic/CJK and other Unicode rather than showing '?'.
                Text(
                    text = compact,
                    style = TextStyle(
                        color =
                            GlanceTheme.colors.onSurface,
                        fontSize = 10.sp,
                        fontWeight =
                            FontWeight.Medium,
                        fontFamily =
                            if (
                                fontChoice ==
                                WidgetFontChoice.MONO
                            ) {
                                FontFamily.Monospace
                            } else {
                                FontFamily.SansSerif
                            }
                    ),
                    maxLines = 1
                )
            }
        }
    }
}



/**
 * Pulse 3×1
 * Full neutral system surface + Noto Emoji + dot-matrix typography.
 */
@Composable
private fun DesignedWidget(instance: WidgetInstancePrefs, items: List<DaylineItem>) {
    val context = LocalContext.current
    val size = LocalSize.current
    val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val snapshot = designSnapshot(items, LocalDateTime.now(), instance.contentMode)
    val bitmap = renderDesign(instance.design, snapshot,
        size.width.value.toInt().coerceAtLeast(1), size.height.value.toInt().coerceAtLeast(1), dark)
    GlanceTheme {
        Box(
            modifier = GlanceModifier.fillMaxSize().appWidgetBackground()
                .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = snapshot.description,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
    }
}

open class DaylineCompactWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            currentState(WidgetRefreshKey)
            val store = DaylineStore(context)
            val savedInstance = store.loadWidgetInstancePrefs(appWidgetId)
            val instance = if (this@DaylineCompactWidget is DaylineCardWidget &&
                savedInstance.design == WidgetDesign.CLASSIC) savedInstance.copy(design = WidgetDesign.ACTIVITY_TICKET)
                else savedInstance
            val merged = AndroidCalendarSync.mergedItems(
                context = context,
                local = store.loadItems(),
                enabled = store.loadCalendarSyncEnabled(),
                preferences = store.loadCalendarPreferences(),
                from = LocalDate.now().minusDays(1),
                to = LocalDate.now().plusDays(31)
            )
            val items = applyWidgetFilters(merged, instance)
            if (instance.design != WidgetDesign.CLASSIC) {
                DesignedWidget(instance, items)
                return@provideContent
            }
            val now = LocalDateTime.now()
            val today = now.toLocalDate()
            val live = liveWidgetLabel(context, items, now, instance)
            val next = if (instance.contentMode == WidgetContentMode.CURRENT) null else nextOccurrence(items, now)
            val widgetFont = resolveWidgetFont(instance, store.loadWidgetFontChoice())
            val widgetEmoji = resolveWidgetEmoji(instance, store.loadWidgetEmojiChoice())
            val widgetAutoSlide = instance.autoSlideLongTitles

            ConfiguredWidgetSurface(horizontalPadding = 0, verticalPadding = 6) {
                val freeText = GlanceTheme.colors.onSurface
                val freeMuted = GlanceTheme.colors.onSurfaceVariant

                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier.width(56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        WidgetEmojiMark(
                            widgetEmoji,
                            34
                        )
                    }

                    Box(
                        modifier = GlanceModifier
                            .width(1.dp)
                            .height(48.dp)
                            .background(
                                freeMuted
                            )
                    ) { }

                    Spacer(
                        GlanceModifier.width(11.dp)
                    )

                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(end = 11.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                            WidgetText(
                                today.dayOfWeek
                                    .getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
                                    .uppercase(),
                                widgetFont,
                                scale = 0.72f,
                                color = freeText
                            )

                            Spacer(GlanceModifier.width(5.dp))

                            SystemPill(strong = true, horizontalPadding = 6, verticalPadding = 2) {
                                WidgetText(
                                    today.dayOfMonth.toString(),
                                    widgetFont,
                                    scale = 0.64f,
                                    color = GlanceTheme.colors.onSurface
                                )
                            }

                            Spacer(GlanceModifier.width(4.dp))

                            SystemPill(horizontalPadding = 6, verticalPadding = 2) {
                                WidgetText(
                                    today.month
                                        .getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
                                        .uppercase(),
                                    widgetFont,
                                    scale = 0.58f,
                                    color = GlanceTheme.colors.onSurface
                                )
                            }

                            Spacer(GlanceModifier.width(4.dp))

                            Box(
                                modifier = GlanceModifier
                                    .clickable(
                                        actionStartActivity<MainActivity>(
                                            actionParametersOf(
                                                WidgetLaunchActionKey to MainActivity.ACTION_QUICK_ADD
                                            )
                                        )
                                    )
                                    .background(ColorProvider(R.color.widget_event_surface))
                                    .cornerRadius(30.dp)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                WidgetText(
                                    "+ ADD",
                                    widgetFont,
                                    scale = 0.52f,
                                    color = GlanceTheme.colors.onSurface
                                )
                            }

                            Spacer(GlanceModifier.width(4.dp))

                            SystemPill(strong = true, horizontalPadding = 6, verticalPadding = 2) {
                                WidgetText(
                                    nextStatus(next, now),
                                    widgetFont,
                                    scale = 0.56f,
                                    color = GlanceTheme.colors.onSurface
                                )
                            }
                        }

                        Spacer(GlanceModifier.height(4.dp))

                        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                            if (live != null) {
                                SystemEventPill(
                                    item = live.first,
                                    strong = true,
                                    fontChoice = widgetFont,
                                    autoSlide = widgetAutoSlide,
                                    width = null,
                                    overrideText = live.second
                                )
                            } else if (next == null) {
                                Box(
                                    modifier = GlanceModifier
                                        .fillMaxWidth()
                                        .background(
                                            ColorProvider(
                                                R.color.widget_event_surface
                                            )
                                        )
                                        .cornerRadius(30.dp)
                                        .padding(
                                            horizontal = 8.dp,
                                            vertical = 4.dp
                                        )
                                ) {
                                    WidgetText(
                                        "YOUR DAY IS CLEAR",
                                        widgetFont,
                                        scale = 0.69f,
                                        color = GlanceTheme.colors.onSurface,
                                        maxChars = 20
                                    )
                                }
                            } else {
                                SystemEventPill(
                                    item = next.item,
                                    strong = true,
                                    fontChoice = widgetFont,
                                    autoSlide = widgetAutoSlide,
                                    width = null,
                                    occurrenceDate = next.date
                                )
                            }
                        }

                        Spacer(GlanceModifier.height(4.dp))

                        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                            WidgetText(
                                "AM",
                                widgetFont,
                                scale = 0.48f,
                                color = freeText
                            )
                            Spacer(GlanceModifier.width(4.dp))
                            DayTrack(items = items, date = today)
                            Spacer(GlanceModifier.width(4.dp))
                            WidgetText(
                                "PM",
                                widgetFont,
                                scale = 0.48f,
                                color = freeText
                            )
                        }
                    }
                }
            }
        }
    }
}

class DaylineCardWidget : DaylineCompactWidget()

class DaylineCardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DaylineCardWidget()
}

class DaylineCompactWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DaylineCompactWidget()
}

/**
 * Orbit 2×2
 * System background and system pills, but the display typography uses the same dot matrix.
 */
class DaylineSquareWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            currentState(WidgetRefreshKey)
            val store = DaylineStore(context)
            val instance = store.loadWidgetInstancePrefs(appWidgetId)
            val merged = AndroidCalendarSync.mergedItems(
                context = context,
                local = store.loadItems(),
                enabled = store.loadCalendarSyncEnabled(),
                preferences = store.loadCalendarPreferences(),
                from = LocalDate.now().minusDays(1),
                to = LocalDate.now().plusDays(31)
            )
            val items = applyWidgetFilters(merged, instance)
            if (instance.design != WidgetDesign.CLASSIC) {
                DesignedWidget(instance, items)
                return@provideContent
            }
            val today = LocalDate.now()
            val now = LocalDateTime.now()
            val live = liveWidgetLabel(context, items, now, instance)
            val agenda = if (live != null && instance.contentMode != WidgetContentMode.NEXT) {
                listOf(live.first) + todayItems(items, today).filterNot { it.id == live.first.id }.take(1)
            } else {
                todayItems(items, today).take(2)
            }
            val busyHours = (0..23).count { isHourBusy(items, today, it) }
            val freeHours = 24 - busyHours
            val widgetFont = resolveWidgetFont(instance, store.loadWidgetFontChoice())
            val widgetAutoSlide = instance.autoSlideLongTitles

            ConfiguredWidgetSurface(horizontalPadding = 11, verticalPadding = 11) {
                Column(GlanceModifier.fillMaxSize()) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        WidgetText(
                            today.dayOfMonth.toString(),
                            widgetFont,
                            scale = 1.15f,
                            color = GlanceTheme.colors.onSurface
                        )

                        Spacer(GlanceModifier.width(8.dp))

                        Column {
                            WidgetText(
                                today.dayOfWeek
                                    .getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
                                    .uppercase(),
                                widgetFont,
                                scale = 0.60f,
                                color = GlanceTheme.colors.onSurface
                            )
                            Spacer(GlanceModifier.height(2.dp))
                            WidgetText(
                                today.month
                                    .getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
                                    .uppercase(),
                                widgetFont,
                                scale = 0.52f,
                                color = GlanceTheme.colors.onSurfaceVariant
                            )
                        }

                        Spacer(GlanceModifier.width(7.dp))

                        Box(
                            modifier = GlanceModifier
                                .clickable(
                                    actionStartActivity<MainActivity>(
                                        actionParametersOf(
                                            WidgetLaunchActionKey to MainActivity.ACTION_QUICK_ADD
                                        )
                                    )
                                )
                                .background(ColorProvider(R.color.widget_event_surface))
                                .cornerRadius(30.dp)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            WidgetText(
                                "+",
                                widgetFont,
                                scale = 0.66f,
                                color = GlanceTheme.colors.onSurface
                            )
                        }

                        Spacer(GlanceModifier.width(5.dp))

                        SystemPill(strong = busyHours > 0) {
                            WidgetText(
                                "$freeHours H FREE",
                                widgetFont,
                                scale = 0.50f,
                                color = if (busyHours > 0) GlanceTheme.colors.onSurface
                                else GlanceTheme.colors.onSurface
                            )
                        }
                    }

                    Spacer(GlanceModifier.height(9.dp))

                    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                        WidgetText(
                            "AM",
                            widgetFont,
                            scale = 0.45f,
                            color = GlanceTheme.colors.onSurfaceVariant
                        )
                        Spacer(GlanceModifier.width(4.dp))
                        DayTrack(items, today)
                        Spacer(GlanceModifier.width(4.dp))
                        WidgetText(
                            "PM",
                            widgetFont,
                            scale = 0.45f,
                            color = GlanceTheme.colors.onSurfaceVariant
                        )
                    }

                    Spacer(GlanceModifier.height(9.dp))

                    if (agenda.isEmpty()) {
                        SystemPill(strong = true) {
                            WidgetText(
                                "YOUR DAY IS WIDE OPEN",
                                widgetFont,
                                scale = 0.58f,
                                color = GlanceTheme.colors.onSurface,
                                maxChars = 22
                            )
                        }
                        Spacer(GlanceModifier.height(7.dp))
                        SystemPill {
                            WidgetText(
                                "TAP TO PLAN",
                                widgetFont,
                                scale = 0.58f,
                                color = GlanceTheme.colors.onSurface
                            )
                        }
                    } else {
                        agenda.forEachIndexed { index, item ->
                            Column {
                                SystemEventPill(
                                    item = item,
                                    strong = index == 0,
                                    fontChoice = widgetFont,
                                    autoSlide = widgetAutoSlide,
                                    overrideText = if (index == 0 && live != null) live.second else null,
                                    occurrenceDate = today
                                )
                                if (index != agenda.lastIndex) {
                                    Spacer(GlanceModifier.height(6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class DaylineSquareWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DaylineSquareWidget()
}

class DaylineLockWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            currentState(WidgetRefreshKey)
            val store = DaylineStore(context)
            val instance = store.loadWidgetInstancePrefs(appWidgetId)
            val merged = AndroidCalendarSync.mergedItems(
                context = context,
                local = store.loadItems(),
                enabled = store.loadCalendarSyncEnabled(),
                preferences = store.loadCalendarPreferences(),
                from = LocalDate.now().minusDays(1),
                to = LocalDate.now().plusDays(31)
            )
            val items = applyWidgetFilters(merged, instance)
            if (instance.design != WidgetDesign.CLASSIC) {
                DesignedWidget(instance, items)
                return@provideContent
            }
            val now = LocalDateTime.now()
            val live = liveWidgetLabel(context, items, now, instance)
            val next = if (instance.contentMode == WidgetContentMode.CURRENT) null else nextOccurrence(items, now)
            val widgetFont = resolveWidgetFont(instance, store.loadWidgetFontChoice())
            val widgetEmoji = resolveWidgetEmoji(instance, store.loadWidgetEmojiChoice())

            GlanceTheme {
                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .appWidgetBackground()
                        .background(ColorProvider(R.color.widget_system_surface))
                        .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                        .clickable(actionStartActivity<MainActivity>())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    WidgetEmojiMark(widgetEmoji, 32)

                    Spacer(GlanceModifier.width(9.dp))

                    Column {
                        WidgetText(
                            text = now.dayOfWeek
                                .getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
                                .uppercase() +
                                " ${now.dayOfMonth} " +
                                now.month
                                    .getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
                                    .uppercase(),
                            fontChoice = widgetFont,
                            scale = 0.58f,
                            color = GlanceTheme.colors.onSurface,
                            maxChars = 16
                        )

                        Spacer(GlanceModifier.height(4.dp))

                        val text = if (live != null) {
                            live.second
                        } else if (next == null) {
                            "DAY CLEAR"
                        } else {
                            val start = next.item.startTime
                            val end = next.item.endTime
                            val active =
                                next.date == now.toLocalDate() &&
                                start != null &&
                                end != null &&
                                !now.toLocalTime().isBefore(start) &&
                                now.toLocalTime().isBefore(end)

                            if (active) {
                                "NOW  ${compactTitle(next.item.title, 12)}"
                            } else {
                                "NEXT ${compactTitle(next.item.title, 11)} ${itemLead(next.item)}"
                            }
                        }

                        WidgetText(
                            text = text,
                            fontChoice = widgetFont,
                            scale = 0.68f,
                            color = GlanceTheme.colors.onSurface,
                            maxChars = 22
                        )
                    }
                }
            }
        }
    }
}

class DaylineLockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DaylineLockWidget()
}

object DaylineWidgetUpdater {
    suspend fun updateAll(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        val token = System.nanoTime()

        val compact = DaylineCompactWidget()
        manager.getGlanceIds(DaylineCompactWidget::class.java).forEach { id ->
            updateAppWidgetState(context, id) { prefs ->
                prefs[WidgetRefreshKey] = token
            }
            compact.update(context, id)
        }

        val card = DaylineCardWidget()
        manager.getGlanceIds(DaylineCardWidget::class.java).forEach { id ->
            updateAppWidgetState(context, id) { prefs ->
                prefs[WidgetRefreshKey] = token
            }
            card.update(context, id)
        }

        val square = DaylineSquareWidget()
        manager.getGlanceIds(DaylineSquareWidget::class.java).forEach { id ->
            updateAppWidgetState(context, id) { prefs ->
                prefs[WidgetRefreshKey] = token
            }
            square.update(context, id)
        }

        val lock = DaylineLockWidget()
        manager.getGlanceIds(DaylineLockWidget::class.java).forEach { id ->
            updateAppWidgetState(context, id) { prefs ->
                prefs[WidgetRefreshKey] = token
            }
            lock.update(context, id)
        }
    }
}
