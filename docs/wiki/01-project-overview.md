# 1. Project overview

## What UnityHub is

UnityHub helps a church worship team coordinate the people, songs, and service plans involved in weekly worship. The Android app brings together team membership, song charts, service planning, rehearsals, team communication, shared resources, and notifications.

The app is designed for a small-to-medium team, but its data model and organization-scoped access patterns support multiple organizations.

## Product areas

- **Workspace and membership:** create an organization, find an organization, request access, and manage members.
- **Songs:** searchable shared song library, ChordPro charts, favorites, import/export, transpose, and offline chart reading.
- **Services and setlists:** service calendar/list, ordered service items, reusable templates, run sheet, and assignment responses.
- **Rehearsals:** scheduling, invitations, availability, reminders, and attendance.
- **Team:** member directory, ministry positions, member profiles, and administrative actions.
- **Communication:** organization-wide, direct, and group chat with message interactions and attachments.
- **Shared files:** organization library for documents, charts, media, and other reference material.
- **Notifications:** in-app notification center and Android push notifications.
- **Account and updates:** profile settings, theme and notification preferences, app version, and managed APK update flow.

## Navigation model

The primary navigation has four destinations: **Home, Songs, Services, and Profile**. The prominent center action is contextual: it opens Add Song on other destinations and Create Setlist while Songs is selected. Notifications are available from the top app bar. Community provides access to Team, Team Chat, Shared Files, and related areas.

Treat navigation as a user-facing contract. Before changing destinations or back behavior, review `UnityHubApp.kt`, `AppBackNavigationRules.kt`, and the regression checklist in the UI component inventory.

## Access roles

The current authorization model includes organization membership roles and feature-specific capabilities. Do not assume every role label in product discussions maps directly to a database enum. Inspect the current membership model, repository authorization checks, and Supabase policies before implementing or documenting a role change.

The organization owner has additional protection and ownership-transfer behavior. Administrators can manage eligible members, but the database remains the final authorization boundary.

## Product principles

1. Worship workflows should remain quick and predictable on a phone.
2. Preserve existing data and feature behavior when refining the UI.
3. Offline access is explicitly scoped and read-only except for supported member response queues.
4. Organization data must never leak across workspace boundaries.
5. Accessible labels, touch targets, and non-color status cues are part of feature completion.
6. Do not expose internal sync machinery unless the user needs it to understand an action or recover from a problem.

## Explicit non-goals

- The Android client must not contain a Supabase service-role key.
- The client must not bypass database authorization by relying on hidden UI controls.
- An APK update must not silently install itself; Android retains the installation approval step.
- Offline snapshots do not grant permission to edit arbitrary server records.
