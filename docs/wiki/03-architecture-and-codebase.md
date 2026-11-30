# 3. Architecture and codebase

## Architecture snapshot

UnityHub is a Kotlin Android application using Jetpack Compose and Material 3. The current codebase is organized primarily by application responsibility: data/repositories, local cache, synchronization, domain rules/parsing, push handling, and UI screens/components.

The project has an **MVVM and layered-separation direction**, but do not describe every feature as a fully separated Clean Architecture implementation. Several workflows currently coordinate repository calls and screen state directly. New work should improve boundaries incrementally without broad, risky rewrites.

## Source map

| Path | Responsibility |
|---|---|
| `app/src/main/java/com/unityhub/app/MainActivity.kt` | Android entry point and activity-level setup |
| `ui/UnityHubApp.kt` | App navigation, authenticated workspace flow, and screen routing |
| `ui/` | Compose screens and presentation-specific rules |
| `ui/components/` | Shared UI components and brand assets |
| `ui/theme/` | Material 3 theme, color system, and theme configuration |
| `data/` | Supabase client, repositories, data access, and feature rules |
| `data/cache/` | Room entities, DAOs, and local cache database |
| `domain/chordpro/` | ChordPro parsing logic |
| `sync/` | WorkManager workers, scheduling, sync scope, and update/reminder work |
| `push/` | Firebase configuration, messaging service, and notification channels |
| `supabase/migrations/` | Ordered database, policy, grant, trigger, and function changes |
| `docs/` | Feature specifications, design references, and this wiki |
| `.github/workflows/` | CI build and release automation |

## Repository patterns

### Repositories

Feature repositories encapsulate backend interactions and expose operations used by the UI. Examples include song, service plan, rehearsal, organization, notifications, team management, chat, and shared file repositories.

Before adding a new repository:
- Search for an existing repository with overlapping responsibility.
- Keep organization and signed-in-user scope explicit.
- Return meaningful failures; do not silently convert authorization failures into empty data.
- Avoid making network calls on the main thread.

### Rules and pure logic

Files named `*Rules.kt` generally isolate validation, filtering, calendar calculations, copy behavior, sync scope, or presentation decisions from Compose. Prefer pure functions for logic that can be tested without Android or Supabase.

### Compose screens

Screens own layout and user interaction. Reuse shared components from `ui/components/UnityHubComponents.kt` rather than re-creating card, row, feedback, and field styles. Preserve loading, empty, error, disabled, and success states.

### Local persistence and background work

Room stores supported offline snapshots and pending member response records. WorkManager coordinates network-constrained refresh and submission. The worker must validate the saved account/workspace scope before reading or writing user-specific data.

## Dependency direction

Preferred direction for new code:

```text
Compose UI
   ↓
Screen state / presentation rules
   ↓
Feature repository
   ↓
Supabase client or Room DAO
   ↓
Supabase PostgreSQL / Storage / Realtime
```

Background workers may call repositories and cache abstractions, but must not depend on Compose screens. Pure domain rules should not depend on Android UI classes.

This is a target for incremental improvement, not a claim that every existing file already follows this exact graph.

## Naming and organization

- Use descriptive feature-oriented names: `SongRepository`, `ServicePlanRules`, `RehearsalManagementScreen`.
- Keep shared design primitives in `ui/components`; avoid feature-specific one-off components becoming global without a clear reuse case.
- Keep database migrations timestamp-prefixed and append-only.
- Add tests beside the corresponding existing test package and mirror production package structure where practical.
