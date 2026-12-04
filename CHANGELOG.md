# Changelog

## 0.23.0.beta — Minimal Day Rhythm and grouped settings

### Added
- Full-width colourful Day Rhythm below Today, using the widget's real activity data and palette.
- Five-section Settings index with nested widget, existing activity and advanced controls.
- Accessibility actions for gesture navigation.

### Changed
- Remove bottom navigation arrows, labels and separator; use one translucent floating Add button.
- Rename the existing horizon preference to Day Rhythm without resetting saved preferences.
- Show calendar diagnostics only when sync is enabled; move beta diagnostics to Advanced.
- Preserve existing calendar, task, category, plan, widget and backup functionality.

### Fixed
- Keep the Day Rhythm visible while scrolling the timeline.
- Use the correct minor release version and retain separate dev and main channels.

## 0.22.0.beta — Gesture-first navigation milestone

### Added
- Gesture-first navigation with Upcoming, Today and Plans; calendar opens from the Today heading.
- Dedicated dev beta channel and SemVer release classification.

### Changed
- Remove obsolete navigation and duplicate full-screen calendar code.
- Main is reserved for stable deployment; beta releases are built from dev.
- Preserve all events, tasks, categories, plans, database migrations, signing keys and release history.

### Fixed
- Beta changelog fallback now follows dev.
- Supersede the incorrectly numbered v0.21.8.beta navigation feature with a minor release.
- Beta versionCode 2200 / versionName 0.22.0.beta.

## 0.21.8.beta — Gesture-first navigation

### Added
- Tap Today or its date to open a month calendar bottom sheet; select a day and open its timeline.
- Direct Search and Settings header controls, and a centered Quick Add button with adjacent page shortcuts.
- Existing Tasks and Categories remain accessible under Settings > Data.

### Changed
- Remove the Switch view menu and navigation tiles.
- Swipe right from Today for Upcoming and left for Plans; tap the footer arrows for the same navigation.
- Keep the selected timeline date when swiping between views; Plans uses its own selected weekday.

### Fixed
- Keep the Today heading accessible while the timeline scrolls.
- Use density-independent swipe thresholds.
- Preserve all existing data and the previous widget/import fixes.
- Beta versionCode 2108 / versionName 0.21.8.beta.

## 0.21.7.beta — Cleaner Day Rhythm

### Added
- Independent NOW and NEXT activity columns with brief remaining time and start time.
- Explicit FREE state when no activity is running.

### Changed
- Remove the date header and give more room to the timeline and activity titles.
- Use medium-weight activity typography and condensed secondary labels, keeping the fixed 3×1 layout.
- Day Rhythm always displays both activity columns; Classic and Activity Ticket keep their content-mode behavior.

### Fixed
- Never promote an upcoming event into the current activity position.
- Constrain long titles independently and distinguish tomorrow's activities.
- Beta versionCode 2107 / versionName 0.21.7.beta.

## 0.21.6.beta — Day Rhythm 3×1

### Added
- Reference-matched Day Rhythm layout with date/time header, full-width activity strip, 00:00 and 24:00 labels, prominent activity title and left/right footer.
- Regression tests for compact geometry and NOW/NEXT footer text.

### Changed
- Restore the compact widget's fixed 3×1 launcher target. The separate Card widget remains available.
- Use one consistent Day Rhythm composition at compact sizes, preserving aspect ratio, light/dark palette and real calendar colours.

### Fixed
- Remove the simplified one-row Day Rhythm layout that omitted information from the chosen design.
- Keep next activity and time aligned on the right, with current status and countdown on the left.
- Beta versionCode 2106 / versionName 0.21.6.beta.

## 0.21.5.beta — Large calendar recovery and widget layout

### Added
- Bounded rolling 24-hour alarm window with a maximum of 48 candidate items per scheduler.
- New dedicated Dayline Card 3×2 widget displays the full Activity Ticket or Day Rhythm design; the compact widget can also resize vertically.
- Added a synthetic 3,000-event programme import regression test.

### Changed
- Large programme imports now save items and Spaces together in a single Room transaction off the UI thread.
- Startup database recovery and alarm resynchronization run off the UI thread, including package replacement.
- Widget artwork uses exact launcher bounds, aspect-preserving rendering, and distinct compact/full layouts.

### Fixed
- Avoid registering alarms for every future imported calendar event at once.
- Cancel legacy alarms without deleting calendar items or settings.
- Avoid duplicate NEXT labels and stretched widget text.
- Beta versionCode 2105 / versionName 0.21.5.beta.

## 0.21.4.beta — Programme import

### Added
- Added per-widget Activity Ticket and Day Rhythm styles with matching configuration previews and day/night palettes.
- Import dated programmes from Plans or Settings with a category-selectable preview.
- Automatically create or reuse local Spaces from calendar categories.
- Prevent duplicate imports using stable event identities.
- Preserve descriptions and timezone metadata; split explicit overnight events across days.
- Added parser regression tests for programme import, folded descriptions and duplicate prevention.

### Changed
- Calendar import parsing runs off the main thread.
- Bumped beta versionCode to **2104** and beta versionName to `0.21.4.beta`.

## 0.21.3.beta — One meal at a time

### Changed
- Today now shows only one meal at a time instead of the full day's meal list.
- During a meal window, the card shows that meal as **NOW**.
- Between meal windows, the card shows only the next scheduled meal as **NEXT**.
- After the final meal window ends, the meal glance disappears for the day.
- The compact card still opens Plans when tapped.

### Fixed
- At 15:47, for example, Today shows only Snacks instead of Breakfast, Lunch, Snacks and Dinner together.
- Added regression coverage for current meal, next meal and end-of-day behavior.
- Bumped beta versionCode to **2103** and beta versionName to `0.21.3.beta`.

## 0.21.2.beta — Today meal summary

### Added
- Added a compact **Today's meals** card to Today when a weekly Meal Plan has food scheduled for that day.
- Added time windows for Breakfast **06:00–09:00**, Lunch **09:00–13:00**, Snacks **15:00–17:00** and Dinner **18:00–21:00**.
- Added current-meal highlighting and automatic fading for meals that have already passed.
- Tapping the summary opens Plans directly.

### Changed
- Today shows only meal names, not ingredients, so the timeline stays clean and compact.
- Weekly Plan recurrence remains the source of truth, so Monday foods automatically appear in every Monday summary.

### Fixed
- Added regression coverage for Today meal windows and weekday-specific food selection.
- Bumped beta versionCode to **2102** and beta versionName to `0.21.2.beta`.

## 0.21.1.beta — Weekly meal plans

### Added
- Added structured Plan items with a name, ingredient/detail list, section and repeating weekdays.
- Added a compact Monday–Sunday weekly selector and per-section **+ Add** actions.
- Added multi-day recurrence so one food can repeat every Monday, or on any selected combination of weekdays.
- Added clean food cards that show the food name with ingredients underneath.

### Changed
- Replaced the per-date Plan text boxes with a weekly list builder.
- The Meals template now behaves like a real meal plan: Breakfast, Lunch, Dinner and Snacks each hold reusable food entries.
- The floating + button now adds a food/item when a Plan already exists.

### Fixed
- Existing v0.21.0 date-specific Plan text is migrated into weekly repeating items based on its stored weekday.
- Duplicate migrated foods for the same weekday/section/title are collapsed.
- Bumped beta versionCode to **2101** and beta versionName to `0.21.1.beta`.

## 0.21.0.beta — Plans

### Added
- Added optional **Plans** for date-aware routines that should not occupy calendar time.
- Added a **Meals** starter template with Breakfast, Lunch, Dinner and Snacks, plus fully custom plan names and sections.
- Added per-day plan entries, day browsing and JSON backup/restore support.
- Added Plans as a secondary destination in the VIEWS tray.

### Changed
- Today now uses the three-page gesture model: **swipe left → Plans** and **swipe right → Upcoming**.
- Plans use their own editor instead of calendar Quick Add and never create events, reminders, busy blocks or conflicts.

### Fixed
- Added plan-model regression coverage for date isolation, blank-entry cleanup and section removal.
- Bumped beta versionCode to **2100** and beta versionName to `0.21.0.beta`.


## 0.20.2.beta — Dark-safe navigation transitions

### Added
- Added an opaque theme background behind the animated page host so transitions never expose the Activity window.
- Added Activity-window background synchronization with Dayline's resolved light/dark color scheme.

### Changed
- Page transitions keep the active Dayline background painted for the entire slide/fade animation, including edge-to-edge areas.
- Choosing a destination from the VIEWS tray now switches the page underneath while keeping the tray open for additional navigation.

### Fixed
- Fixed a brief white flash appearing between pages while swiping or navigating in dark mode.
- Fixed the platform light window briefly showing through when AnimatedContent moved both destination surfaces off the same pixels.
- Bumped beta versionCode to **2002** and beta versionName to `0.20.2.beta`.


## 0.20.1.beta — Navigation tray + smoother Today return

### Added
- Added a compact bottom **view tray** with Today, Calendar, Upcoming and Tasks as primary destinations plus Search, Spaces and Settings as secondary destinations.
- Added a labelled **VIEWS** capsule so navigation no longer depends on a burger/grid menu glyph.

### Changed
- Replaced the full-screen Navigation Hub with a thumb-friendly bottom sheet that can be dismissed by swiping down.
- Lengthened and eased horizontal page transitions so left/right navigation reads as one continuous movement.
- Today now waits for the measured timeline scroll range before animating toward the current-time area.
- Kept Notes directly available while creating/editing events and tasks, with the same persisted Notes data used in details, Search, Calendar descriptions, backups and ICS.

### Fixed
- Fixed returning to Today by swipe sometimes snapping to the current-time position because the scroll target was calculated before layout completed.
- Updated release validation for the new navigation tray and measured-scroll animation.
- Bumped beta versionCode to **2001** and beta versionName to `0.20.1.beta`.


## 0.20.0.beta — Navigation, motion + notes

### Added
- Added a full-screen **Navigation Hub** with a stable two-column destination grid, a prominent Quick Add action and inline Undo access.
- Added directional page transitions so left/right navigation visibly follows the gesture instead of instantly replacing the screen.
- Added free-text **Notes** to events and tasks, editable from Quick Add/event editing and Task details.
- Added note persistence through Room, JSON backup/restore, Android Calendar descriptions and ICS import/export.
- Added note text to local Search.

### Changed
- Replaced the old stacked burger/menu sheet with a cleaner full-screen destination picker.
- Replaced the three-line burger icon with a compact 2×2 navigation glyph.
- Today now animates to the useful part of the timeline/current-time area after entering or changing dates instead of snapping there.
- Android Calendar reconciliation now includes event descriptions as Dayline notes.

### Fixed
- Fixed swipe-right back to Today feeling discontinuous when the current-time position was far down the timeline.
- Fixed notes on editable external Calendar events disappearing after the overlay refreshed.
- Added a Room 1→2 migration so existing installations gain Notes without losing stored events.
- Bumped beta versionCode to **2000** and beta versionName to `0.20.0.beta`.



## 0.19.2.beta — Compact Quick Add shorthand

### Added
- Added compact dot-separated Quick Add directives such as `Lumen project.11:00-14:00.personal.daily.5min`.
- Added dynamic Space-name matching for dot shorthand, so any existing Dayline Space can be selected without hardcoded names.
- Added live preview output for recognized Space, recurrence and reminder directives.

### Changed
- Compact dot shorthand is parsed deterministically on-device while preserving periods that are genuinely part of an event title.
- Plain titles such as `daily` remain plain titles unless dot shorthand is actually being used.

### Fixed
- Fixed `.daily` being left inside the event title instead of setting Daily recurrence.
- Fixed `.5min` being left inside the title instead of setting a 5-minute reminder.
- Fixed `.personal`-style Space tokens being ignored even when a matching Space exists.
- Fixed recognized shorthand leaving punctuation attached to the saved event name.
- Bumped beta versionCode to **1902** and beta versionName to `0.19.2.beta`.



## 0.19.1.beta — Quick Add finalization

### Added
- Added **Quick Add** directly to the navigation sheet so event creation remains reachable from every destination, even when a screen does not show its floating action.

### Changed
- Kept the v0.19 Timeline 2.0 feature set intact while making Quick Add a permanent primary navigation action as well as a labeled floating action.

### Fixed
- Fixed Quick Add being able to feel absent depending on which Dayline screen was open.
- Bumped beta versionCode to **1901** and beta versionName to `0.19.1.beta`.


## 0.19.0.beta — Timeline 2.0

### Added
- Added a clearly labeled **Quick Add** primary action plus local shorthand for time ranges, dayparts, recurrence and reminders.
- Added top-edge event resizing so the start can change independently from the end, while whole-block dragging preserves exact duration.
- Added all three recurring edit scopes — **This event**, **This and following**, and **All events** — across form saves, timeline gestures, Quick Move and deletion.
- Added a short local Undo history available from Dayline navigation after edits, moves, deletes and task completion.
- Added widget Quick Add shortcuts and direct task completion actions.
- Added three-way Calendar sync baselines so concurrent Dayline/provider changes are detected instead of silently overwriting a newer local edit.
- Added visible Calendar sync diagnostics, reconciliation conflict counts and explicit Dayline/external Calendar ownership labels.

### Changed
- Timed events now share one duration invariant across planning, timeline movement and resizing.
- Today gives longer events stronger visual height, labels EVENT/TASK/FOCUS directly and uses a clear **OVERLAP** action.
- Settings is consolidated around Appearance, Calendar, Widgets, Glyph, Notifications, Data and About.
- Glyph idle motion now focuses on left/right glances, Happy, Wink and rare Sleepy; optional brief app states return to the eyes automatically.
- Quick Add preview now shows recurrence and reminder directives before saving.

### Fixed
- Fixed Quick Add being easy to miss behind an unlabeled floating plus button.
- Fixed timeline start changes requiring whole-event movement instead of independent top-edge resizing.
- Fixed recurring Quick Move and deletion using inconsistent scope behavior.
- Fixed Calendar reconciliation being able to replace a local unsynced change when the provider still held the previous shared state.
- Bumped beta versionCode to **1900** and beta versionName to `0.19.0.beta`.


## 0.18.12.beta — Stable event duration

### Added
- Added a calendar-provider time policy with RFC 2445 duration parsing and regression coverage for multi-hour events.
- Added explicit preservation of the existing local duration when Android Calendar temporarily returns no trustworthy event end.

### Changed
- Calendar reconciliation now treats missing or malformed provider end data as unknown instead of inventing a one-hour duration.
- If the provider moves an event start but omits its end, Dayline preserves the event's existing duration relative to the new start.

### Fixed
- Fixed multi-hour events such as **06:00–09:30** randomly collapsing to **06:00–07:00** after calendar synchronization.
- Fixed invalid or missing recurring-event duration data overwriting a valid Dayline end time.
- Bumped beta versionCode to **1812** and beta versionName to `0.18.12.beta`.



## 0.18.11.beta — Recurring drag scope

### Added
- Added a recurrence-scope prompt after dragging a recurring event to change its start time or end time: **Only this event** or **Every event**.
- Added a shared gesture-scope helper so whole-series timeline edits preserve the series' original start date while applying the dragged time changes.

### Changed
- Timeline move and resize gestures no longer silently default recurring events to a single-occurrence edit.
- Recurring drag changes are not persisted until a scope is selected.

### Fixed
- Fixed dragging the start time of a recurring event creating a detached occurrence without asking whether the whole series should change.
- Fixed dragging the end time of a recurring event behaving like a duplicate/overlap edit instead of a scoped series edit.
- Bumped beta versionCode to **1811** and beta versionName to `0.18.11.beta`.


## 0.18.10.beta — Recurring event edit scope

### Added
- Added an edit-scope prompt after saving a recurring event: **Only this event** or **Every event**.
- Added explicit SeriesEditResult tracking so recurrence edits return the actual saved occurrence/master.

### Changed
- Removed the always-visible recurrence scope pills from the event form; the choice is now made only when saving a recurring event.
- Whole-series edits keep the existing series identity and selected-occurrence edits create a detached one-off while excluding the original occurrence.

### Fixed
- Fixed editing one occurrence being reported as a conflict with the detached occurrence Dayline had just created.
- Fixed recurring edits feeling like they added a duplicate instead of clearly asking whether to update one event or the whole series.
- Bumped beta versionCode to **1810** and beta versionName to `0.18.10.beta`.


## 0.18.9.beta — Post-update What's new

### Added
- Added a one-time post-update What's new sheet that appears after a successful app version upgrade.
- Added persisted previous-version and pending-What's-New state so skipped releases can be reconstructed exactly after installation.
- Added retry-safe post-update history loading: failed note fetches keep the original from-version until the sheet can be shown.

### Changed
- Post-update notes reuse the same exact per-release Added / Changed / Fixed cards used by the updater and Settings changelog.
- First installs do not show an upgrade sheet, and dismissing What's new marks that upgrade history as seen.

### Fixed
- Fixed upgrade notes being lost once the newly installed APK replaced the old version and no longer knew where the user upgraded from.
- Bumped beta versionCode to **1809** and beta versionName to `0.18.9.beta`.


## 0.18.8.beta — Version-aware update history

### Added
- Added a Settings → Beta updates → Changelog sheet with exact Added / Changed / Fixed notes for each published beta.
- Added pure release-history selection so Dayline retains both the latest installable release and every version missed since the installed build.
- Added regression coverage for exact missed-release selection and repository changelog parsing.

### Changed
- What's new now checks the installed version and renders each missed beta separately, oldest to newest, instead of merging notes into the newest release.
- GitHub Releases provide APK/date metadata while Dayline's repository CHANGELOG.md provides the authoritative per-version notes.
- Cached update cards are refreshed before opening What's new when their missed-release history is unavailable.

### Fixed
- Fixed skipped beta versions being represented as one synthetic cumulative release.
- Fixed historical release notes becoming inaccurate when a GitHub release body was written as a catch-up summary.
- Bumped beta versionCode to **1808** and beta versionName to `0.18.8.beta`.


## 0.18.7.beta — Cumulative What's new

### Added
- Added cumulative beta update history so the in-app What's new sheet includes every release newer than the installed version.
- Added regression coverage for upgrading directly from 0.17.0.beta through the current beta.

### Changed
- Missed update notes are now grouped version by version, newest first, instead of showing only the latest release.
- The beta updater now reads up to 100 GitHub releases when building the missed-update history.

### Fixed
- Fixed skipped beta releases disappearing from What's new when several versions are installed at once.
- Bumped beta versionCode to **1807** and beta versionName to `0.18.7.beta`.


## 0.18.6.beta — Safe Focus shorthand

### Added
- Added save gating for incomplete Focus shorthand.

### Changed
- Started a focused Quick Add safety patch after freezing v0.18.5.beta.

### Fixed
- Bumped beta versionCode to **1806** and beta versionName to `0.18.6.beta`.


## 0.18.5.beta — Honest Focus shorthand

### Added
- Added a clear incomplete-state hint when Focus shorthand is missing a required start time.

### Changed
- Started a focused Quick Add consistency patch after freezing v0.18.4.beta.

### Fixed
- Bumped beta versionCode to **1805** and beta versionName to `0.18.5.beta`.


## 0.18.4.beta — Quick Add preview

### Added
- Added a compact live interpretation preview for local Quick Add shorthand.

### Changed
- Started a discoverability pass for deterministic Quick Add after freezing v0.18.3.beta.

### Fixed
- Bumped beta versionCode to **1804** and beta versionName to `0.18.4.beta`.


## 0.18.3.beta — Durable queued Room writes

### Added
- Added a lightweight SharedPreferences recovery journal for the latest queued item and Space Room snapshots.
- Added startup replay for pending journals and hidden beta diagnostics for Room write health.
- Added queued-write success/failure callbacks so Dayline clears only the exact snapshot that actually reached Room.

### Changed
- Normal Room writes remain non-blocking and ordered, while the latest pending snapshot stays recoverable outside Room until persistence succeeds.
- Older write completions cannot clear a newer pending journal.
- Pending item/Space journals and Room write errors are excluded from user backup payloads.

### Fixed
- Closed the process-death/persistence-failure durability gap between an immediate UI mutation and its asynchronous Room disk write.
- A failed queued write now leaves its recovery journal intact for replay on the next initialization instead of failing silently.
- Bumped beta versionCode to **1803** and beta versionName to `0.18.3.beta`.

## 0.18.2.beta — Non-blocking Room writes

### Added
- Added ordered background persistence for ordinary event/task and Space Room writes.
- Added explicit blocking Room replacement methods reserved for restore/rollback safety.

### Changed
- Normal item/Space mutations update Dayline's in-memory snapshot immediately and queue disk persistence on the single Room executor.
- Room writes remain ordered without making drag, resize, Quick Add, task completion or other UI mutations wait for disk I/O.
- Backup restore and rollback continue to wait for Room writes before committing settings changes.

### Fixed
- Fixed the v0.18 Room migration reintroducing synchronous disk waits into normal UI mutation paths.
- Bumped beta versionCode to **1802** and beta versionName to `0.18.2.beta`.

## 0.18.1.beta — Safe Room migration

### Added
- Added migration-source validity flags and regression coverage for malformed legacy item/Space data.
- Added an explicit migration-completion result from the Room repository so callers know whether the old source may be discarded safely.

### Changed
- Legacy SharedPreferences item/Space JSON is decoded strictly before Room migration can be marked complete.
- Valid decodable legacy rows can still seed an empty Room table, but malformed source keeps the migration open for recovery.
- Legacy active item/Space preference keys are removed only after Room confirms the migration marker.

### Fixed
- Fixed a data-loss edge case where malformed legacy JSON could be partially skipped and then deleted after migration.
- Bumped beta versionCode to **1801** and beta versionName to `0.18.1.beta`.

## 0.18.0.beta — Room + local Quick Add

### Added
- Added a typed Room database for events/tasks and Spaces, backed by KSP-generated Room code.
- Added a one-time migration repository that imports existing SharedPreferences item/Space JSON into Room without overwriting already-migrated Room rows.
- Added explicit Room entities, converters, ordered DAOs and domain round-trip regression tests.
- Added a fully local deterministic Quick Add parser for shorthand such as `gym tomorrow 7:30 1h`, `dentist Friday 14:00`, `task report 45m due Monday` and `focus 50m at 18:00`.
- Added pure Quick Add draft/merge tests covering provider identity, task planning fields, explicit directives and Focus shorthand.

### Changed
- Events/tasks and Spaces now use Room as their live source of truth; ordinary settings remain in SharedPreferences.
- Existing list order is preserved explicitly in Room.
- Legacy item/Space preference keys are removed after a successful Room migration.
- Backup/export still emits the existing v1/v2-compatible JSON representation, and restore writes imported items/Spaces back into Room.
- Quick Add item construction and shorthand merging now live in pure Kotlin data-layer code instead of Compose.
- Normal text remains normal: shorthand only overrides fields when the parser finds an explicit task/focus/date/time/duration/due directive.

### Fixed
- Converting an Android Calendar-backed event into a task no longer leaves stale provider IDs, calendar metadata, read-only state or timezone attached to the task.
- Timed event → all-day conversion keeps legitimate Calendar mapping while clearing timed-only timezone/reminder/Focus state.
- Backup restore rolls Room item/Space data back if restoring SharedPreferences settings fails.
- Bumped beta versionCode to **1800** and beta versionName to `0.18.0.beta`.

## 0.17.4.beta — Reliability guard coverage

### Added
- Added regression coverage for the beta-bump guard and release-version enforcement.
- Added unit-tested parsing for updater release notes, including Added / Changed / Fixed sections and unknown-heading boundaries.
- Added planning-engine edge-case coverage for adjacent busy blocks, quarter-hour fitting, previous-slot selection and overlap math.

### Changed
- Continued the reliability pass with stricter release automation and backup validation.
- Extracted GitHub release-note normalization into a pure Kotlin helper shared by the beta updater.
- Added spoken labels/state to timeline events, free gaps, conflict controls, task completion controls and resize handles without changing the visual layout.

### Fixed
- Backup restore now rejects blank or duplicate event/task, Space and template IDs before replacing local data.
- Updater release-note normalization no longer retains unnecessary blank rows between headings and bullets.
- Bumped beta versionCode to **1704** and beta versionName to `0.17.4.beta`.


## 0.17.3.beta — Glyph preference migration

### Added
- Legacy Glyph preference normalization for upgraded installs.

### Changed
- Started a focused Glyph migration patch after freezing v0.17.2.beta.

### Fixed
- Bumped beta versionCode to **1703** and beta versionName to `0.17.3.beta`.


## 0.17.2.beta — Accessibility polish

### Added
- Added explicit accessibility roles and spoken visibility state to compact Settings controls.

### Changed
- Toggle rows are now one coherent switch target, so tapping the label or switch changes the same setting.
- Calendar visibility controls announce the calendar name plus Shown/Hidden state instead of exposing only a filled/empty dot.
- Compact Settings actions expose button semantics while retaining Dayline's minimal visual treatment.

### Fixed
- Fixed Settings controls that were visually tappable but did not expose clear control semantics to accessibility services.
- Bumped beta versionCode to **1702** and beta versionName to `0.17.2.beta`.

## 0.17.1.beta — Reliability

### Added
- Added a beta-version bump helper so versionName, versionCode, README and updater release-note scaffolding can move together.
- Added a CI beta-bump guard that compares functional changes with the latest beta tag.
- Added updater/version, Glyph Matrix geometry and recurrence-edit regression tests.
- Added a regression test for the beta bump helper itself, including multi-line Gradle flavor matching.
- Added backup restore previews so Dayline shows event, task and Space counts before replacing local data.
- Added live APK download progress in the in-app beta updater.

### Changed
- Static validation now derives the active beta version from Gradle and checks README, CHANGELOG and updater release-note alignment.
- Main-branch Android CI cancels obsolete in-progress builds while tagged beta release builds remain non-cancellable.
- Backup schema moved to version 2 and excludes transient updater/sync/widget-instance cache state.
- Backup restore validates nested event/task and Space payloads before clearing current data.
- Saved events/tasks, Spaces, templates and calendar rules now isolate malformed records instead of discarding the whole collection.
- Item saves update SharedPreferences immediately and persist to disk asynchronously instead of blocking the UI thread.
- The beta updater verifies the downloaded APK signing certificate against the installed Dayline beta before opening Android's installer.
- Download progress callbacks are throttled to meaningful percentage/byte changes instead of updating Compose for every stream chunk.
- Settings text actions and Glyph expression controls now use larger touch targets, and the Glyph preview has an accessibility description.

### Fixed
- Prevented stale release metadata from silently drifting away from the embedded beta version.
- Fixed multi-line matching in the beta bump helper.
- Cached update cards now use versionCode-aware installability checks, matching live GitHub update checks.
- Granting Android's install-apps permission now resumes the verified beta installation automatically when returning to Dayline.
- Restore rejects unsupported or malformed backups before replacing local state while retaining compatibility with version-1 backups.
- Bumped beta versionCode to **1701** and beta versionName to `0.17.1.beta`.

## 0.17.0.beta — Flow

### Added
- Added visible **FREE** gaps directly to Today with quick actions for Event, Task and Focus.
- Added a dedicated **ALL DAY** strip above the timed timeline.
- Added task scheduling windows with optional earliest/deadline dates and deadline-aware Fit into my day suggestions.
- Added Quick Move v2 choices for before/after a block, tomorrow morning/afternoon and next free slot.
- Added actionable conflict resolution with overlap duration and real free-slot suggestions.
- Added Search commands for this week, next week, weekdays and local free-time queries such as `free Friday afternoon`.
- Added richer beta diagnostics: last widget refresh, next reminder, active Focus state, Glyph last-frame time, disconnect/recovery/send-failure counters and a shareable text debug report.
- Added recurrence/planning unit tests to CI.

### Changed
- Today move/resize now snaps every 5 minutes, gives stronger 15-minute haptics, uses a larger resize target, exposes clearer floating time previews and can auto-scroll during long drags.
- Past events fade gently and Today opens near the useful part of the current day rather than always at the top.
- Month selection, weekends and busy-day overflow are more legible; Day Preview is split into ALL DAY / AGENDA / FREE TIME with an OPEN DAY action.
- Task fitting respects earliest/deadline bounds.
- Android Calendar reads, reconciles and writes timed events in their provider timezone; Quick Add preserves timezone and v0.17 task scheduling metadata when editing an existing item.
- Widgets refresh after reboot, app replacement, manual clock changes, timezone changes and date changes instead of waiting for the next app mutation.
- Updater network parsing now preserves Added / Changed / Fixed headings, shows concise publish-date/APK-size metadata and verifies the reported APK byte size before install when GitHub provides it.
- Glyph transport recovery behavior is unchanged; v0.17 only adds local instrumentation around successful frames and failures.

### Fixed
- Fixed the real updater parser stripping the section headings before the separate changelog cards could render them.
- Fixed all-day events consuming timed free-space calculations or creating false overlap conflicts.
- Hardened monthly recurrence semantics so 29th/30th/31st series do not silently shift into shorter months.
- Fixed timed Android Calendar events losing their provider timezone after a Dayline edit.
- Fixed widgets remaining visually stale after system time/date/timezone changes.
- Bumped beta versionCode to **1700** and beta versionName to `0.17.0.beta`.

## 0.16.1.beta — Navigation + updater polish

### Added
- Added visually separated updater cards for **Added**, **Changed** and **Fixed** release-note sections.

### Changed
- Removed the global page slide/fade transition so main destinations switch instantly and cleanly.
- Kept Today → Upcoming left-swipe and Upcoming → Today right-swipe gestures without animating the whole page.

### Fixed
- Fixed updater notes appearing like one uninterrupted changelog block despite having section headings.
- Bumped beta versionCode to **1601** and beta versionName to `0.16.1.beta`.

## 0.16.0.beta — Planning

### Added
- Added a planning-first Month view with compact multi-item day indicators and a tap-to-open Day preview.
- Added local free-time detection that merges busy blocks, respects buffers and exposes useful gaps without network/AI processing.
- Added persistent task duration estimates plus **Fit into my day** suggestions for matching free blocks over the next seven days.
- Added a compact event detail sheet with **Quick Move** actions for Later today, Tomorrow and Next free slot.
- Added hidden beta diagnostics behind five taps on **Settings → About → Build**.
- Added swipe navigation: swipe left on Today to open Upcoming; swipe right on Upcoming to return to Today.

### Changed
- Added a directional horizontal slide/fade animation between Today and Upcoming.
- Moved Upcoming's crowded permanent filter chip rows into one compact Filter sheet while preserving Today/Tomorrow/7 days/All and event/task/focus/meeting/holiday/calendar/Space filtering.
- Month selection now opens a day preview with its agenda and free-time windows instead of permanently expanding an agenda under the grid.
- Scheduled tasks now reserve their estimated duration in free-time and overlap calculations.

### Fixed
- Quick Move on a recurring event now detaches only the selected occurrence rather than moving the master series.
- Kept the v0.15 Daily Flow, updater, notification, Calendar sync and Glyph reliability work intact.
- Bumped beta versionCode to **1600** and beta versionName to `0.16.0.beta`.

## 0.15.4.beta — Update sheet + Focus timer polish

### Added
- Added a clean in-app **What's new** layout that parses updater-facing release notes into readable **Added / Changed / Fixed** groups.

### Changed
- Replaced the text-only update action with a distinct full-width **Download & update** button.
- After a verified APK download, Dayline now immediately opens Android's installer; when install permission is required, the action becomes **Continue update**.
- Narrowed the stacked Focus timer digits from 5 columns to 4 columns and centered each two-digit line with two columns of side padding.

### Fixed
- Fixed the update sheet rendering raw release Markdown and mixing changelog content with download/install actions.
- Fixed Focus timer digits appearing too close to or over the visible Phone (4a) Pro Glyph Matrix border.
- Bumped beta versionCode to **1504** and beta versionName to `0.15.4.beta`.

## 0.15.3.beta — Glyph stability hotfix

### Added
- Added a conservative Glyph recovery watchdog that waits for Nothing's Matrix service to recover naturally before rebuilding the SDK binding.

### Changed
- Serialized Glyph SDK callback state changes onto the main looper to avoid binder-thread races with the animation renderer.
- Replaced rapid 750 ms reconnect churn with a delayed recovery path that performs a clean `unInit → init` only after a sustained disconnect and backs off repeated attempts.
- Suppressed duplicate unchanged frames inside the hardware bridge so the old 4-second recovery heartbeat no longer reaches the Matrix hardware.

### Fixed
- Fixed the regression where the v0.14.9 reconnect/heartbeat strategy could make eye animations and Focus timer frames freeze more often and for longer.
- Fixed repeated SDK reinitialization while Nothing's proxy service was already trying to reconnect.
- Bumped beta versionCode to **1503** and beta versionName to `0.15.3.beta`.

## 0.15.2.beta — Daily Flow release alignment

### Added
- Added updater-facing `docs/releases/v0.15.2.beta.md` with concise **Added / Changed / Fixed** notes.

### Changed
- Republished the v0.15 Daily Flow milestone under a clean installable beta version after the `0.15.0`/`0.15.1` release-tag attempts could not publish a matching APK.
- Kept the Daily Flow feature set unchanged: Today timeline interactions, two-way Calendar sync, recurrence polish, Upcoming filters, reminder reliability, navigation polish and the two-line Focus Glyph timer.

### Fixed
- Fixed tagged release identity by bumping the embedded beta APK to **versionCode 1502** and **versionName `0.15.2.beta`**, matching tag `v0.15.2.beta`.

## 0.15.0.beta — Daily Flow

### Added
- Added **two-way Android Calendar reconciliation** for Dayline-mapped events: provider title, date/time, recurrence, exclusions and calendar moves now flow back into Dayline, while provider deletion removes the mapped local row.
- Added Upcoming **Today / Tomorrow / 7 days / All** windows plus a dedicated **Focus** filter.
- Added a required per-beta release-note file so every future in-app update shows concise **Added / Changed / Fixed** notes instead of autogenerated GitHub noise.

### Changed
- Reworked Today drag/resize interaction so move gestures live on the event body and the bottom resize handle is an independent gesture target.
- Today now previews the changing end time and duration while resizing, uses a clearer resize handle, and has calmer spacing/current-time styling.
- Recurring edits now default to **This occurrence** and use clearer **This + following** / **Entire series** choices; series splitting keeps past/future exclusions on the correct segment.
- Upcoming rows now open the exact occurrence while task completion remains a separate control.
- Navigation selection uses fixed geometry so selecting a destination does not shift the row.
- Focus Glyph time announcements now use a large **two-line timer**: minutes on top, seconds underneath.

### Fixed
- Fixed the Today bug where holding/dragging the bottom of an event could move its start time instead of changing the end time.
- Fixed reminder cleanup and exact-alarm fallback so revoked/changed exact-alarm permission does not break the reminder resync path.
- Added reminder/Now Activity rescheduling after reboot, app replacement, manual clock changes, timezone changes and date changes.
- Kept the v0.14.9 Glyph reconnect/watchdog/heartbeat reliability fixes and applied them unchanged to this milestone.
- Bumped beta versionCode to **1500** and beta versionName to `0.15.0.beta`.

## 0.14.9.beta — Glyph freeze recovery

- Fixed a stale Nothing Glyph Matrix service connection that could leave the hardware frozen on a timer or eye frame.
- Added automatic reconnect after service disconnect or frame-send failure.
- Added render-loop exception recovery so one bad tick cannot permanently stop eye animation.
- Added a lightweight stable-frame heartbeat so the current face is refreshed if the hardware silently drops a frame.
- Bumped beta versionCode to **1409** and beta versionName to `0.14.9.beta`.

## 0.14.8.beta — Settings cleanup

- Removed the **Widgets** section from app Settings so widget font, emoji and behavior stay only in each widget's own configuration screen.
- Increased the main Settings title and section-heading hierarchy so section titles are easier to distinguish from individual options.
- Simplified the main Glyph section to a single Dayline Glyph entry instead of showing hardware and explanatory copy inline.
- Rebuilt the Glyph settings sheet into compact **Glyph**, **Look**, **Focus**, **Night** and **Test expressions** sections.
- Reduced the Glyph preview footprint and removed long explanatory text that made the sheet feel crowded.
- Simplified Glyph option labels and kept only concise status/help text where it is useful.
- Kept the v0.14.7 Focus checkpoint behavior unchanged: 30-second time announcements at phase start, every five-minute remaining checkpoint and 1:00 remaining.
- Cleaned Beta Updates and About by removing redundant copy and combining build code + commit information.
- Bumped beta versionCode to **1408** and beta versionName to `0.14.8.beta`.

## 0.14.7.beta — Focus time announcements

- Removed the persistent Focus timer layout from the Glyph Matrix; Focus and Rest now keep the normal large expressive eyes most of the time.
- Added temporary **30-second `MM:SS` announcements** that replace the eyes completely instead of mixing timing UI with the face.
- Added clean timing transitions: `eyes → CENTER → time → CENTER → eyes`.
- Implemented Option B checkpoint timing for every Focus/Rest phase: announce the **phase start**, then every **5-minute remaining checkpoint**, then **1:00 remaining**.
- 25/5 Focus now announces 25:00, 20:00, 15:00, 10:00, 05:00 and 01:00; Rest announces 05:00 and 01:00.
- 50/10 and custom Focus cycles derive the same checkpoints automatically.
- The 30-second announcement is a live countdown, so `20:00` continues toward `19:31` before the eyes return.
- Paused sessions keep the remaining time frozen while an announcement is visible.
- Normal expression animation remains unchanged outside announcement windows, including the existing `CENTER → expression → CENTER` contract.
- Bumped beta versionCode to **1407** and beta versionName to `0.14.7.beta`.

## 0.14.6.beta — Focus timer Glyph

- Replaced the Focus progress ring with a dedicated **top eyes + bottom `MM:SS` timer** layout on the 13×13 Glyph Matrix.
- Kept normal idle mode's large expressive eyes unchanged.
- Added a separate compact Focus eye renderer so animations stay in the top rows while the timer owns rows 8–12.
- Left the middle rows intentionally empty so Focus timing never collides visually with the face.
- Reused the same `CENTER → expression → CENTER → next expression` animation state machine during Focus and Rest.
- Made Focus Look Left/Look Right shift the entire compact eye pair left/right, matching the behavior of normal idle eyes.
- Kept Blink, Wink, Happy, Hearts, Squint and rare Sleepy available above the timer.
- Added a compact 3×5 numeric font that fits `MM:SS` exactly across all 13 matrix columns.
- Focus, Rest and paused sessions now show their actual remaining phase time directly; 25/5, 50/10 and custom cycles are supported.
- Kept duplicate-frame suppression so the once-per-second countdown does not cause unnecessary extra frame traffic.
- Bumped beta versionCode to **1406** and beta versionName to `0.14.6.beta`.

## 0.14.5.beta — Updater + Glyph preview fix

- Fixed beta update discovery so a GitHub release must be newer by both semantic version and Android `versionCode` before Dayline offers it.
- Added an early same-code/older-build guard before downloading an APK, with a clearer error message.
- Added a tagged-release workflow verification step that checks the signed APK's embedded `versionName` and `versionCode` against the Git tag before publishing.
- Cleaned generated GitHub release notes so raw changelog URLs are not dumped into the in-app release sheet.
- Rebuilt the Glyph Settings preview as a single circular surface; unlit cells no longer form a visible square inside the circle.
- Made every Settings preview expression animate as `CENTER → expression → CENTER`, matching the live Glyph contract.
- Increased live Center recovery from ~500 ms to ~700 ms so transitions are visibly separated.
- Bumped beta versionCode to **1405** and beta versionName to `0.14.5.beta`.

## 0.14.4.beta — Centered Glyph transitions

- Made **every non-center Glyph animation** transition through Center before another animation can begin: `CENTER → animation → CENTER → next animation`.
- Applied the same Center recovery rule to Blink so expressions and blinks never visually blend together.
- Added a dedicated ~500 ms Center recovery beat after every expression, not only left/right glances.
- Delayed any due blink or motion until after the Center recovery window so two animations cannot start on the same renderer tick.
- Bumped beta versionCode to **1404** and beta versionName to `0.14.4.beta`.

## 0.14.3.beta — Glyph polish

- Removed Curious, Playful, Surprised, Side-eye, Excited and Rolling from the live eye loop and Settings preview.
- Rebalanced idle behavior around Center, left/right glances, Happy, Wink, Hearts, Squint and rare Sleepy expressions.
- Added a dedicated Center recovery after left/right glances.
- Reworked Hearts into smaller, cleaner heart-eye patterns.
- Rebuilt Focus progress as a circular perimeter around the face with a faint full outline and brighter completed pixels.
- Focus advances clockwise; break advances in reverse while the eyes keep animating.
- Mapped Dayline's 0–100% brightness control to the higher raw `IntArray` intensity range demonstrated by Nothing's official Glyph Matrix example project.
- Kept the Settings brightness UI on a normal percentage scale while allowing raw Matrix output up to 2047 internally.
- Kept duplicate-frame suppression to reduce visible Glyph twitching/flicker.
- Bumped beta versionCode to **1403** and beta versionName to `0.14.3.beta`.

## 0.14.2.beta — Eyes + Focus redesign

- Removed automatic calendar/app-state takeovers from the live Glyph experience.
- Kept expressive eyes active continuously and made Focus Mode the only automatic Dayline overlay.
- Added Focus progress for 25/5, 50/10 and custom focus cycles while retaining normal eye animation.
- Increased blink frequency and substantially increased Happy frequency while making Sleepy rare.
- Added persistent Glyph brightness control to Settings.
- Simplified Glyph settings around enable/hardware, look & feel, Focus, night behavior and expression previews.
- Added frame-change suppression so identical frames are not resent unnecessarily.
- Bumped beta versionCode to **1402** and beta versionName to `0.14.2.beta`.

## 0.14.1.beta — Glyph readability pass

- Enlarged the Phone (4a) Pro eyes to a bold 5×5 rounded dot-eye shape.
- Corrected left/right eye movement with the larger eyes.
- Reworked Blink timing so the closed frame remains visible on hardware.
- Simplified weak/crowded app-state symbols into larger centered 13×13 patterns.
- Improved Sleepy and the main expression patterns for better small-matrix readability.
- Bumped beta versionCode to **1401** and beta versionName to `0.14.1.beta`.

## 0.14.0.beta — Dayline Glyph beta

- Added a Phone (4a) Pro 13×13 Glyph Matrix integration for GitHub beta builds.
- Added Off / Eyes only / Eyes + app states modes and persistent Glyph preferences.
- Added solid eye expressions with corrected left/right direction and fast center → blink → center animation.
- Added natural blink/glance behavior with Rare / Normal / Frequent glance cadence.
- Added brief app-state signals for upcoming events, reminders, focus/rest, task completion, conflicts, free blocks/day open, event start/end, moved items, sync status and go/leave cues.
- Added priority/expiry queueing so important Dayline states interrupt the eyes without taking over permanently.
- Added subtle/active focus behavior, optional rest animation, quiet hours, night dimming and reduced motion.
- Added a live in-app 13×13 preview plus hardware test controls.
- Added a beta-only AOD Glyph Toy service and shortcut to Nothing's Glyph Toys manager.
- Kept the proprietary Nothing SDK out of the repository; GitHub beta CI downloads it from Nothing's official developer kit at build time.
- Kept the Play flavor free of the Glyph Matrix SDK pending commercial licensing.
- Added compatibility fallback for SDK builds that document Phone (4a) Pro but do not yet expose `Glyph.DEVICE_25111p`.
- Bumped Android versionCode to 1400 and beta versionName to `0.14.0.beta`.

## 0.13.1.beta — Release workflow hotfix

- Fixed GitHub beta-release signature verification: the workflow now calls the `apksigner` binary from Android Build Tools 36.0.0 directly instead of assuming it is on the shell `PATH`.
- Added the same explicit APK signature verification to the Play release workflow.
- Bumped Android versionCode to 1301 so this hotfix can be installed over 0.13.0/0.12.8 beta builds.

## 0.13.0.beta — Update & reliability beta

- Fixed the beta/play debug compile gate after CI exposed two integration regressions: the scheduled beta checker now calls its suspend API from an IO coroutine, and Settings again receives all widget preference values/callbacks.
- Rebuilt the GitHub beta updater around the public Releases list so prereleases are detected correctly.
- Added update states, release notes sheet, verified APK download/install, last-checked state and friendly network errors.
- Added optional once-daily beta checks with a low-impact AlarmManager schedule.
- Added build/channel/commit identity in Settings while preserving the beta/play flavor split.
- Added a keystore-alias preflight and APK signature verification to the tagged beta workflow.
- Added calendar sync health and per-calendar SYNCED / HIDDEN / READ ONLY state.
- Refined Now notifications with minute-level text refresh and compact focus-session dots while keeping the system chronometer removed.
- Expanded undo to Task → Event conversion in addition to move, resize, schedule and delete.
- Made conflict markers tappable and added a compact overlap explanation sheet.
- Expanded Search with Today/Tomorrow/unfinished/focus/task/event/month commands and exact-occurrence navigation.
- Polished Today with a visible date marker, larger resize handle, exact drag/resize previews, haptic snaps and return-to-now behavior.

## 0.12.8.beta — Beta version alignment

- Aligned the app, README, validator, docs and issue template on `v0.12.8.beta`.
- Beta flavor reports `0.12.8.beta`; Play flavor reports `0.12.8`.
- Bumped Android `versionCode` to 33 so the beta updater recognizes newer builds.
- GitHub Actions accepts the `v*.beta*` tag convention while retaining compatibility with older `v*-beta*` tags.
- Beta updater reads GitHub Releases, downloads the beta APK, verifies SHA-256/package/version and hands installation to Android.
- Stable Play flavor has no INTERNET or REQUEST_INSTALL_PACKAGES permission.
- GitHub Actions signs beta releases with a dedicated persistent keystore and publishes APK + checksum as a prerelease.
- Play workflow explicitly builds the `playRelease` APK/AAB.

## 0.12.0 — Play beta

- Added per-calendar controls and Space-to-calendar routing.
- Added recurring edit scopes and provider exclusions for single-occurrence edits.
- Added timeline move/resize/tap-to-create/task scheduling interactions.
- Expanded focus cycles to 25/5, 50/10 and custom with ongoing controls/statistics.
- Added event progress, Today summary, overlap warnings and buffers.
- Added templates and richer task scheduling/priority/subtask flows.
- Added undo, search, JSON backup/restore and ICS import/export.
- Added per-widget configuration and current/focus/rest widget states.
- Added onboarding and refined haptics.
- Added MIT license, contribution/security/privacy documentation and Play-ready signed AAB workflow.

## 0.11.1

- Compile repair for Today ribbon and current-time line.
