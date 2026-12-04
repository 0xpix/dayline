package com.pix.dayline.ui.settings

import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.pix.dayline.BuildConfig
import com.pix.dayline.data.*
import com.pix.dayline.glyph.GlyphVisualPreferencesStore
import com.pix.dayline.model.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.sp
import com.pix.dayline.ui.glyph.GlyphMatrixPreview
import com.pix.dayline.updates.GithubBetaUpdater
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class SettingsPage(val title: String, val description: String = "") {
    INDEX("Settings"),
    APPEARANCE("Appearance", "Theme, typography and widgets"),
    CALENDAR("Calendar", "Calendar sync and weekly preferences"),
    NOTIFICATIONS("Notifications", "Reminders and live activity"),
    DATA("Data & privacy", "Backup, import and your data"),
    ABOUT("About", "Updates, version and information"),
    WIDGETS("Widgets"),
    ACTIVITIES("Existing activities"),
    ADVANCED("Advanced");

    fun parent(): SettingsPage = when (this) {
        WIDGETS -> APPEARANCE
        ACTIVITIES -> DATA
        ADVANCED -> ABOUT
        else -> INDEX
    }
}

private enum class SettingsSheet {
    APPEARANCE,
    APP_FONT,
    CALENDARS,
    GLYPH,
    UPDATE,
    CHANGELOG,
    PRIVACY,
    DIAGNOSTICS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    appearance: Appearance,
    fontChoice: FontChoice,
    widgetFontChoice: WidgetFontChoice,
    widgetEmojiChoice: WidgetEmojiChoice,
    widgetAutoSlide: Boolean,
    glyphPreferences: GlyphPreferences,
    glyphHardwareStatus: GlyphHardwareStatus,
    nowActivityEnabled: Boolean,
    calendarSyncEnabled: Boolean,
    calendarPreferences: CalendarPreferences,
    deviceCalendars: List<DeviceCalendar>,
    spaces: List<DaylineSpace>,
    lastCalendarSyncAt: Long?,
    calendarSyncError: String?,
    autoBetaUpdates: Boolean,
    updateState: UpdateUiState,
    showOrb: Boolean,
    weekStartsMonday: Boolean,
    onAppearance: (Appearance) -> Unit,
    onFontChoice: (FontChoice) -> Unit,
    onWidgetFontChoice: (WidgetFontChoice) -> Unit,
    onWidgetEmojiChoice: (WidgetEmojiChoice) -> Unit,
    onWidgetAutoSlide: (Boolean) -> Unit,
    onGlyphPreferences: (GlyphPreferences) -> Unit,
    onGlyphTest: (DaylineGlyphSignal) -> Unit,
    onOpenGlyphManager: () -> Unit,
    onNowActivityEnabled: (Boolean) -> Unit,
    onCalendarSyncEnabled: (Boolean) -> Unit,
    onCalendarPreferences: (CalendarPreferences) -> Unit,
    onAutoBetaUpdates: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onExportIcs: () -> Unit,
    onImportIcs: () -> Unit,
    onShowOrb: (Boolean) -> Unit,
    onWeekStart: (Boolean) -> Unit,
    onManageTasks: () -> Unit = {},
    onManageCategories: () -> Unit = {},
    onToday: () -> Unit
) {
    val context = LocalContext.current
    var openSheet by remember { mutableStateOf<SettingsSheet?>(null) }
    var pendingChangelog by remember { mutableStateOf(false) }
    var section by rememberSaveable { mutableStateOf(SettingsPage.INDEX) }
    val beta = BuildConfig.UPDATE_CHANNEL == "GitHub beta"
    BackHandler(enabled = section != SettingsPage.INDEX && openSheet == null) { section = section.parent() }

    @Suppress("UNUSED_VARIABLE")
    val widgetSettingsOwnedByWidget = listOf(
        widgetFontChoice,
        widgetEmojiChoice,
        widgetAutoSlide,
        onWidgetFontChoice,
        onWidgetEmojiChoice,
        onWidgetAutoSlide
    )

    LaunchedEffect(
        updateState.status,
        updateState.release?.tagName,
        updateState.missedReleases.size,
        updateState.releaseHistory.size
    ) {
        if (pendingChangelog && updateState.status != UpdateStatus.CHECKING) {
            if (updateState.releaseHistory.isNotEmpty()) openSheet = SettingsSheet.CHANGELOG
            pendingChangelog = false
        } else if (
            updateState.status == UpdateStatus.AVAILABLE &&
            updateState.release != null &&
            updateState.missedReleases.isNotEmpty()
        ) {
            openSheet = SettingsSheet.UPDATE
        }
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(
            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        )
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (section != SettingsPage.INDEX) {
                Box(Modifier.size(44.dp).semantics { contentDescription = "Back to settings" }
                    .clickable { section = section.parent() }, contentAlignment = Alignment.Center) {
                    Text("‹", fontSize = 32.sp)
                }
            }
            Text(section.title, style = if (section == SettingsPage.INDEX) MaterialTheme.typography.displayMedium.copy(fontSize = 38.sp)
                else MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            if (section == SettingsPage.INDEX) {
                Surface(Modifier.size(44.dp).semantics { contentDescription = "Close settings" }.clickable(onClick = onToday),
                    shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = .78f)) {
                    Box(contentAlignment = Alignment.Center) { Text("×", fontSize = 26.sp) }
                }
            }
        }
        // Each section owns a separate scroll position; the index stays short.
        key(section) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 28.dp)) {
                when (section) {
                    SettingsPage.INDEX -> {
                        listOf(SettingsPage.APPEARANCE, SettingsPage.CALENDAR, SettingsPage.NOTIFICATIONS,
                            SettingsPage.DATA, SettingsPage.ABOUT).forEachIndexed { index, destination ->
                            if (index > 0) SettingsDivider()
                            SettingsIndexRow(destination) { section = destination }
                        }
                        Spacer(Modifier.height(24.dp))
                        Text("DAYLINE" + (if (beta) " β" else "") + " · " + BuildConfig.VERSION_NAME.removeSuffix(".beta"),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterHorizontally))
                    }
                    SettingsPage.APPEARANCE -> {
                        SelectorRow("Theme", appearanceLabel(appearance)) { openSheet = SettingsSheet.APPEARANCE }
                SelectorRow("Font", fontLabel(fontChoice)) { openSheet = SettingsSheet.APP_FONT }
                ToggleSettingRow("Day Rhythm", showOrb, onShowOrb)
                        SectionGap()
                        SettingsSubhead("Home screen")
                        SelectorRow("Widgets", "Configure") { section = SettingsPage.WIDGETS }
                        if (beta && glyphHardwareStatus.available) { SelectorRow("Dayline Glyph", glyphModeLabel(glyphPreferences.mode)) { openSheet = SettingsSheet.GLYPH } }
                    }
                    SettingsPage.CALENDAR -> {
                        ToggleSettingRow("Android Calendar sync", calendarSyncEnabled, onCalendarSyncEnabled)
                if (calendarSyncEnabled) {
                SelectorRow(
                    "Sync diagnostics",
                    calendarHealthLabel(calendarSyncEnabled, lastCalendarSyncAt, calendarSyncError)
                ) { openSheet = SettingsSheet.DIAGNOSTICS }
                SelectorRow("Calendars", if (deviceCalendars.isEmpty()) "None" else "${deviceCalendars.size} found") {
                    openSheet = SettingsSheet.CALENDARS
                }
                }
                ToggleSettingRow("Week starts Monday", weekStartsMonday, onWeekStart)
                    }
                    SettingsPage.NOTIFICATIONS -> {
                        ToggleSettingRow("Now activity", nowActivityEnabled, onNowActivityEnabled)
                SelectorRow("Notifications", "Open") {
                    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SelectorRow("Precise timing", preciseStatus(context)) {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                        }
                    }
                }
                    }
                    SettingsPage.DATA -> {
                        SettingsSubhead("Calendar files")
                        SelectorRow("Import calendar", ".ics") { onImportIcs() }
                        SelectorRow("Export calendar", ".ics") { onExportIcs() }
                        SectionGap()
                        SettingsSubhead("Backup")
                        SelectorRow("Back up Dayline", "JSON") { onBackup() }
                        SelectorRow("Restore backup", "JSON") { onRestore() }
                        SectionGap()
                        SettingsSubhead("Manage")
                        SelectorRow("Existing activities", "Manage") { section = SettingsPage.ACTIVITIES }
                        SelectorRow("Privacy policy", "On-device") { openSheet = SettingsSheet.PRIVACY }
                    }
                    SettingsPage.ACTIVITIES -> {
                        Text("Manage existing tasks and activity categories.", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        SelectorRow("Existing tasks", "Manage") { onManageTasks() }
                        SelectorRow("Categories", "Manage") { onManageCategories() }
                    }
                    SettingsPage.WIDGETS -> {
                        InfoRow("Setup", "Long-press home screen")
                InfoRow("Filters", "Per widget")
                InfoRow("Actions", "Quick Add · complete tasks")
                        Spacer(Modifier.height(18.dp))
                        Text("Choose the design, font, colours and filters when adding or configuring each home-screen widget.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    SettingsPage.ABOUT -> {
                        Text("Dayline", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("A quieter way to plan your day.", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(20.dp))
                        if (BuildConfig.UPDATE_CHANNEL == "GitHub beta") {
                    SelectorRow(
                        if (updateState.status == UpdateStatus.AVAILABLE) "Update available" else "Check for updates",
                        updateActionLabel(updateState)
                    ) {
                        if (
                            updateState.status == UpdateStatus.AVAILABLE &&
                            updateState.release != null &&
                            updateState.missedReleases.isNotEmpty()
                        ) {
                            openSheet = SettingsSheet.UPDATE
                        } else {
                            onCheckUpdates()
                        }
                    }
                    SelectorRow(
                        "Changelog",
                        if (updateState.releaseHistory.isEmpty()) "Load" else "${updateState.releaseHistory.size} releases"
                    ) {
                        if (updateState.releaseHistory.isNotEmpty()) {
                            openSheet = SettingsSheet.CHANGELOG
                        } else {
                            pendingChangelog = true
                            onCheckUpdates()
                        }
                    }
                }
                SelectorRow("Source code", "GitHub") {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/0xpix/dayline")))
                }
                InfoRow("Version", BuildConfig.VERSION_NAME)
                SelectorRow("Advanced", "") { section = SettingsPage.ADVANCED }
                    }
                    SettingsPage.ADVANCED -> {
                        if (beta) {
                            ToggleSettingRow("Automatic beta checks", autoBetaUpdates, onAutoBetaUpdates)
                            if (!glyphHardwareStatus.available) { SelectorRow("Dayline Glyph", glyphModeLabel(glyphPreferences.mode)) { openSheet = SettingsSheet.GLYPH } }
                        }
                        SectionGap()
                        SettingsSubhead("Diagnostics")
                        InfoRow("Build", "${BuildConfig.VERSION_CODE} · ${BuildConfig.GIT_COMMIT}")
                        SelectorRow("Diagnostics", "Open") { openSheet = SettingsSheet.DIAGNOSTICS }
                    }
                }
            }
        }
    }

    when (openSheet) {
        SettingsSheet.APPEARANCE -> SelectionSheet(
            "Appearance", appearanceLabel(appearance),
            listOf(
                "System" to { onAppearance(Appearance.SYSTEM) },
                "Light" to { onAppearance(Appearance.LIGHT) },
                "OLED dark" to { onAppearance(Appearance.DARK) }
            )
        ) { openSheet = null }
        SettingsSheet.APP_FONT -> SelectionSheet(
            "App font", fontLabel(fontChoice),
            listOf(
                "Pixelify Sans" to { onFontChoice(FontChoice.PIXELIFY) },
                "Geist · Nothing OS 5" to { onFontChoice(FontChoice.GEIST) },
                "Inter" to { onFontChoice(FontChoice.INTER) },
                "System" to { onFontChoice(FontChoice.SYSTEM) }
            ) + if (fontChoice !in setOf(FontChoice.PIXELIFY, FontChoice.GEIST, FontChoice.INTER, FontChoice.SYSTEM))
                listOf(fontLabel(fontChoice) to { onFontChoice(fontChoice) }) else emptyList()
        ) { openSheet = null }
        SettingsSheet.GLYPH -> GlyphSettingsSheet(
            preferences = glyphPreferences,
            hardware = glyphHardwareStatus,
            onChange = onGlyphPreferences,
            onTest = onGlyphTest,
            onOpenManager = onOpenGlyphManager,
            onDismiss = { openSheet = null }
        )
        SettingsSheet.CALENDARS -> CalendarControlsSheet(
            calendars = deviceCalendars,
            preferences = calendarPreferences,
            spaces = spaces,
            onChange = onCalendarPreferences,
            onDismiss = { openSheet = null }
        )
        SettingsSheet.UPDATE -> updateState.release?.let { release ->
            UpdateSheet(
                release = release,
                missedReleases = updateState.missedReleases,
                onDismiss = { openSheet = null }
            )
        }
        SettingsSheet.CHANGELOG -> ChangelogSheet(
            releases = updateState.releaseHistory,
            onDismiss = { openSheet = null }
        )
        SettingsSheet.PRIVACY -> PrivacySheet { openSheet = null }
        SettingsSheet.DIAGNOSTICS -> BetaDiagnosticsSheet(
            calendarSyncEnabled = calendarSyncEnabled,
            lastCalendarSyncAt = lastCalendarSyncAt,
            calendarSyncError = calendarSyncError,
            glyphHardwareStatus = glyphHardwareStatus,
            updateState = updateState,
            onDismiss = { openSheet = null }
        )
        null -> Unit
    }
}

@Composable
private fun SettingsDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .16f)))
}

@Composable
private fun SettingsIndexRow(destination: SettingsPage, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 76.dp).clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsIndexIcon(destination)
        Column(Modifier.weight(1f)) {
            Text(destination.title, style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp))
            Spacer(Modifier.height(4.dp))
            Text(destination.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsIndexIcon(destination: SettingsPage) {
    val ink = MaterialTheme.colorScheme.onBackground
    Canvas(Modifier.size(24.dp)) {
        val w = size.width; val h = size.height; val s = 1.5.dp.toPx()
        fun line(x: Float,y: Float,xx: Float,yy: Float) = drawLine(ink,Offset(w*x,h*y),Offset(w*xx,h*yy),s,StrokeCap.Round)
        when (destination) {
            SettingsPage.APPEARANCE -> {
                drawCircle(ink,w*.38f,style = Stroke(s))
                drawArc(ink,270f,180f,true,topLeft=Offset(w*.12f,h*.12f),size=Size(w*.76f,h*.76f))
            }
            SettingsPage.CALENDAR -> {
                drawRoundRect(ink,Offset(w*.12f,h*.24f),Size(w*.76f,h*.64f),androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),style=Stroke(s))
                line(.12f,.44f,.88f,.44f); line(.32f,.12f,.32f,.33f); line(.68f,.12f,.68f,.33f)
                line(.32f,.61f,.43f,.61f);line(.57f,.61f,.68f,.61f)
            }
            SettingsPage.NOTIFICATIONS -> {
                drawArc(ink,180f,180f,false,Offset(w*.25f,h*.13f),Size(w*.5f,h*.53f),style=Stroke(s))
                line(.25f,.40f,.25f,.64f);line(.75f,.40f,.75f,.64f)
                line(.25f,.64f,.14f,.76f);line(.75f,.64f,.86f,.76f);line(.14f,.76f,.86f,.76f);line(.43f,.9f,.57f,.9f)
            }
            SettingsPage.DATA -> {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w*.5f,h*.09f);lineTo(w*.85f,h*.25f);lineTo(w*.80f,h*.65f)
                    lineTo(w*.5f,h*.91f);lineTo(w*.20f,h*.65f);lineTo(w*.15f,h*.25f);close()
                }
                drawPath(p,ink,style=Stroke(s));line(.35f,.48f,.46f,.60f);line(.46f,.60f,.68f,.37f)
            }
            else -> {
                drawCircle(ink,w*.4f,style=Stroke(s));drawCircle(ink,s*.65f,Offset(w*.5f,h*.31f))
                line(.5f,.45f,.5f,.72f)
            }
        }
    }
}

@Composable
private fun SettingsGroup(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(9.dp))
        content()
    }
}

@Composable
private fun SettingsSubhead(label: String) {
    Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
}

@Composable
private fun SectionGap() = Spacer(Modifier.height(30.dp))

@Composable
private fun SelectorRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics { role = Role.Button }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text("›", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InfoRow(title: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ToggleSettingRow(title: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onChecked
            )
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionSheet(
    title: String,
    selected: String,
    options: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp).padding(bottom = 32.dp)) {
            Text(title, style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(24.dp))
            options.forEach { (label, action) ->
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { action(); onDismiss() }
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(if (label == selected) "●" else "○", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlyphSettingsSheet(
    preferences: GlyphPreferences,
    hardware: GlyphHardwareStatus,
    onChange: (GlyphPreferences) -> Unit,
    onTest: (DaylineGlyphSignal) -> Unit,
    onOpenManager: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val visualStore = remember(context) { GlyphVisualPreferencesStore(context.applicationContext) }
    var preview by remember { mutableStateOf(DaylineGlyphSignal.CENTER) }
    var brightness by remember { mutableIntStateOf(visualStore.loadBrightness()) }

    fun update(next: GlyphPreferences) {
        onChange(
            next.copy(
                mode = when {
                    next.mode == GlyphMode.OFF -> GlyphMode.OFF
                    next.showAppStates -> GlyphMode.EYES_AND_STATES
                    else -> GlyphMode.EYES_ONLY
                },
                restAnimation = false
            )
        )
    }
    fun test(signal: DaylineGlyphSignal) { preview = signal; onTest(signal) }
    fun changeBrightness(delta: Int) {
        brightness = (brightness + delta).coerceIn(GlyphVisualPreferencesStore.MIN_BRIGHTNESS, GlyphVisualPreferencesStore.MAX_BRIGHTNESS)
        visualStore.saveBrightness(brightness)
    }

    LaunchedEffect(preferences.mode, preferences.showAppStates, preferences.restAnimation) {
        val expectedMode = when {
            preferences.mode == GlyphMode.OFF -> GlyphMode.OFF
            preferences.showAppStates -> GlyphMode.EYES_AND_STATES
            else -> GlyphMode.EYES_ONLY
        }
        if (preferences.mode != expectedMode || preferences.restAnimation) update(preferences)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp).padding(bottom = 38.dp)
        ) {
            Text("Dayline Glyph", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(7.dp))
            Text("Eyes stay dominant. Optional app states appear briefly, then return to the face.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                GlyphMatrixPreview(signal = preview, modifier = Modifier.size(156.dp))
            }
            Spacer(Modifier.height(26.dp))

            SettingsSubhead("Glyph")
            Spacer(Modifier.height(6.dp))
            ToggleSettingRow("Enabled", preferences.enabled) {
                update(
                    preferences.copy(
                        mode = if (it) {
                            if (preferences.showAppStates) GlyphMode.EYES_AND_STATES else GlyphMode.EYES_ONLY
                        } else GlyphMode.OFF
                    )
                )
            }
            InfoRow("Hardware", if (hardware.available) hardware.deviceLabel else "Unavailable")
            if (!hardware.available && !hardware.detail.isNullOrBlank()) {
                Text(hardware.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
            }
            Text(
                "OPEN NOTHING SETTINGS  ›",
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onOpenManager)
                    .wrapContentHeight(Alignment.CenterVertically),
                style = MaterialTheme.typography.labelLarge
            )

            SectionGap()
            SettingsSubhead("Look")
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Brightness", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                TinyAction("−") { changeBrightness(-32) }
                Spacer(Modifier.width(12.dp))
                Text("${((brightness / GlyphVisualPreferencesStore.MAX_BRIGHTNESS.toFloat()) * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                TinyAction("+") { changeBrightness(32) }
            }
            ToggleSettingRow("Blink", preferences.blinkEnabled) { update(preferences.copy(blinkEnabled = it)) }
            ToggleSettingRow("Expressions", preferences.randomGlancesEnabled) { update(preferences.copy(randomGlancesEnabled = it)) }
            ToggleSettingRow("Brief app states", preferences.showAppStates) {
                update(preferences.copy(showAppStates = it))
            }
            if (preferences.randomGlancesEnabled) {
                SelectorRow("Motion", preferences.glanceFrequency.name.lowercase().replaceFirstChar { it.titlecase() }) {
                    val entries = GlyphGlanceFrequency.entries
                    val next = entries[(entries.indexOf(preferences.glanceFrequency) + 1) % entries.size]
                    update(preferences.copy(glanceFrequency = next))
                }
            }
            ToggleSettingRow("Reduce motion", preferences.reduceMotion) { update(preferences.copy(reduceMotion = it)) }

            SectionGap()
            SettingsSubhead("Focus")
            Spacer(Modifier.height(6.dp))
            InfoRow("Time check-ins", "30 sec")
            Text("Start · every 5 min · 1 min left", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            SectionGap()
            SettingsSubhead("Night")
            Spacer(Modifier.height(6.dp))
            ToggleSettingRow("Quiet hours", preferences.quietHoursEnabled) { update(preferences.copy(quietHoursEnabled = it)) }
            if (preferences.quietHoursEnabled) {
                SelectorRow("Starts", preferences.quietStart.toString()) {
                    TimePickerDialog(context, { _, hour, minute -> update(preferences.copy(quietStart = java.time.LocalTime.of(hour, minute))) }, preferences.quietStart.hour, preferences.quietStart.minute, true).show()
                }
                SelectorRow("Ends", preferences.quietEnd.toString()) {
                    TimePickerDialog(context, { _, hour, minute -> update(preferences.copy(quietEnd = java.time.LocalTime.of(hour, minute))) }, preferences.quietEnd.hour, preferences.quietEnd.minute, true).show()
                }
                ToggleSettingRow("Dim at night", preferences.dimAtNight) { update(preferences.copy(dimAtNight = it)) }
            }

            SectionGap()
            SettingsSubhead("Test expressions")
            Spacer(Modifier.height(10.dp))
            val tests = listOf(
                "CENTER" to DaylineGlyphSignal.CENTER, "LEFT" to DaylineGlyphSignal.LOOK_LEFT,
                "RIGHT" to DaylineGlyphSignal.LOOK_RIGHT, "BLINK" to DaylineGlyphSignal.BLINK,
                "HAPPY" to DaylineGlyphSignal.HAPPY, "WINK" to DaylineGlyphSignal.WINK,
                "SLEEPY" to DaylineGlyphSignal.SLEEPY
            )
            tests.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (label, signal) ->
                        Text(
                            label,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { test(signal) }
                                .wrapContentHeight(Alignment.CenterVertically),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarControlsSheet(
    calendars: List<DeviceCalendar>,
    preferences: CalendarPreferences,
    spaces: List<DaylineSpace>,
    onChange: (CalendarPreferences) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp).padding(bottom = 34.dp)) {
            Text("Calendars", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Text("Choose what Dayline shows and where new events go.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(22.dp))
            if (calendars.isEmpty()) Text("No Android calendars available yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            calendars.forEach { calendar ->
                val rule = preferences.ruleFor(calendar.id) ?: CalendarRule(calendar.id)
                Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(calendar.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                buildString {
                                    append(calendar.accountName); append(" · "); append(if (rule.visible) "SYNCED" else "HIDDEN")
                                    if (!calendar.writable) append(" · READ ONLY")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            if (rule.visible) "●" else "○",
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .semantics {
                                    contentDescription = "${calendar.name} visibility"
                                    stateDescription = if (rule.visible) "Shown" else "Hidden"
                                    role = Role.Switch
                                }
                                .clickable {
                                    onChange(preferences.withRule(rule.copy(visible = !rule.visible)))
                                }
                                .wrapContentSize(Alignment.Center),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (calendar.writable) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            TinyAction(if (preferences.defaultCalendarId == calendar.id) "DEFAULT" else "MAKE DEFAULT") {
                                onChange(preferences.copy(defaultCalendarId = calendar.id))
                            }
                            TinyAction(if (rule.editable) "EDITABLE" else "READ ONLY") {
                                onChange(preferences.withRule(rule.copy(editable = !rule.editable)))
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        TinyAction("SPACE · ${spaceName(rule.spaceId, spaces)}") {
                            onChange(preferences.withRule(rule.copy(spaceId = nextSpace(rule.spaceId, spaces))))
                        }
                        TinyAction("COLOR · ${rule.color.name}") {
                            val entries = ItemColor.entries
                            val next = entries[(entries.indexOf(rule.color) + 1) % entries.size]
                            onChange(preferences.withRule(rule.copy(color = next)))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TinyAction(label: String, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { role = Role.Button }
            .clickable(onClick = onClick)
            .wrapContentHeight(Alignment.CenterVertically),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private data class UpdateNoteSection(val title: String, val items: List<String>)

private fun cleanUpdateNoteLine(line: String): String =
    line.trim().trimStart('•', '-', '*', ' ').replace("**", "").replace("`", "").trim()

private fun parseReleaseNotes(raw: String): List<UpdateNoteSection> {
    val sections = mutableListOf<UpdateNoteSection>()
    val allowed = listOf("Added", "Changed", "Fixed")
    var title: String? = null
    var items = mutableListOf<String>()

    fun flush() {
        val currentTitle = title ?: return
        if (items.isNotEmpty()) sections += UpdateNoteSection(currentTitle, items.toList())
        items = mutableListOf()
    }

    raw.lines().forEach { rawLine ->
        val line = rawLine.trim()
        when {
            line.startsWith("## ") -> {
                flush()
                val candidate = line.removePrefix("## ").trim()
                title = candidate.takeIf { heading -> allowed.any { it.equals(heading, ignoreCase = true) } }
            }
            line.isBlank() -> Unit
            title != null -> cleanUpdateNoteLine(line).takeIf { it.isNotBlank() }?.let(items::add)
        }
    }
    flush()

    val ordered = allowed.mapNotNull { expected ->
        sections.firstOrNull { it.title.equals(expected, ignoreCase = true) }
    }
    if (ordered.isNotEmpty()) return ordered

    val fallback = raw.lines()
        .map(::cleanUpdateNoteLine)
        .filter { it.isNotBlank() && !it.startsWith("#") }
    return listOf(UpdateNoteSection("Changed", fallback.ifEmpty { listOf("Bug fixes and Dayline polish.") }))
}

@Composable
private fun UpdateNoteSectionCard(section: UpdateNoteSection) {
    Column(
        Modifier.fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
                shape = MaterialTheme.shapes.large
            )
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Text(
            section.title.uppercase(),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(12.dp))
        section.items.forEachIndexed { index, item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Text("•", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                Text(
                    item,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (index != section.items.lastIndex) Spacer(Modifier.height(9.dp))
        }
    }
}

@Composable
private fun ReleaseNotesBlock(release: BetaRelease, showState: Boolean = false) {
    val sections = remember(release.versionName, release.notes) { parseReleaseNotes(release.notes) }
    val comparison = DaylineVersion.compare(release.versionName, BuildConfig.VERSION_NAME)
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(release.versionName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (showState) {
                val state = when {
                    comparison == 0 -> "CURRENT"
                    comparison > 0 -> "NEW"
                    else -> null
                }
                state?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        release.publishedAt?.let { published ->
            Spacer(Modifier.height(3.dp))
            Text(
                DateTimeFormatter.ofPattern("MMM d, yyyy").withZone(ZoneId.systemDefault()).format(published),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        sections.forEachIndexed { index, section ->
            UpdateNoteSectionCard(section)
            if (index != sections.lastIndex) Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpdateSheet(
    release: BetaRelease,
    missedReleases: List<BetaRelease>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val missed = remember(release.tagName, missedReleases) {
        missedReleases.ifEmpty { listOf(release) }
    }
    var downloading by remember(release.tagName) { mutableStateOf(false) }
    var downloadProgress by remember(release.tagName) { mutableIntStateOf(0) }
    var downloadProgressKnown by remember(release.tagName) { mutableStateOf(false) }
    var downloadedApk by remember(release.tagName) { mutableStateOf<File?>(null) }
    var waitingForInstallPermission by remember(release.tagName) { mutableStateOf(false) }
    var message by remember(release.tagName) { mutableStateOf<String?>(null) }

    fun installVerified(apk: File) {
        when (val result = GithubBetaUpdater.install(context, apk)) {
            GithubBetaUpdater.InstallResult.Started -> {
                waitingForInstallPermission = false
                message = "Verified · Android installer opened"
            }
            GithubBetaUpdater.InstallResult.PermissionRequested -> {
                waitingForInstallPermission = true
                message = "Allow Dayline β to install apps. The update will continue automatically when you return."
            }
            is GithubBetaUpdater.InstallResult.Error -> {
                waitingForInstallPermission = false
                message = result.message
            }
        }
    }

    val lifecycleOwner = remember(context) {
        var current: Context? = context
        var owner: LifecycleOwner? = null
        while (current != null && owner == null) {
            if (current is LifecycleOwner) owner = current
            else current = (current as? ContextWrapper)?.baseContext
        }
        owner
    }

    DisposableEffect(lifecycleOwner, waitingForInstallPermission, downloadedApk) {
        val owner = lifecycleOwner
        if (owner == null) {
            onDispose { }
        } else {
            fun continueInstallIfReady() {
                if (
                    owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
                    waitingForInstallPermission &&
                    context.packageManager.canRequestPackageInstalls()
                ) {
                    downloadedApk?.let { apk ->
                        waitingForInstallPermission = false
                        installVerified(apk)
                    }
                }
            }
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) continueInstallIfReady()
            }
            owner.lifecycle.addObserver(observer)
            continueInstallIfReady()
            onDispose { owner.lifecycle.removeObserver(observer) }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp).padding(bottom = 32.dp)
        ) {
            Text("Update available", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Text(release.versionName, style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(26.dp))
            Text(
                if (missed.size > 1) "What\'s new since ${BuildConfig.VERSION_NAME}" else "What\'s new",
                style = MaterialTheme.typography.titleLarge
            )
            if (missed.size > 1) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "${missed.size} updates missed · shown oldest to newest",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(18.dp))
            missed.forEachIndexed { index, missedRelease ->
                ReleaseNotesBlock(missedRelease)
                if (index != missed.lastIndex) Spacer(Modifier.height(24.dp))
            }
            Spacer(Modifier.height(26.dp))
            val actionLabel = when {
                release.apkUrl.isNullOrBlank() -> "View release"
                downloading && downloadProgressKnown && downloadProgress >= 100 -> "Verifying update…"
                downloading && downloadProgressKnown -> "Downloading $downloadProgress%"
                downloading -> "Downloading…"
                downloadedApk != null -> "Continue update"
                else -> "Download & update"
            }
            androidx.compose.material3.Button(
                onClick = {
                    if (release.apkUrl.isNullOrBlank()) GithubBetaUpdater.openRelease(context, release)
                    else {
                        val readyApk = downloadedApk
                        if (readyApk != null) installVerified(readyApk)
                        else {
                            downloading = true
                            downloadProgress = 0
                            downloadProgressKnown = false
                            message = null
                            scope.launch {
                                GithubBetaUpdater.download(
                                    context = context.applicationContext,
                                    release = release
                                ) { downloadedBytes, totalBytes ->
                                    if (totalBytes > 0L) {
                                        downloadProgressKnown = true
                                        downloadProgress = (
                                            downloadedBytes.toDouble() / totalBytes.toDouble() * 100.0
                                        ).toInt().coerceIn(0, 100)
                                    }
                                }
                                    .onSuccess { apk ->
                                        downloadProgress = 100
                                        downloadedApk = apk
                                        installVerified(apk)
                                    }
                                    .onFailure { message = it.message ?: "Download failed" }
                                downloading = false
                            }
                        }
                    }
                },
                enabled = !downloading,
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) { Text(actionLabel, style = MaterialTheme.typography.titleMedium) }
            message?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (it.contains("failed", true) || it.contains("error", true))
                        MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Package, version and checksum are verified before Android opens the installer.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostUpdateWhatsNewSheet(
    releases: List<BetaRelease>,
    fromVersion: String,
    onDismiss: () -> Unit
) {
    if (releases.isEmpty()) return

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp).padding(bottom = 34.dp)
        ) {
            Text("What\'s new", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(6.dp))
            Text(
                "Updated from $fromVersion to ${BuildConfig.VERSION_NAME} · ${releases.size} release${if (releases.size == 1) "" else "s"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            releases.forEachIndexed { index, release ->
                ReleaseNotesBlock(release)
                if (index != releases.lastIndex) Spacer(Modifier.height(26.dp))
            }
            Spacer(Modifier.height(26.dp))
            androidx.compose.material3.Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("Got it", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangelogSheet(releases: List<BetaRelease>, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp).padding(bottom = 34.dp)
        ) {
            Text("Changelog", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(6.dp))
            Text(
                "Current ${BuildConfig.VERSION_NAME} · exact notes by release",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            if (releases.isEmpty()) {
                Text("Check for updates to load release history.", style = MaterialTheme.typography.bodyLarge)
            } else {
                releases.forEachIndexed { index, historyRelease ->
                    ReleaseNotesBlock(historyRelease, showState = true)
                    if (index != releases.lastIndex) Spacer(Modifier.height(26.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrivacySheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 26.dp).padding(bottom = 34.dp)) {
            Text("Privacy", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(20.dp))
            Text(
                "Dayline has no account, advertising SDK, analytics SDK, or Dayline cloud service. Events, tasks, settings and focus state are stored on your device. If Android Calendar sync is enabled, Dayline reads and writes through Android's Calendar Provider; the calendar provider you choose may independently sync that calendar according to its own settings. Backup/export only writes data to a location you explicitly choose. GitHub beta builds can contact the public Dayline GitHub Releases API when you check for updates, or once per day if automatic beta checks are enabled. Play builds hide that update channel and do not request Internet access for it.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "Open full privacy policy",
                modifier = Modifier.clickable { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://0xpix.github.io/dayline/privacy-policy.html"))) },
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(14.dp))
            Text("Close", modifier = Modifier.clickable(onClick = onDismiss), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

private fun CalendarPreferences.withRule(rule: CalendarRule): CalendarPreferences = copy(rules = rules.filterNot { it.calendarId == rule.calendarId } + rule)
private fun nextSpace(current: String?, spaces: List<DaylineSpace>): String? {
    if (spaces.isEmpty()) return null
    if (current == null) return spaces.first().id
    val index = spaces.indexOfFirst { it.id == current }
    return if (index < 0 || index == spaces.lastIndex) null else spaces[index + 1].id
}
private fun spaceName(id: String?, spaces: List<DaylineSpace>): String = spaces.firstOrNull { it.id == id }?.name ?: "NONE"
private fun glyphModeLabel(mode: GlyphMode): String = when (mode) { GlyphMode.OFF -> "Off"; GlyphMode.EYES_ONLY, GlyphMode.EYES_AND_STATES -> "On" }
private fun updateActionLabel(state: UpdateUiState): String = when (state.status) {
    UpdateStatus.IDLE -> "Check"; UpdateStatus.CHECKING -> "Checking…"; UpdateStatus.UP_TO_DATE -> "Up to date"
    UpdateStatus.AVAILABLE -> state.release?.versionName ?: "Available"; UpdateStatus.ERROR -> "Retry"
}
private fun relativeCheckTime(epochMillis: Long): String {
    val elapsed = (System.currentTimeMillis() - epochMillis).coerceAtLeast(0L)
    return when {
        elapsed < 60_000L -> "just now"
        elapsed < 3_600_000L -> "${elapsed / 60_000L}m ago"
        elapsed < 86_400_000L -> "${elapsed / 3_600_000L}h ago"
        else -> DateTimeFormatter.ofPattern("MMM d · HH:mm").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(epochMillis))
    }
}
private fun calendarHealthLabel(enabled: Boolean, lastSyncAt: Long?, error: String?): String {
    if (!enabled) return "Off"
    if (!error.isNullOrBlank()) return "Needs attention"
    if (lastSyncAt == null) return "Waiting"
    return "Synced ${DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(lastSyncAt))}"
}
private fun appearanceLabel(appearance: Appearance): String = when (appearance) { Appearance.SYSTEM -> "System"; Appearance.LIGHT -> "Light"; Appearance.DARK -> "OLED dark" }
private fun fontLabel(font: FontChoice): String = when (font.name) {
    "PIXELIFY" -> "Pixelify Sans"; "GEIST" -> "Geist · Nothing OS 5"; "GEIST_PIXEL" -> "Geist Pixel"; "INTER" -> "Inter"
    "SPACE_GROTESK" -> "Space Grotesk"; "IBM_PLEX_MONO" -> "IBM Plex Mono"; "SYSTEM" -> "System"
    else -> font.name.lowercase().split('_').joinToString(" ") { it.replaceFirstChar { ch -> ch.titlecase() } }
}
private fun preciseStatus(context: Context): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return "On"
    val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    return if (manager.canScheduleExactAlarms()) "On" else "Allow"
}