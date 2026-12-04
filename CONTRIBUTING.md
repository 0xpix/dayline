# Contributing to Dayline

Dayline is an open-source Android calendar/planner. Small, focused pull requests are preferred.

## Branch and release policy

- `dev`: all development and testing. Pushes publish signed GitHub beta APKs only after CI passes and the beta version changes.
- `main`: reviewed, tested deployment baseline. Promote `dev` to `main` through a pull request; no routine beta publishing from main. The Play release workflow is manually triggered on main only, and the privacy site deploys from main.
- Use two permanent branches. Do not retain obsolete feature/release branches. Preserve published release tags and history.
- Use SemVer: patch for fixes, minor for features or substantial redesigns, major for breaking/stable milestones. For beta releases use `vMAJOR.MINOR.PATCH.beta`. Explicitly choose the bump; do not default all changes to patch.
- Keep beta and Play signing keys, application IDs and versions independent. Promote without rewriting history or changing signing keys.

## Development

Requirements:
- JDK 17
- Gradle 9.4.1
- Android SDK API 37 / Build Tools 36.0.0

Build a debug APK:

```bash
gradle :app:assembleDebug --no-daemon
```

Before opening a pull request:
1. Keep the UI minimal and accessible in both light and dark mode.
2. Do not add analytics, advertising, tracking, or network dependencies without discussion.
3. Do not commit signing keys, credentials, generated APKs/AABs, or `local.properties`.
4. Test calendar permission denial as well as granted access.
5. Mention any data-format or calendar-provider migration in the pull request.

## Design principles

- Today first.
- Every decorative mark should communicate something.
- Prefer Android platform behavior over custom infrastructure.
- Keep personal calendar/task data on-device unless a future sync feature is explicitly opt-in.
