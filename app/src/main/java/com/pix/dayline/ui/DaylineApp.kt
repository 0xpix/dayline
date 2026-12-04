package com.pix.dayline.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pix.dayline.BuildConfig
import com.pix.dayline.MainActivity
import com.pix.dayline.data.*
import com.pix.dayline.glyph.*
import com.pix.dayline.model.*
import com.pix.dayline.notifications.NotificationScheduler
import com.pix.dayline.notifications.AlarmWindow
import com.pix.dayline.notifications.NowActivityScheduler
import com.pix.dayline.ui.calendar.CalendarScreen
import com.pix.dayline.ui.components.EventDetailSheet
import com.pix.dayline.ui.calendar.CalendarPickerSheet
import com.pix.dayline.ui.components.QuickAddSheet
import com.pix.dayline.ui.onboarding.OnboardingScreen
import com.pix.dayline.ui.plans.PlansScreen
import com.pix.dayline.ui.search.SearchScreen
import com.pix.dayline.ui.settings.PostUpdateWhatsNewSheet
import com.pix.dayline.ui.settings.SettingsScreen
import com.pix.dayline.ui.spaces.SpaceEditSheet
import com.pix.dayline.ui.spaces.SpacesScreen
import com.pix.dayline.ui.tasks.TaskDetailScreen
import com.pix.dayline.ui.tasks.TasksScreen
import com.pix.dayline.ui.theme.DaylineTheme
import com.pix.dayline.ui.today.TodayScreen
import com.pix.dayline.ui.upcoming.UpcomingScreen
import com.pix.dayline.widgets.DaylineWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

enum class DaylineScreen { TODAY, PLANS, CALENDAR, UPCOMING, TASKS, SEARCH, SPACES, SETTINGS }

private val DaylineScreen.navigationRank: Int
    get() = when (this) {
        DaylineScreen.TODAY -> 0
        DaylineScreen.PLANS -> 1
        DaylineScreen.CALENDAR -> 2
        DaylineScreen.UPCOMING -> -1
        DaylineScreen.TASKS -> 4
        DaylineScreen.SEARCH -> 5
        DaylineScreen.SPACES -> 6
        DaylineScreen.SETTINGS -> 7
    }
private data class AddRequest(val date: LocalDate, val kind: AgendaKind, val time: LocalTime? = null)
private data class PendingRecurringGestureEdit(
    val updated: DaylineItem,
    val message: String,
    val occurrenceDate: LocalDate
)

private data class PendingRecurringDelete(
    val item: DaylineItem,
    val occurrenceDate: LocalDate
)

@Composable
fun DaylineApp(
    externalAction: String? = null,
    onExternalActionConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val haptics = LocalHapticFeedback.current
    val store = remember(appContext) { DaylineStore(appContext) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var items by remember { mutableStateOf(store.loadItems()) }
    var spaces by remember { mutableStateOf(store.loadSpaces()) }
    var plans by remember { mutableStateOf(store.loadPlans()) }
    var templates by remember { mutableStateOf(store.loadTemplates()) }
    var appearance by remember { mutableStateOf(store.loadAppearance()) }
    var fontChoice by remember { mutableStateOf(store.loadFontChoice()) }
    var widgetFontChoice by remember { mutableStateOf(store.loadWidgetFontChoice()) }
    var widgetEmojiChoice by remember { mutableStateOf(store.loadWidgetEmojiChoice()) }
    var widgetAutoSlide by remember { mutableStateOf(store.loadWidgetAutoSlide()) }
    var glyphPreferences by remember { mutableStateOf(store.loadGlyphPreferences()) }
    var nowActivityEnabled by remember { mutableStateOf(store.loadNowActivityEnabled()) }
    var calendarSyncEnabled by remember { mutableStateOf(store.loadCalendarSyncEnabled()) }
    var calendarPreferences by remember { mutableStateOf(store.loadCalendarPreferences()) }
    var deviceCalendars by remember { mutableStateOf(emptyList<DeviceCalendar>()) }
    var calendarItems by remember { mutableStateOf(emptyList<DaylineItem>()) }
    var showOrb by remember { mutableStateOf(store.loadShowOrb()) }
    var weekStartsMonday by remember { mutableStateOf(store.loadWeekStartsMonday()) }
    var onboardingComplete by remember { mutableStateOf(store.loadOnboardingComplete()) }
    var autoBetaUpdates by remember { mutableStateOf(store.loadAutoBetaUpdates()) }
    var updateState by remember {
        val lastError = store.loadLastUpdateCheckError()
        val cachedRelease = store.loadAvailableBetaRelease()?.takeIf {
            BuildConfig.UPDATE_CHANNEL == "GitHub beta" &&
                DaylineVersion.isInstallableUpdate(
                    candidateVersion = it.versionName,
                    currentVersion = BuildConfig.VERSION_NAME,
                    currentVersionCode = BuildConfig.VERSION_CODE.toLong()
                )
        }
        mutableStateOf(UpdateUiState(
            status = when { cachedRelease != null -> UpdateStatus.AVAILABLE; lastError != null -> UpdateStatus.ERROR; else -> UpdateStatus.IDLE },
            release = cachedRelease,
            error = lastError,
            checkedAtMillis = store.loadLastUpdateCheckAt()
        ))
    }
    var lastCalendarSyncAt by remember { mutableStateOf(store.loadLastCalendarSyncAt()) }
    var calendarSyncError by remember { mutableStateOf(store.loadLastCalendarSyncError()) }
    var postUpdateFromVersion by remember { mutableStateOf<String?>(null) }
    var postUpdateReleases by remember { mutableStateOf(emptyList<BetaRelease>()) }
    val launchLastVersion = remember { store.loadLastLaunchedVersion() }
    val launchPendingWhatsNewFrom = remember { store.loadPendingWhatsNewFromVersion() }
    val launchWhatsNewFrom = remember(launchLastVersion, launchPendingWhatsNewFrom) {
        BetaReleaseHistory.pendingFromVersion(
            lastLaunchedVersion = launchLastVersion,
            pendingFromVersion = launchPendingWhatsNewFrom,
            currentVersion = BuildConfig.VERSION_NAME
        )
    }
    val glyphRuntime = remember(appContext) { GlyphRuntimeStore(appContext) }
    val glyphController = remember(appContext) { DaylineGlyphController(appContext) }
    var glyphHardwareStatus by remember { mutableStateOf(glyphController.status()) }

    fun emitGlyph(signal: DaylineGlyphSignal, seconds: Int? = null) {
        if (!glyphPreferences.enabled || glyphPreferences.mode == GlyphMode.EYES_ONLY) return
        val chosen = seconds ?: when (signal) {
            DaylineGlyphSignal.REMINDER_SOON -> glyphPreferences.reminderFlashSeconds
            else -> glyphPreferences.stateDurationSeconds
        }
        glyphRuntime.enqueue(signal, (if (glyphPreferences.returnToEyes) chosen else 30).coerceIn(1, 30) * 1_000L)
    }

    fun updateWidgets() {
        scope.launch {
            runCatching { DaylineWidgetUpdater.updateAll(appContext) }
            store.saveWidgetRefreshAt()
        }
    }

    fun refreshCalendarOverlay() {
        if (calendarSyncEnabled && AndroidCalendarSync.hasReadPermission(appContext)) {
            val previousError = calendarSyncError
            val probe = AndroidCalendarSync.probe(appContext)
            if (probe.isSuccess) {
                val before = items
                val reconciled = AndroidCalendarSync.reconcileDeletedMappedItems(appContext, before)
                if (reconciled != before) {
                    val reconciledIds = reconciled.map { it.id }.toSet()
                    before.filterNot { it.id in reconciledIds }.forEach {
                        NotificationScheduler.cancel(appContext, it); NowActivityScheduler.cancel(appContext, it)
                    }
                    items = reconciled
                    store.saveItems(reconciled)
                    scope.launch(Dispatchers.IO) { runCatching { AlarmWindow.sync(appContext) } }
                }
                deviceCalendars = AndroidCalendarSync.listCalendars(appContext)
                calendarItems = AndroidCalendarSync.loadOccurrences(appContext, calendarPreferences)
                lastCalendarSyncAt = System.currentTimeMillis()
                calendarSyncError = null
                store.saveCalendarSyncHealth(lastCalendarSyncAt, null)
                if (previousError != null) emitGlyph(DaylineGlyphSignal.SYNC_OK, 2)
            } else {
                deviceCalendars = emptyList(); calendarItems = emptyList()
                calendarSyncError = probe.exceptionOrNull()?.message ?: "Calendar provider could not be reached."
                store.saveCalendarSyncHealth(lastCalendarSyncAt, calendarSyncError)
                emitGlyph(DaylineGlyphSignal.SYNC_ERROR)
            }
        } else {
            deviceCalendars = emptyList(); calendarItems = emptyList()
            if (calendarSyncEnabled) {
                calendarSyncError = "Calendar permission is needed."
                store.saveCalendarSyncHealth(lastCalendarSyncAt, calendarSyncError)
            } else calendarSyncError = null
        }
        updateWidgets()
    }

    fun checkForUpdates(announce: Boolean = false) {
        if (BuildConfig.UPDATE_CHANNEL != "GitHub beta" || updateState.status == UpdateStatus.CHECKING) return
        updateState = updateState.copy(status = UpdateStatus.CHECKING, error = null)
        scope.launch {
            val result = withContext(Dispatchers.IO) { BetaUpdateChecker.check(BuildConfig.VERSION_NAME) }
            updateState = result
            result.checkedAtMillis?.let { store.saveUpdateCheckResult(it, result.error) }
            store.saveAvailableBetaRelease(if (result.status == UpdateStatus.AVAILABLE) result.release else null)
            if (announce) when (result.status) {
                UpdateStatus.AVAILABLE -> result.release?.let { snackbarHostState.showSnackbar("Dayline ${it.versionName} is available") }
                UpdateStatus.ERROR -> snackbarHostState.showSnackbar(result.error ?: "Couldn't check for Dayline updates.")
                else -> Unit
            }
        }
    }

    fun persistItems(next: List<DaylineItem>) {
        items = next
        store.saveItems(next)
        scope.launch(Dispatchers.IO) { runCatching { AlarmWindow.sync(appContext) } }
        updateWidgets()
    }

    fun reloadState() {
        items = store.loadItems(); spaces = store.loadSpaces(); plans = store.loadPlans(); templates = store.loadTemplates()
        appearance = store.loadAppearance(); fontChoice = store.loadFontChoice()
        widgetFontChoice = store.loadWidgetFontChoice(); widgetEmojiChoice = store.loadWidgetEmojiChoice(); widgetAutoSlide = store.loadWidgetAutoSlide()
        glyphPreferences = store.loadGlyphPreferences(); nowActivityEnabled = store.loadNowActivityEnabled()
        calendarSyncEnabled = store.loadCalendarSyncEnabled(); calendarPreferences = store.loadCalendarPreferences()
        showOrb = store.loadShowOrb(); weekStartsMonday = store.loadWeekStartsMonday(); onboardingComplete = store.loadOnboardingComplete()
        autoBetaUpdates = store.loadAutoBetaUpdates(); lastCalendarSyncAt = store.loadLastCalendarSyncAt(); calendarSyncError = store.loadLastCalendarSyncError()
        val updateError = store.loadLastUpdateCheckError()
        val cachedRelease = store.loadAvailableBetaRelease()?.takeIf {
            BuildConfig.UPDATE_CHANNEL == "GitHub beta" &&
                DaylineVersion.isInstallableUpdate(
                    candidateVersion = it.versionName,
                    currentVersion = BuildConfig.VERSION_NAME,
                    currentVersionCode = BuildConfig.VERSION_CODE.toLong()
                )
        }
        updateState = UpdateUiState(
            status = when { cachedRelease != null -> UpdateStatus.AVAILABLE; updateError != null -> UpdateStatus.ERROR; else -> UpdateStatus.IDLE },
            release = cachedRelease, error = updateError, checkedAtMillis = store.loadLastUpdateCheckAt()
        )
        refreshCalendarOverlay()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val calendarPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val granted = grants[Manifest.permission.READ_CALENDAR] == true && grants[Manifest.permission.WRITE_CALENDAR] == true
        calendarSyncEnabled = granted; store.saveCalendarSyncEnabled(granted)
        if (granted) {
            deviceCalendars = AndroidCalendarSync.listCalendars(appContext)
            if (calendarPreferences.defaultCalendarId == null) {
                calendarPreferences = calendarPreferences.copy(
                    defaultCalendarId = deviceCalendars.firstOrNull { it.primary && it.writable }?.id ?: deviceCalendars.firstOrNull { it.writable }?.id
                )
                store.saveCalendarPreferences(calendarPreferences)
            }
            val published = AndroidCalendarSync.publishExisting(appContext, items, calendarPreferences, spaces)
            items = published; store.saveItems(published)
        }
        refreshCalendarOverlay()
    }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching { appContext.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(store.exportState()) } }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val raw = runCatching {
            appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull() ?: return@rememberLauncherForActivityResult

        val preview = store.inspectBackup(raw)
        if (preview == null) {
            scope.launch {
                snackbarHostState.showSnackbar("That file is not a supported Dayline backup.")
            }
            return@rememberLauncherForActivityResult
        }

        val summary = buildList {
            if (preview.events > 0) add("${preview.events} event${if (preview.events == 1) "" else "s"}")
            if (preview.tasks > 0) add("${preview.tasks} task${if (preview.tasks == 1) "" else "s"}")
            if (preview.spaces > 0) add("${preview.spaces} space${if (preview.spaces == 1) "" else "s"}")
            if (preview.plans > 0) add("${preview.plans} plan${if (preview.plans == 1) "" else "s"}")
            if (isEmpty()) add("settings only")
        }.joinToString(" · ")

        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Restore $summary? Existing Dayline data will be replaced.",
                actionLabel = "RESTORE",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                if (store.importState(raw)) {
                    reloadState()
                    snackbarHostState.showSnackbar("Backup restored.")
                } else {
                    snackbarHostState.showSnackbar("Could not restore this backup.")
                }
            }
        }
    }
    val exportIcsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching { appContext.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(DaylineTransfer.exportIcs(items)) } }
    }
    var importPreview by remember { mutableStateOf<IcsImportPreview?>(null) }
    var importingProgramme by remember { mutableStateOf(false) }
    val importIcsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val preview = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                        DaylineTransfer.previewIcs(reader.readText())
                    }
                }.getOrNull()
            }
            if (preview == null || preview.blocks.isEmpty()) {
                snackbarHostState.showSnackbar("No supported calendar events found.")
            } else {
                importPreview = preview
            }
        }
    }

    DisposableEffect(Unit) { onDispose { glyphController.close() } }
    LaunchedEffect(Unit) {
        scope.launch(Dispatchers.IO) { runCatching { AlarmWindow.sync(appContext) } }
        refreshCalendarOverlay()
        BetaUpdateScheduler.sync(appContext)

        if (BuildConfig.UPDATE_CHANNEL == "GitHub beta") {
            launchWhatsNewFrom?.let(store::savePendingWhatsNewFromVersion)
            store.saveLastLaunchedVersion(BuildConfig.VERSION_NAME)

            if (launchWhatsNewFrom != null) {
                val historyResult = withContext(Dispatchers.IO) {
                    BetaUpdateChecker.check(BuildConfig.VERSION_NAME)
                }
                if (historyResult.status != UpdateStatus.ERROR && historyResult.releaseHistory.isNotEmpty()) {
                    val changes = BetaReleaseHistory.missedBetween(
                        releases = historyResult.releaseHistory,
                        currentVersion = launchWhatsNewFrom,
                        targetVersion = BuildConfig.VERSION_NAME
                    )
                    if (changes.isNotEmpty()) {
                        postUpdateFromVersion = launchWhatsNewFrom
                        postUpdateReleases = changes
                    } else {
                        store.savePendingWhatsNewFromVersion(null)
                    }

                    updateState = historyResult
                    historyResult.checkedAtMillis?.let { store.saveUpdateCheckResult(it, historyResult.error) }
                    store.saveAvailableBetaRelease(
                        if (historyResult.status == UpdateStatus.AVAILABLE) historyResult.release else null
                    )
                }
            }
        } else {
            store.saveLastLaunchedVersion(BuildConfig.VERSION_NAME)
        }

        val lastCheck = store.loadLastUpdateCheckAt() ?: 0L
        if (
            BuildConfig.UPDATE_CHANNEL == "GitHub beta" &&
            autoBetaUpdates &&
            System.currentTimeMillis() - lastCheck >= 86_400_000L
        ) {
            checkForUpdates(true)
        }
    }

    DisposableEffect(calendarSyncEnabled, calendarPreferences) {
        if (calendarSyncEnabled && AndroidCalendarSync.hasReadPermission(appContext)) {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) { override fun onChange(selfChange: Boolean) { refreshCalendarOverlay() } }
            appContext.contentResolver.registerContentObserver(CalendarContract.Events.CONTENT_URI, true, observer)
            onDispose { appContext.contentResolver.unregisterContentObserver(observer) }
        } else onDispose { }
    }

    val visibleItems = remember(items, calendarItems, calendarSyncEnabled) {
        if (!calendarSyncEnabled) items else {
            val mappedIds = items.mapNotNull { it.calendarEventId }.toSet()
            items + calendarItems.filterNot { it.calendarEventId in mappedIds }
        }
    }

    val dark = when (appearance) { Appearance.SYSTEM -> isSystemInDarkTheme(); Appearance.LIGHT -> false; Appearance.DARK -> true }

    DaylineTheme(darkTheme = dark, fontChoice = fontChoice, dynamicColor = appearance == Appearance.SYSTEM) {
        if (!onboardingComplete) {
            OnboardingScreen(
                calendars = deviceCalendars, calendarPreferences = calendarPreferences, appearance = appearance,
                onRequestCalendar = { calendarPermissionLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)) },
                onCalendarPreferences = { calendarPreferences = it; store.saveCalendarPreferences(it); refreshCalendarOverlay() },
                onAppearance = { appearance = it; store.saveAppearance(it) },
                onDone = { onboardingComplete = true; store.saveOnboardingComplete(true) }
            )
            return@DaylineTheme
        }

        var screen by remember { mutableStateOf(DaylineScreen.TODAY) }
        var navigationDirection by remember { mutableIntStateOf(0) }
        var displayedDate by remember { mutableStateOf(LocalDate.now()) }
        var planDate by remember { mutableStateOf(LocalDate.now()) }
        var history by remember { mutableStateOf(emptyList<DaylineScreen>()) }
        var calendarOpen by remember { mutableStateOf(false) }
        var addRequest by remember { mutableStateOf<AddRequest?>(null) }
        var editing by remember { mutableStateOf<DaylineItem?>(null) }
        var editingDate by remember { mutableStateOf<LocalDate?>(null) }
        var pendingRecurringGestureEdit by remember {
            mutableStateOf<PendingRecurringGestureEdit?>(null)
        }
        var pendingRecurringDelete by remember {
            mutableStateOf<PendingRecurringDelete?>(null)
        }
        var eventDetail by remember { mutableStateOf<Pair<DaylineItem, LocalDate>?>(null) }
        var taskDetail by remember { mutableStateOf<DaylineItem?>(null) }
        var spaceEditing by remember { mutableStateOf<DaylineSpace?>(null) }
        var newSpace by remember { mutableStateOf(false) }
        var undoHistory by remember { mutableStateOf(emptyList<List<DaylineItem>>()) }

        LaunchedEffect(externalAction, onboardingComplete, displayedDate) {
            if (
                onboardingComplete &&
                externalAction == MainActivity.ACTION_QUICK_ADD
            ) {
                addRequest = AddRequest(displayedDate, AgendaKind.EVENT)
                onExternalActionConsumed()
            }
        }

        fun rememberUndo(snapshot: List<DaylineItem>) {
            undoHistory = (undoHistory + listOf(snapshot)).takeLast(10)
        }
        fun discardLastUndo() {
            if (undoHistory.isNotEmpty()) undoHistory = undoHistory.dropLast(1)
        }
        fun navigateTo(next: DaylineScreen) {
            if (next == screen) return
            navigationDirection =
                if (next.navigationRank >= screen.navigationRank) 1 else -1
            history = history + screen
            screen = next
            taskDetail = null
        }
        fun switchGesturePage(next: DaylineScreen) {
            if (next == screen) return
            navigationDirection = gestureTransitionDirection(screen, next)
            history = emptyList()
            taskDetail = null
            screen = next
        }
        fun swipeFrom(page: DaylineScreen, direction: Int) {
            // AnimatedContent can temporarily contain both outgoing and incoming pages.
            // Ignore gestures/clicks emitted by a page that is no longer active.
            if (page != screen) return
            adjacentGesturePage(page, direction)?.let { next ->
                if (next == DaylineScreen.PLANS) planDate = displayedDate
                switchGesturePage(next)
            }
        }
        fun goToday() {
            if (screen != DaylineScreen.TODAY) {
                navigationDirection = if (screen == DaylineScreen.UPCOMING) 1 else -1
            }
            history = emptyList()
            taskDetail = null
            eventDetail = null
            displayedDate = LocalDate.now()
            screen = DaylineScreen.TODAY
        }
        fun goBack() {
            if (history.isNotEmpty()) {
                val target = history.last()
                navigationDirection =
                    if (target.navigationRank >= screen.navigationRank) 1 else -1
                screen = target
                history = history.dropLast(1)
            } else if (screen != DaylineScreen.TODAY) {
                if (screen in gesturePages) switchGesturePage(DaylineScreen.TODAY)
                else {
                    navigationDirection = -1
                    screen = DaylineScreen.TODAY
                }
            }
        }
        fun requestNotificationIfNeeded(item: DaylineItem) {
            if ((item.reminderMinutes != null || (nowActivityEnabled && item.startTime != null && item.endTime != null)) &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        fun publishIfNeeded(item: DaylineItem): DaylineItem {
            if (!calendarSyncEnabled || !AndroidCalendarSync.hasWritePermission(appContext) || item.kind != AgendaKind.EVENT || item.calendarReadOnly) return item
            return AndroidCalendarSync.upsert(appContext, item, calendarPreferences, spaces)
        }
        fun undoLastChange() {
            val snapshot = undoHistory.lastOrNull() ?: return
            val current = items
            undoHistory = undoHistory.dropLast(1)
            val snapshotIds = snapshot.map { it.id }.toSet()
            current.filterNot { it.id in snapshotIds }.forEach {
                AndroidCalendarSync.deleteMappedEvent(appContext, it)
            }
            val restored = snapshot.map(::publishIfNeeded)
            persistItems(restored)
            if (calendarSyncEnabled) refreshCalendarOverlay()
            scope.launch { snackbarHostState.showSnackbar("Last change undone") }
        }

        fun saveItem(item: DaylineItem, scopeValue: RecurrenceEditScope = RecurrenceEditScope.ENTIRE_SERIES) {
            if (item.id.startsWith("android:") && item.calendarEventId != null) {
                AndroidCalendarSync.upsert(appContext, item.copy(calendarReadOnly = false), calendarPreferences, spaces)
                refreshCalendarOverlay(); editing = null; editingDate = null; return
            }
            val original = items.firstOrNull { it.id == item.id }
            val occurrenceDate = editingDate ?: item.startDate
            var conflictItem = item
            var next = if (original != null && original.recurrence != Recurrence.ONCE) {
                val editResult = SeriesEditor.applyWithSelection(
                    existingItems = items,
                    original = original,
                    edited = item,
                    occurrenceDate = occurrenceDate,
                    scope = scopeValue
                )
                conflictItem = editResult.editedItem
                editResult.items
            } else if (items.any { it.id == item.id }) {
                items.map { if (it.id == item.id) item else it }
            } else {
                items + item
            }
            if (calendarSyncEnabled && AndroidCalendarSync.hasWritePermission(appContext)) {
                next = next.map { candidate ->
                    if (candidate.kind == AgendaKind.EVENT && !candidate.calendarReadOnly && (candidate.id == item.id || candidate.seriesParentId == item.id)) publishIfNeeded(candidate) else candidate
                }
            }
            rememberUndo(items)
            persistItems(next)
            val conflictDate = if (
                original != null &&
                original.recurrence != Recurrence.ONCE &&
                scopeValue == RecurrenceEditScope.ENTIRE_SERIES
            ) {
                occurrenceDate
            } else {
                conflictItem.startDate
            }
            if (
                conflictItem.kind == AgendaKind.EVENT &&
                conflictItem.startTime != null &&
                next.any { other ->
                    other.id != conflictItem.id &&
                        other.kind == AgendaKind.EVENT &&
                        other.occursOn(conflictDate) &&
                        conflictItem.overlaps(other)
                }
            ) {
                emitGlyph(DaylineGlyphSignal.CONFLICT)
            }
            requestNotificationIfNeeded(conflictItem)
            if (calendarSyncEnabled) refreshCalendarOverlay()
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            editing = null; editingDate = null; addRequest = null
        }

        fun changeWithUndo(
            updated: DaylineItem,
            message: String,
            occurrenceDate: LocalDate? = null,
            recurrenceScope: RecurrenceEditScope? = null
        ) {
            val previous = items.firstOrNull { it.id == updated.id } ?: return
            if (updated.calendarReadOnly) return

            if (previous.recurrence != Recurrence.ONCE && occurrenceDate != null) {
                if (recurrenceScope == null) {
                    pendingRecurringGestureEdit = PendingRecurringGestureEdit(
                        updated = updated,
                        message = message,
                        occurrenceDate = occurrenceDate
                    )
                    return
                }

                val snapshot = items
                val scopedEdit = SeriesEditor.editForGestureScope(
                    original = previous,
                    editedOccurrence = updated,
                    occurrenceDate = occurrenceDate,
                    scope = recurrenceScope
                )
                var next = SeriesEditor.applyWithSelection(
                    existingItems = snapshot,
                    original = previous,
                    edited = scopedEdit,
                    occurrenceDate = occurrenceDate,
                    scope = recurrenceScope
                ).items
                if (calendarSyncEnabled && AndroidCalendarSync.hasWritePermission(appContext)) {
                    next = next.map { candidate ->
                        if (
                            candidate.kind == AgendaKind.EVENT &&
                            !candidate.calendarReadOnly &&
                            (candidate.id == previous.id || candidate.seriesParentId == previous.id)
                        ) {
                            publishIfNeeded(candidate)
                        } else {
                            candidate
                        }
                    }
                }
                val published = next
                rememberUndo(snapshot)
                persistItems(published)
                emitGlyph(DaylineGlyphSignal.MOVED, 2)
                if (calendarSyncEnabled) refreshCalendarOverlay()
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message,
                        "UNDO",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        val oldIds = snapshot.map { it.id }.toSet()
                        published.filterNot { it.id in oldIds }.forEach {
                            AndroidCalendarSync.deleteMappedEvent(appContext, it)
                        }
                        discardLastUndo()
                        persistItems(
                            snapshot.map {
                                if (it.id == previous.id) publishIfNeeded(it) else it
                            }
                        )
                        if (calendarSyncEnabled) refreshCalendarOverlay()
                    }
                }
                return
            }

            val saved = publishIfNeeded(updated)
            val snapshot = items
            rememberUndo(snapshot)
            persistItems(snapshot.map { if (it.id == updated.id) saved else it })
            emitGlyph(DaylineGlyphSignal.MOVED, 2)
            if (calendarSyncEnabled) refreshCalendarOverlay()
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message,
                    "UNDO",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    val restored = publishIfNeeded(previous)
                    discardLastUndo()
                    persistItems(items.map { if (it.id == previous.id) restored else it })
                    if (calendarSyncEnabled) refreshCalendarOverlay()
                }
            }
        }

        fun quickMoveWithUndo(updated: DaylineItem, occurrenceDate: LocalDate) {
            val previous = items.firstOrNull { it.id == updated.id } ?: return
            if (updated.calendarReadOnly) return
            changeWithUndo(
                updated = updated,
                message = "Moved ${updated.title}",
                occurrenceDate = occurrenceDate.takeIf { previous.recurrence != Recurrence.ONCE }
            )
        }

        fun deleteRecurring(item: DaylineItem, occurrenceDate: LocalDate, scopeValue: RecurrenceEditScope) {
            val original = items.firstOrNull { it.id == item.id } ?: return
            val snapshot = items
            var next = when (scopeValue) {
                RecurrenceEditScope.THIS_OCCURRENCE -> snapshot.map {
                    if (it.id == original.id) {
                        original.copy(excludedDates = original.excludedDates + occurrenceDate)
                    } else it
                }
                RecurrenceEditScope.THIS_AND_FOLLOWING -> {
                    if (!occurrenceDate.isAfter(original.startDate)) {
                        snapshot.filterNot { it.id == original.id }
                    } else {
                        snapshot.map {
                            if (it.id == original.id) {
                                val cutoff = occurrenceDate.minusDays(1)
                                original.copy(
                                    recurrenceEndDate = original.recurrenceEndDate
                                        ?.takeIf { existing -> existing.isBefore(cutoff) }
                                        ?: cutoff
                                )
                            } else it
                        }
                    }
                }
                RecurrenceEditScope.ENTIRE_SERIES ->
                    snapshot.filterNot { it.id == original.id }
            }

            rememberUndo(snapshot)

            if (
                scopeValue != RecurrenceEditScope.ENTIRE_SERIES &&
                next.any { it.id == original.id }
            ) {
                next = next.map { candidate ->
                    if (candidate.id == original.id) publishIfNeeded(candidate) else candidate
                }
            } else {
                AndroidCalendarSync.deleteMappedEvent(appContext, original)
            }

            persistItems(next)
            if (calendarSyncEnabled) refreshCalendarOverlay()
            editing = null
            editingDate = null
            eventDetail = null
            pendingRecurringDelete = null
            scope.launch {
                snackbarHostState.showSnackbar(
                    when (scopeValue) {
                        RecurrenceEditScope.THIS_OCCURRENCE -> "Deleted this event"
                        RecurrenceEditScope.THIS_AND_FOLLOWING -> "Deleted this and following events"
                        RecurrenceEditScope.ENTIRE_SERIES -> "Deleted recurring series"
                    },
                    "UNDO",
                    duration = SnackbarDuration.Short
                ).also { result ->
                    if (result == SnackbarResult.ActionPerformed) {
                        discardLastUndo()
                        persistItems(snapshot.map(::publishIfNeeded))
                        if (calendarSyncEnabled) refreshCalendarOverlay()
                    }
                }
            }
        }

        fun deleteItem(item: DaylineItem) {
            if (item.id.startsWith("android:")) {
                if (!item.calendarReadOnly) { AndroidCalendarSync.deleteMappedEvent(appContext, item.copy(calendarReadOnly = false)); refreshCalendarOverlay() }
                editing = null; eventDetail = null; return
            }
            if (item.recurrence != Recurrence.ONCE) {
                pendingRecurringDelete = PendingRecurringDelete(
                    item = item,
                    occurrenceDate = editingDate ?: eventDetail?.second ?: item.startDate
                )
                editing = null
                eventDetail = null
                return
            }

            val snapshot = item
            val beforeDelete = items
            rememberUndo(beforeDelete)
            NotificationScheduler.cancel(appContext, item); NowActivityScheduler.cancel(appContext, item)
            persistItems(beforeDelete.filterNot { it.id == item.id })
            editing = null; taskDetail = null; eventDetail = null
            scope.launch {
                val result = snackbarHostState.showSnackbar("Deleted ${item.title}", "UNDO", duration = SnackbarDuration.Short)
                if (result == SnackbarResult.ActionPerformed) {
                    discardLastUndo()
                    persistItems(beforeDelete)
                }
                else if (calendarSyncEnabled) { AndroidCalendarSync.deleteMappedEvent(appContext, snapshot); refreshCalendarOverlay() }
            }
        }
        fun toggleTask(item: DaylineItem, date: LocalDate) {
            if (item.calendarReadOnly) return
            val updated = item.copy(completedDates = if (date in item.completedDates) item.completedDates - date else item.completedDates + date)
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            val snapshot = items
            rememberUndo(snapshot)
            persistItems(snapshot.map { if (it.id == item.id) updated else it })
            if (date in updated.completedDates) emitGlyph(DaylineGlyphSignal.TASK_DONE, 2)
            if (taskDetail?.id == item.id) taskDetail = updated
        }
        fun saveSpaces(next: List<DaylineSpace>) { spaces = next; store.saveSpaces(next); updateWidgets() }
        fun saveTemplate(template: EventTemplate) { templates = (templates + template).distinctBy { it.id }; store.saveTemplates(templates); haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
        fun openItem(item: DaylineItem, occurrenceDate: LocalDate = item.startDate) {
            editingDate = occurrenceDate
            if (item.kind == AgendaKind.TASK && !item.id.startsWith("android:")) taskDetail = item else eventDetail = item to occurrenceDate
        }

        val hasOverlay = calendarOpen || addRequest != null || editing != null || eventDetail != null || newSpace || spaceEditing != null || taskDetail != null || pendingRecurringGestureEdit != null || pendingRecurringDelete != null
        BackHandler(enabled = hasOverlay || screen != DaylineScreen.TODAY) {
            when {
                calendarOpen -> calendarOpen = false; eventDetail != null -> eventDetail = null; editing != null -> editing = null
                addRequest != null -> addRequest = null; newSpace -> newSpace = false; spaceEditing != null -> spaceEditing = null
                taskDetail != null -> taskDetail = null
                pendingRecurringGestureEdit != null -> pendingRecurringGestureEdit = null
                pendingRecurringDelete != null -> pendingRecurringDelete = null
                else -> goBack()
            }
        }

        // Keep the transition host opaque. AnimatedContent slides can otherwise
        // expose the Activity window for a frame between destinations.
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val detail = taskDetail
            if (detail != null) {
                val live = items.firstOrNull { it.id == detail.id } ?: detail
                TaskDetailScreen(
                    item = live, items = visibleItems, spaces = spaces, onBack = { taskDetail = null },
                    onSave = { updated ->
                        if (live.kind == AgendaKind.TASK && updated.kind == AgendaKind.EVENT) { changeWithUndo(updated, "Converted ${updated.title} to event"); taskDetail = null }
                        else saveItem(updated)
                    },
                    onDelete = ::deleteItem
                )
            } else {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        if (navigationDirection >= 0) {
                            (
                                slideInHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 420,
                                        easing = FastOutSlowInEasing
                                    ),
                                    initialOffsetX = { width -> width }
                                ) + fadeIn(animationSpec = tween(220))
                            ) togetherWith (
                                slideOutHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 360,
                                        easing = FastOutSlowInEasing
                                    ),
                                    targetOffsetX = { width -> -width / 4 }
                                ) + fadeOut(animationSpec = tween(180))
                            )
                        } else {
                            (
                                slideInHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 420,
                                        easing = FastOutSlowInEasing
                                    ),
                                    initialOffsetX = { width -> -width }
                                ) + fadeIn(animationSpec = tween(220))
                            ) togetherWith (
                                slideOutHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 360,
                                        easing = FastOutSlowInEasing
                                    ),
                                    targetOffsetX = { width -> width / 4 }
                                ) + fadeOut(animationSpec = tween(180))
                            )
                        }
                    },
                    label = "dayline-screen"
                ) { targetScreen ->
                    when (targetScreen) {
                DaylineScreen.TODAY -> TodayScreen(
                    items = visibleItems,
                    plans = plans,
                    showOrb = showOrb,
                    date = displayedDate,
                    onCalendar = { calendarOpen = true },
                    onSearch = { navigateTo(DaylineScreen.SEARCH) },
                    onSettings = { navigateTo(DaylineScreen.SETTINGS) },
                    canUndo = undoHistory.isNotEmpty(),
                    onUndo = ::undoLastChange,
                    onAdd = { addRequest = AddRequest(it, AgendaKind.EVENT) },
                    onAddAt = { date, time -> addRequest = AddRequest(date, AgendaKind.EVENT, time) },
                    onAddTaskAt = { date, time -> addRequest = AddRequest(date, AgendaKind.TASK, time) },
                    onStartFocusAt = { date, start, slotEnd ->
                        val duration = minOf(25L, Duration.between(start, slotEnd).toMinutes().coerceAtLeast(15L))
                        saveItem(DaylineItem(
                            id = UUID.randomUUID().toString(), title = "Focus", kind = AgendaKind.EVENT,
                            startDate = date, startTime = start, endTime = start.plusMinutes(duration), recurrence = Recurrence.ONCE,
                            focusCycle = FocusCycle.POMODORO_25_5, color = ItemColor.MONO
                        ))
                    },
                    onEdit = { openItem(it, displayedDate) },
                    onToggleTask = ::toggleTask,
                    onReschedule = { changeWithUndo(it, "Moved ${it.title} to ${it.startTime}", displayedDate) },
                    onResize = { changeWithUndo(it, "Resized ${it.title} to ${it.endTime}", displayedDate) },
                    onScheduleTask = { changeWithUndo(it, "Scheduled ${it.title} at ${it.startTime}", displayedDate) },
                    onReturnToday = ::goToday,
                    onOpenPlans = { planDate = displayedDate; switchGesturePage(DaylineScreen.PLANS) },
                    onSwipePlans = { swipeFrom(DaylineScreen.TODAY, 1) },
                    onSwipeUpcoming = { swipeFrom(DaylineScreen.TODAY, -1) }
                )
                DaylineScreen.PLANS -> PlansScreen(
                    plans = plans,
                    onImportProgramme = { importIcsLauncher.launch(arrayOf("text/calendar", "text/plain", "application/octet-stream", "text/*")) },
                    date = planDate,
                    onDateChange = { planDate = it },
                    onPlansChange = {
                        plans = it
                        store.savePlans(it)
                    },
                    onSearch = { navigateTo(DaylineScreen.SEARCH) },
                    onSettings = { navigateTo(DaylineScreen.SETTINGS) },
                    onAddActivity = { addRequest = AddRequest(displayedDate, AgendaKind.EVENT) },
                    onSwipeToday = { swipeFrom(DaylineScreen.PLANS, -1) }
                )
                DaylineScreen.CALENDAR -> CalendarScreen(
                    items = visibleItems, weekStartsMonday = weekStartsMonday, onMenu = ::goBack, onToday = ::goBack,
                    onAdd = { addRequest = AddRequest(it, AgendaKind.EVENT) }, onEdit = { item, date -> openItem(item, date) }, onToggleTask = ::toggleTask,
                    onOpenDay = { date ->
                        navigationDirection = -1
                        displayedDate = date
                        history = emptyList()
                        screen = DaylineScreen.TODAY
                    }
                )
                DaylineScreen.UPCOMING -> UpcomingScreen(
                    items = visibleItems, spaces = spaces,
                    onSearch = { navigateTo(DaylineScreen.SEARCH) },
                    onSettings = { navigateTo(DaylineScreen.SETTINGS) },
                    onAdd = { addRequest = AddRequest(it, AgendaKind.EVENT) }, onEdit = { item, date -> openItem(item, date) }, onToggleTask = ::toggleTask,
                    onSwipeToday = { swipeFrom(DaylineScreen.UPCOMING, 1) }
                )
                DaylineScreen.TASKS -> TasksScreen(
                    items = items, spaces = spaces, onMenu = ::goBack, onToday = ::goBack,
                    onAdd = { addRequest = AddRequest(it, AgendaKind.TASK) }, onOpenTask = { taskDetail = it }, onToggleTask = ::toggleTask
                )
                DaylineScreen.SEARCH -> SearchScreen(
                    items = visibleItems, spaces = spaces, onMenu = ::goBack, onToday = ::goBack,
                    onOpen = { item, date -> openItem(item, date) }, onAddAt = { date, time -> addRequest = AddRequest(date, AgendaKind.EVENT, time) }
                )
                DaylineScreen.SPACES -> SpacesScreen(
                    spaces = spaces, items = items, onMenu = ::goBack, onToday = ::goBack, onAdd = { newSpace = true }, onSpace = { spaceEditing = it }
                )
                DaylineScreen.SETTINGS -> SettingsScreen(
                    appearance = appearance, fontChoice = fontChoice, widgetFontChoice = widgetFontChoice, widgetEmojiChoice = widgetEmojiChoice,
                    widgetAutoSlide = widgetAutoSlide, glyphPreferences = glyphPreferences, glyphHardwareStatus = glyphHardwareStatus,
                    nowActivityEnabled = nowActivityEnabled, calendarSyncEnabled = calendarSyncEnabled, calendarPreferences = calendarPreferences,
                    deviceCalendars = deviceCalendars, spaces = spaces, lastCalendarSyncAt = lastCalendarSyncAt, calendarSyncError = calendarSyncError,
                    autoBetaUpdates = autoBetaUpdates, updateState = updateState, showOrb = showOrb, weekStartsMonday = weekStartsMonday,
                    onAppearance = { appearance = it; store.saveAppearance(it) },
                    onFontChoice = { fontChoice = it; store.saveFontChoice(it) },
                    onWidgetFontChoice = { widgetFontChoice = it; store.saveWidgetFontChoice(it); updateWidgets() },
                    onWidgetEmojiChoice = { widgetEmojiChoice = it; store.saveWidgetEmojiChoice(it); updateWidgets() },
                    onWidgetAutoSlide = { widgetAutoSlide = it; store.saveWidgetAutoSlide(it); updateWidgets() },
                    onGlyphPreferences = { glyphPreferences = it; store.saveGlyphPreferences(it); if (!it.enabled) glyphRuntime.clear(); glyphHardwareStatus = glyphController.status() },
                    onGlyphTest = { signal -> if (signal == DaylineGlyphSignal.BLINK) glyphController.blinkPreview() else glyphController.preview(signal); glyphHardwareStatus = glyphController.status() },
                    onOpenGlyphManager = {
                        if (!NothingGlyphBridge.openToyManager(appContext)) scope.launch { snackbarHostState.showSnackbar("Open Settings › Glyph Interface › Flip to Glyph › Always-on Glyph Toy") }
                    },
                    onNowActivityEnabled = {
                        nowActivityEnabled = it; store.saveNowActivityEnabled(it)
                        if (it && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        scope.launch(Dispatchers.IO) { runCatching { AlarmWindow.sync(appContext) } }
                    },
                    onCalendarSyncEnabled = { enabled ->
                        if (!enabled) { calendarSyncEnabled = false; store.saveCalendarSyncEnabled(false); calendarItems = emptyList(); updateWidgets() }
                        else if (AndroidCalendarSync.hasPermissions(appContext)) { calendarSyncEnabled = true; store.saveCalendarSyncEnabled(true); refreshCalendarOverlay() }
                        else calendarPermissionLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                    },
                    onCalendarPreferences = { calendarPreferences = it; store.saveCalendarPreferences(it); refreshCalendarOverlay() },
                    onAutoBetaUpdates = { autoBetaUpdates = it; store.saveAutoBetaUpdates(it); BetaUpdateScheduler.sync(appContext); if (it) checkForUpdates(false) },
                    onCheckUpdates = { checkForUpdates(false) },
                    onBackup = { backupLauncher.launch("dayline-backup.json") },
                    onRestore = { restoreLauncher.launch(arrayOf("application/json", "text/plain")) },
                    onExportIcs = { exportIcsLauncher.launch("dayline-calendar.ics") },
                    onImportIcs = { importIcsLauncher.launch(arrayOf("text/calendar", "text/plain", "application/octet-stream", "text/*")) },
                    onShowOrb = { showOrb = it; store.saveShowOrb(it) },
                    onWeekStart = { weekStartsMonday = it; store.saveWeekStartsMonday(it) },
                    onManageTasks = { navigateTo(DaylineScreen.TASKS) },
                    onManageCategories = { navigateTo(DaylineScreen.SPACES) },
                    onMenu = ::goBack, onToday = ::goBack
                )
                    }
                }
            }

            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 92.dp))
        }

        if (calendarOpen) CalendarPickerSheet(
            items = visibleItems,
            initialDate = displayedDate,
            weekStartsMonday = weekStartsMonday,
            onDismiss = { calendarOpen = false },
            onOpenDay = { date ->
                calendarOpen = false
                displayedDate = date
                switchGesturePage(DaylineScreen.TODAY)
            },
            onReturnToday = { calendarOpen = false; goToday() }
        )

        if (importingProgramme) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Importing programme") },
                text = {
                    Column {
                        CircularProgressIndicator()
                        Text("Saving your activities and Spaces together. Your existing calendar will be preserved.",
                            modifier = Modifier.padding(top = 12.dp))
                    }
                },
                confirmButton = {}
            )
        }

        importPreview?.let { preview ->
            var selectedCategories by remember(preview) { mutableStateOf(preview.categories.keys.toSet()) }
            val prepared = remember(preview, items, spaces, selectedCategories) {
                DaylineTransfer.prepareImport(preview, items, spaces, selectedCategories)
            }
            val selectedBlocks = preview.blocks.count { it.category in selectedCategories }
            AlertDialog(
                onDismissRequest = { importPreview = null },
                title = { Text("Import programme") },
                text = {
                    Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                        Text(preview.name, style = MaterialTheme.typography.titleMedium)
                        Text("${preview.sourceEvents} source events · ${preview.blocks.size} calendar blocks")
                        Text("${preview.blocks.minOf { it.item.startDate }} — ${preview.blocks.maxOf { it.item.startDate }}")
                        if (preview.skippedEvents > 0) Text("${preview.skippedEvents} unsupported or invalid events skipped")
                        Text("Overnight events are split across days. Categories become Spaces.", modifier = Modifier.padding(vertical = 8.dp))
                        preview.categories.forEach { (category, count) ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = category in selectedCategories, onCheckedChange = { checked ->
                                    selectedCategories = if (checked) selectedCategories + category else selectedCategories - category
                                })
                                Text("${category.ifBlank { "Uncategorised" }} · $count")
                            }
                        }
                        Text("${selectedBlocks - prepared.items.size} already imported · ${prepared.spaces.size - spaces.size} new Spaces")
                        Text("Existing calendar entries will not be replaced.", modifier = Modifier.padding(top = 8.dp))
                    }
                },
                confirmButton = {
                    TextButton(enabled = prepared.items.isNotEmpty(), onClick = {
                        val categories = selectedCategories
                        importPreview = null
                        importingProgramme = true
                        scope.launch {
                            val saved = withContext(Dispatchers.IO) {
                                runCatching { store.importProgramme(preview, categories) }
                            }
                            importingProgramme = false
                            saved.onSuccess { result ->
                                items = store.loadItems()
                                spaces = store.loadSpaces()
                                scope.launch(Dispatchers.IO) { runCatching { AlarmWindow.sync(appContext) } }
                                updateWidgets()
                                snackbarHostState.showSnackbar("Imported ${result.items.size} calendar blocks.")
                            }.onFailure {
                                snackbarHostState.showSnackbar("Could not import the programme. Existing entries have been kept.")
                            }
                        }
                    }) { Text("Import ${prepared.items.size}") }
                },
                dismissButton = { TextButton(onClick = { importPreview = null }) { Text("Cancel") } }
            )
        }

        pendingRecurringGestureEdit?.let { pending ->
            AlertDialog(
                onDismissRequest = { pendingRecurringGestureEdit = null },
                title = { Text("Edit recurring event") },
                text = { Text("Choose how much of this series should change.") },
                confirmButton = {
                    androidx.compose.foundation.layout.Column(
                        horizontalAlignment = Alignment.End
                    ) {
                        TextButton(
                            onClick = {
                                pendingRecurringGestureEdit = null
                                changeWithUndo(
                                    updated = pending.updated,
                                    message = pending.message,
                                    occurrenceDate = pending.occurrenceDate,
                                    recurrenceScope = RecurrenceEditScope.THIS_OCCURRENCE
                                )
                            }
                        ) { Text("This event") }
                        TextButton(
                            onClick = {
                                pendingRecurringGestureEdit = null
                                changeWithUndo(
                                    updated = pending.updated,
                                    message = pending.message,
                                    occurrenceDate = pending.occurrenceDate,
                                    recurrenceScope = RecurrenceEditScope.THIS_AND_FOLLOWING
                                )
                            }
                        ) { Text("This and following") }
                        TextButton(
                            onClick = {
                                pendingRecurringGestureEdit = null
                                changeWithUndo(
                                    updated = pending.updated,
                                    message = pending.message,
                                    occurrenceDate = pending.occurrenceDate,
                                    recurrenceScope = RecurrenceEditScope.ENTIRE_SERIES
                                )
                            }
                        ) { Text("All events") }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingRecurringGestureEdit = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        pendingRecurringDelete?.let { pending ->
            AlertDialog(
                onDismissRequest = { pendingRecurringDelete = null },
                title = { Text("Delete recurring event") },
                text = { Text("Choose how much of this series should be deleted.") },
                confirmButton = {
                    androidx.compose.foundation.layout.Column(
                        horizontalAlignment = Alignment.End
                    ) {
                        TextButton(
                            onClick = {
                                deleteRecurring(
                                    pending.item,
                                    pending.occurrenceDate,
                                    RecurrenceEditScope.THIS_OCCURRENCE
                                )
                            }
                        ) { Text("This event") }
                        TextButton(
                            onClick = {
                                deleteRecurring(
                                    pending.item,
                                    pending.occurrenceDate,
                                    RecurrenceEditScope.THIS_AND_FOLLOWING
                                )
                            }
                        ) { Text("This and following") }
                        TextButton(
                            onClick = {
                                deleteRecurring(
                                    pending.item,
                                    pending.occurrenceDate,
                                    RecurrenceEditScope.ENTIRE_SERIES
                                )
                            }
                        ) { Text("All events") }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingRecurringDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        eventDetail?.let { (shown, date) ->
            val live = visibleItems.firstOrNull { it.id == shown.id } ?: shown
            EventDetailSheet(
                item = live, occurrenceDate = date, allItems = visibleItems, spaceName = spaces.firstOrNull { it.id == live.spaceId }?.name,
                onEdit = { if (!live.calendarReadOnly) { editing = live; editingDate = date; eventDetail = null } },
                onMove = { moved, occurrence -> quickMoveWithUndo(moved, occurrence); eventDetail = null },
                onDismiss = { eventDetail = null }
            )
        }

        editing?.let { item ->
            QuickAddSheet(
                initialDate = editingDate ?: item.startDate, initialKind = item.kind, editing = item, spaces = spaces, templates = templates,
                onSave = ::saveItem, onSaveTemplate = ::saveTemplate, onDelete = ::deleteItem,
                onDismiss = { editing = null; editingDate = null }
            )
        } ?: addRequest?.let { request ->
            QuickAddSheet(
                initialDate = request.date, initialKind = request.kind, initialTime = request.time, spaces = spaces, templates = templates,
                onSave = ::saveItem, onSaveTemplate = ::saveTemplate, onDismiss = { addRequest = null }
            )
        }

        if (newSpace) SpaceEditSheet(calendars = deviceCalendars, onSave = { saveSpaces(spaces + it); newSpace = false }, onDismiss = { newSpace = false })
        spaceEditing?.let { space ->
            SpaceEditSheet(
                editing = space, calendars = deviceCalendars,
                onSave = { updated -> saveSpaces(spaces.map { if (it.id == updated.id) updated else it }); spaceEditing = null },
                onDelete = { doomed ->
                    saveSpaces(spaces.filterNot { it.id == doomed.id }); persistItems(items.map { if (it.spaceId == doomed.id) it.copy(spaceId = null) else it }); spaceEditing = null
                },
                onDismiss = { spaceEditing = null }
            )
        }

        if (onboardingComplete && postUpdateReleases.isNotEmpty() && postUpdateFromVersion != null) {
            PostUpdateWhatsNewSheet(
                releases = postUpdateReleases,
                fromVersion = postUpdateFromVersion!!,
                onDismiss = {
                    postUpdateReleases = emptyList()
                    postUpdateFromVersion = null
                    store.savePendingWhatsNewFromVersion(null)
                }
            )
        }
    }
}
