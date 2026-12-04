# Dayline v0.23.0.beta — Validation Report

This report tracks the current **v0.23.0.beta / versionCode 2300** source. GitHub Actions remains the authoritative Android/Compose compile gate.

- Plans remain separate from calendar events, Quick Add, busy time and conflict detection.\n- Plans repeat by weekday; one Monday definition applies to every Monday.\n- Meal Plans store structured food names and ingredient lists instead of per-date free-text fields.\n- Today shows a compact meal summary with Breakfast 06:00–09:00, Lunch 09:00–13:00, Snacks 15:00–17:00 and Dinner 18:00–21:00.
- Today swipe contract: left → Plans, right → Upcoming; reverse gestures return to Today.

## Large calendar recovery checks

- Synthetic 3,000-event ICS import and duplicate-import tests; bounded alarm-window regression test.
- Import persistence uses one Room transaction across items and Spaces; preexisting data remains intact on transaction failure.
- Device verification of startup recovery and launcher rendering is pending.

## Widget design checks

- Day Rhythm uses a coloured strip, endpoints and independent NOW/FREE and NEXT activity columns at actual 3×1 bounds, without a date header. Layout geometry is tested down to 180×40dp. Device screenshot validation remains pending.

- Classic remains the default; Activity Ticket and Day Rhythm are per-widget opt-in designs.
- Both use the same local data renderer for the configuration preview and actual widget.
- Verify compact, square and lock-screen layouts on device in light/dark mode, including long titles and idle days. Device validation pending.

## Release checks

- Beta target: **0.23.0.beta / 2300**.
- `docs/releases/v0.23.0.beta.md` contains concise **Added / Changed / Fixed** updater notes.
- Beta/Play flavor separation remains intact; Play stays on the stable base version and does not package the Nothing SDK.
- Tagged builds must verify signed APK versionName/versionCode against tag `v0.23.0.beta`.
- Calendar sync regression coverage must preserve a 06:00–09:30 local event when provider end data is temporarily unavailable.
- Static validation, recurrence/planning unit tests, Beta debug compile and Play debug compile must all pass before tagging.

## Minimal Day Rhythm and grouped settings

- Three primary pages keep horizontal swipe navigation and accessibility actions; no visible footer arrows or labels.
- Floating Add button overlays scrolling content; final items have safe bottom padding.
- Today uses widget palette and shared actual NOW/FREE and NEXT data; other dates show only their timeline.
- Settings index contains five groups, with nested widgets, activity management and advanced diagnostics. Stored preferences and data schema are unchanged.
- Test native translucent rendering, navigation gestures, settings back behavior and large font sizes on a physical device.

## Gesture-first navigation

- Today heading opens a calendar sheet initialized to the displayed date; selecting a date is provisional until Open day.
- The three primary pages retain their existing swipe directions, with equivalent accessible footer shortcuts and a central Quick Add button.
- Search and Settings have direct header controls. Existing tasks and categories remain accessible under Settings > Data; no data schema or migration change.
- Returning by swipe preserves the selected timeline date; Plans has an independent weekday selection.
- JVM tests cover main page order, boundaries and transition direction. Verify swipe vs event drag/resize, calendar selection and Back on physical devices.

## Today Flow

- Today exposes meaningful free gaps directly in the timeline.
- Tapping a free gap offers Event / Task / Focus actions.
- All-day events render in a separate strip and do not consume timed free-space calculations.
- Move, start-edge resize and end-edge resize are independent gesture targets.
- Whole-block moves preserve exact duration; the top edge changes only start and the bottom edge changes only end.
- Move/resize snaps every five minutes, with stronger 15-minute haptic landmarks.
- Both resize edges use larger invisible touch targets while keeping the visual handles minimal.
- Drag/resize previews show exact start/end/duration information and can auto-scroll the Today column.
- Longer blocks receive stronger proportional height, and conflicts expose a readable OVERLAP action.
- Past timed items fade without being removed from the day.
- Today animates into the current-time/useful-block position instead of snapping after page/date navigation.
- The Today control still returns a historical Month-opened day to the real current day, and on the real current day returns the timeline to now.

## Month + Day Preview

- Today, selected date and weekends have distinct but restrained treatments.
- Up to three event/task dots remain compact; extra density receives a small overflow mark.
- The calendar bottom sheet selects a date, shows the activity count and opens the Today timeline.
- All-day, timed activities and free gaps remain in the timeline, and existing tasks can be completed there.

## Planning + tasks

- `estimatedDurationMinutes` remains persisted and defaults to 30 minutes.
- Optional `earliestDate` and `deadlineDate` are persisted for tasks.
- Fit into my day uses the task scheduling window and refuses suggestions after the deadline.
- Busy intervals merge buffers and ignore all-day entries.
- Search free-time commands remain deterministic and local-only.

## Local Quick Add

- Parsing is deterministic and on-device; no AI model, account or network call is involved.
- Supported date words include Today, Tomorrow and weekday names/abbreviations.
- Supported time syntax includes 24-hour `H:mm` / `HH:mm` plus explicit ranges such as `6-9:30` and `18:30-20:00`.
- Supported durations include `45m`, `1h`, `1h30m` and dayparts such as morning/afternoon/tonight.
- Deterministic recurrence directives include every day/weekday/weekend/week/month and named weekdays.
- Deterministic reminder directives include forms such as `remind 30m` and `remind me 1h`.
- Compact dot shorthand recognizes time ranges, existing Space names, recurrence and reminders, e.g. `Lumen project.11:00-14:00.personal.daily.5min`.
- Dot shorthand strips recognized directives from the saved title while preserving genuine title periods such as `Dr. appointment`.
- New-item Quick Add shows a compact example while empty and an `UNDERSTOOD` line only when a documented shorthand directive is recognized.
- The preview describes only parsed directives (type/date/time/duration/recurrence/reminder/deadline); plain titles remain visually quiet and manual form choices are not falsely represented.
- Preview-label formatting is pure and covered by JVM tests for plain titles, relative/named dates, tasks, Focus, times and mixed durations.
- Leading `task` and `focus` are explicit type directives.
- `due Monday`-style deadlines populate Task planning metadata.
- Normal titles without a recognized directive remain normal titles and do not silently change Type/Date.
- Editing an existing item never reinterprets its title as shorthand.
- Event duration shorthand derives end time; Focus shorthand creates a custom Focus cycle.
- Event/task Notes persist through Room, JSON backup, Calendar DESCRIPTION and ICS DESCRIPTION; local Search includes note text.
- Calendar-backed Event → Task conversion clears provider-only identity/read-only/timezone metadata.

## Quick Move + conflicts

- Quick Move offers Before this block, After this block, Tomorrow morning, Tomorrow afternoon and Next free slot when valid.
- One-off moves retain Undo.
- Recurring form edits, timeline moves/resizes, Quick Move and deletion all offer This event / This and following / All events before persisting.
- Conflict UI shows overlap duration and offers a real post-conflict / next-free position.
- Keeping an overlap remains an explicit option.

## Search

- Existing text, Space, calendar, Today/Tomorrow, task/event/focus and month searches remain supported.
- This week / next week and weekday tokens resolve locally.
- `free Friday afternoon`-style queries return tappable free windows that open event creation at that time.
- Normal results are grouped by occurrence date.

## Calendar + timezone behavior

- Provider all-day instances are interpreted in UTC and remain separate from the timed day rail.
- Timed provider instances are interpreted with `EVENT_TIMEZONE` when available instead of silently forcing the device timezone.
- Mapped-event reconciliation stores all-day state and timezone identity alongside title/date/time/recurrence changes.
- Timed writes set `EVENT_TIMEZONE` / `EVENT_END_TIMEZONE` and calculate DTSTART/DTEND/EXDATE using the event timezone.
- Recurrence UNTIL conversion preserves the intended event-zone end date while serializing the provider rule in UTC.
- Calendar deletion/reconciliation behavior from v0.15 remains intact.
- Calendar sync stores a last-agreed fingerprint per mapped event. Provider-only changes reconcile in; local-only changes are preserved; divergent concurrent edits keep the Dayline version and surface a diagnostics conflict instead of silently overwriting it.
- Event details label Dayline-only, Dayline + Calendar and external Calendar ownership explicitly.

## JVM regression tests

CI runs pure JVM tests before Android assembly.

- Monthly series on the 31st skip shorter months instead of sliding to month-end.
- Excluded dates and recurrence end dates are enforced.
- All-day entries do not consume free time.
- Buffered busy windows merge correctly.
- Task suggestions obey earliest/deadline bounds.
- THIS OCCURRENCE detaches only the selected recurring occurrence.
- THIS + FOLLOWING keeps past/future exclusions on the correct series segment.
- ENTIRE SERIES preserves mapped Calendar provider identity.
- Beta version comparison/versionCode installability rules are covered.
- Beta bump/version-guard helpers are covered by Python regression tests.
- Updater release-note parsing preserves Added / Changed / Fixed content, stops at unsupported headings, strips unsupported source text and compacts Markdown spacing.
- Planning regression coverage includes adjacent busy blocks, quarter-hour fitting, previous-slot selection and overlap calculations.
- Quick Add parser tests cover time ranges, recurrence, reminders, dayparts, explicit/directive detection, mixed hour/minute durations and invalid/blank input.
- Duration invariant tests prove 06:00–09:30 stays 3h30 when moved, while top/bottom edge resizing modifies only the intended edge.
- Quick Add draft tests cover provider-metadata hygiene, manual-vs-explicit merge rules, task duration/deadline metadata and Focus shorthand.
- Room entity mapping tests round-trip every DaylineItem field and Space metadata while preserving list position.
- Glyph Center geometry stays symmetric and solid, Look left/right shift the full face by one column, removed legacy expressions fall back to Center, and Focus timer pixels stay inside the intended Matrix columns.

## Widgets

- Normal app mutations still trigger a Glance refresh and record the last refresh time.
- Reboot, app replacement, manual clock changes, timezone changes and date changes now also resync widgets in addition to reminders/Now Activity.
- Widget configuration remains owned by the widget configuration screen, with main Settings only explaining setup and per-widget filtering.
- Compact/square widgets expose Quick Add launch actions.
- Task pills can complete/reopen the relevant occurrence directly through a Glance ActionCallback.

## Updater

- Candidate updates must be newer by both semantic beta version and Dayline's versionCode convention.
- Cached update cards use the same installability rule, so stale releases are not resurfaced after an app upgrade.
- The update sheet shows live percentage progress while the APK downloads and switches to a verification state after transfer completes.
- Progress callbacks are throttled to percentage changes (or 256 KiB steps if total size is unknown) to avoid unnecessary Compose churn.
- If Android requires install-apps permission, returning to Dayline after granting it automatically resumes the verified APK install.
- Downloaded APK package, versionCode, byte size and SHA-256 checksum are verified before install.
- The downloaded APK signing certificate is compared with the currently installed Dayline beta before Android's installer opens.
- GitHub release-body cleanup preserves literal `## Added`, `## Changed`, `## Fixed` headings.
- Unsupported `##` headings terminate the current supported section so unrelated release text is not pulled into the updater.
- Source Markdown blank lines are removed during normalization; Settings supplies the visual spacing through its section cards.
- Settings continues rendering each heading in a separate card.
- APK size is retained in `BetaRelease`, shown as concise release metadata and verified against the downloaded file when GitHub reports a size.
- Package/version/checksum verification remains mandatory before the installer opens.
- GitHub 404/rate/network failures use concise current errors rather than claiming a public repository is private.

## Room storage + migration

- Events/tasks and Spaces are stored in the typed Room database; ordinary preferences remain in SharedPreferences.
- Room uses explicit converters for dates/times, enums, recurrence-day/date sets and task-detail lists.
- Item and Space position is persisted so the previous list order survives migration.
- On first v0.18 load, legacy SharedPreferences JSON is imported only when the corresponding Room table is empty.
- Migration completion uses a dedicated internal metadata preference and is marked only after Room writes succeed.
- Legacy item/Space source JSON is decoded strictly before migration may be marked complete.
- If any legacy source record is malformed, valid decodable rows may still be available in Room, but the migration marker stays incomplete and the original raw preference JSON is retained.
- Legacy active item/Space JSON keys are removed only after Room reports the migration complete.
- Existing Room rows are never overwritten merely because the one-time migration marker is absent.
- Ordinary event/task and Space replacements update the in-memory snapshot immediately and queue Room disk persistence on the single ordered Room executor.
- Before a queued write, Dayline journals the latest item/Space snapshot in SharedPreferences using the existing legacy-compatible JSON shape.
- A journal entry is removed only after the matching Room write succeeds; newer queued snapshots cannot be cleared by an older completion callback.
- Pending journal data is replayed with blocking Room writes during the next initialization after process death or a persistence failure.
- Room journal/error keys are excluded from normal backup payloads.
- Backup restore and rollback use explicit blocking Room replacement methods so settings/Room recovery remains deterministic.

## Backup / restore

- Backup schema remains version 2 and the serialized backup representation stays compatible with v1/v2 Dayline backups.
- Export synthesizes the existing JSON item/Space payload from Room instead of depending on stale preference copies.
- Restore rejects unknown future schema versions before changing existing state.
- Nested event/task JSON and Space records are decoded and validated before any current data is replaced.
- Selecting a backup shows event, task and Space counts and requires an explicit RESTORE action before replacement.
- Transient updater state, sync-health timestamps and widget-instance cache entries are excluded from backup payloads.
- Blank or duplicate event/task, Space and template IDs are rejected before restore can replace current local data.
- Room item/Space data is rolled back if the SharedPreferences portion of restore cannot be committed.
- Legacy version-1 backups remain accepted.

## Release discipline

- `scripts/bump_beta.py` prepares versionName/versionCode and release-facing metadata together.
- Its multi-line Gradle matching has a dedicated Python regression test that runs in Android CI.
- `scripts/check_beta_bump.py` compares functional changes against the latest beta tag.
- Android CI fetches full tag history and fails when functional app/build changes exist without a newer beta version.
- Main-branch CI cancels obsolete runs after a newer push; tagged beta release runs are never cancelled.
- Static validation derives the active beta version from Gradle and verifies README, CHANGELOG and updater release-note alignment.
- Static validation requires the v0.18 Room/KSP dependencies, Room database/repository/entities and Quick Add parser/mapper/test anchors.

## Beta diagnostics

- Available directly from Settings → Calendar → Sync diagnostics in the GitHub beta channel.
- Reports build/channel, Calendar sync, three-way reconciliation conflict count, last widget refresh, Room write health, next scheduled reminder, active Focus state and updater status.
- Glyph diagnostics report last successful frame timestamp, disconnect count, recovery count, send-failure count and last error text when present.
- Export Debug Log shares only diagnostic facts; event/task titles and calendar contents are excluded.

## Glyph reliability baseline

- The live idle face is deliberately limited to Center, left/right glances, Blink, Wink, Happy and rare Sleepy.
- Optional Brief app states use EYES_AND_STATES only as an interruption mode; the runtime returns to the eyes after the queued signal expires.
- Rest animation remains disabled; conservative v0.15.3 recovery remains unchanged.
- Instrumentation records transport outcomes without sending additional frames or creating a new heartbeat.
- Focus timer remains the centered stacked minutes/seconds layout.

## Navigation + accessibility

- Main destination changes remain instant; the disliked full-page animation stays removed.
- Today ↔ Upcoming swipe shortcuts remain available.
- Settings selector rows, compact text actions, calendar visibility controls and Glyph expression tests use larger touch targets while keeping visual chrome small.
- Toggle rows expose one coherent Switch semantic target and can be activated from either the label or switch.
- Calendar visibility exposes the calendar name plus Shown/Hidden state instead of an unlabeled filled/empty dot.
- Compact Settings actions expose Button roles for accessibility services.
- Timeline events, free gaps, conflict actions, task completion controls and resize handles expose spoken labels/state without changing visual layout.
- Static release validation guards the presence of these timeline accessibility semantics.
- The visual Glyph Matrix preview exposes one concise accessibility description instead of exposing 169 individual pixels.
- Typography continues using Material hierarchy so larger Android font scales can expand without fixed-height text clipping where practical.

## Android compile gate

Before tagging `v0.20.0.beta`, GitHub Actions must pass:

```text
:app:testBetaDebugUnitTest
:app:testPlayDebugUnitTest
:app:assembleBetaDebug
:app:assemblePlayDebug
```

The tag job additionally builds `:app:assembleBetaRelease`, verifies tag/APK identity and signature, validates the release-note file, generates SHA-256 and publishes the prerelease.

- Incomplete Focus shorthand keeps Add disabled until an explicit or manually selected start time exists, preventing accidental all-day Event saves.

## Navigation + motion

- Navigation opens as a compact bottom view tray rather than a side drawer, burger menu or full-screen launcher.
- The floating navigation control is a labelled VIEWS capsule rather than a burger/grid glyph.
- Today, Calendar, Upcoming and Tasks are primary tray destinations; Search, Spaces and Settings remain one tap away.
- Selecting a destination updates the page without dismissing the VIEWS tray; swipe down/outside dismissal closes it.
- Main destination changes use eased directional horizontal slide/fade transitions.
- The animated destination host always paints MaterialTheme.colorScheme.background so dark-mode swipes never reveal a white window.
- Today → Upcoming moves left; Upcoming → Today moves right.
- Today waits for the measured scroll range, then animates into the current-time/useful-block position instead of snapping.

- Today shows one meal glance at a time: NOW inside a meal window, otherwise the next scheduled meal; it disappears after the last meal.
