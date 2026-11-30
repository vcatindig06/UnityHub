# 4. Feature guide

This page is a functional map, not a replacement for the detailed feature documents in `docs/`.

## Authentication and workspace

The app supports email/password registration, sign-in, sign-out, organization creation, directory search, join requests, and administrator approval. Password recovery returns through the configured app deep link.

The organization creator is protected as owner. Ownership transfer is implemented through a database function so promotion, owner metadata, and previous-owner role change happen atomically.

## Home

Home summarizes upcoming assignments and the next rehearsal. Members can respond to eligible upcoming assignments. Home supports pull-to-refresh. The dedicated dashboard sync status presentation has been hidden by the current product direction, but offline synchronization remains active behind the scenes.

## Songs and ChordPro

The song library supports search, sorting, favorites, editor-limited song management, chart reading, import/export, semitone transpose, text sizing, and auto-scroll. ChordPro is the stored chart format.

Saved chart parsing is bounded for device safety: display parsing is limited to 12,000 rows and 8,192 characters per row. A shortened display must not modify the stored source.

Song editing and favorite access have separate authorization expectations. Check both UI affordances and backend RLS when changing access.

## Services, setlists, and templates

Service planning supports calendar/list views, search, status filtering, editing eligible service metadata, ordered items, copying an existing setlist, templates, and a run sheet. The run sheet can include item durations, notes, transition cues, and scripture references. Estimated finish time is shown only when required timing data is complete.

The central action becomes Create Setlist when Songs is selected. Setlist creation opens a draft editor so songs can be selected from the existing library.

## Rehearsals

Leaders schedule rehearsals and invite members. Invitees respond Available or Can't attend. Leaders review responses, record attendance, and complete rehearsals. Local reminders and device-calendar handoff are supported. Offline availability responses are supported only for previously synchronized rehearsal invitations.

See [Rehearsal Management](../REHEARSALS.md).

## Team and profiles

The Team area contains member directory and ministry position management. Member profiles expose organization role, membership date, positions, and scoped participation history. Private contact details and private response notes are not part of the member profile summary.

See [Member Profiles](../MEMBER_PROFILES.md) and [Ministry Position Management](../MINISTRY_POSITIONS.md).

## Team Chat

The chat system supports Everyone, direct, and group conversations. Current documented interactions include reactions, reply gestures, editing, soft deletion, pinning, attachments, and voice notes. Conversation membership and read state are scoped to the conversation.

Messages use paginated history and realtime updates. Do not fetch an entire conversation history for every refresh. Preserve scroll position and avoid duplicate messages when merging realtime events with page results.

## Shared files

Shared Files is an organization library, separate from chat attachments. It supports categories, search, sorting, previews for selected formats, signed access to private files, and file management actions. Upload size and accepted formats are enforced by the feature implementation and must be checked before changing.

See feature-specific implementation and Supabase storage policies before modifying upload paths.

## Notifications

The notification center supports All/Unread views and individual or bulk mark-as-read actions. Realtime events and unread counts are recipient-scoped. Push notifications are delivered through the server-side pipeline.

## Live Stage

Live Stage displays a service setlist with large lyrics, optional chord rows, semitone transpose, adjustable text size, optional auto-scroll, and previous/next item navigation. It keeps the screen awake while active and restores system UI when closed. Cached service data can be read in offline mode.

## Account and in-app updates

The Account screen manages display name, workspace role display, notification preferences, and app update preferences. The update service validates downloaded APK integrity and package/signature/version identity. Android still requires user approval to install.

See [In-app Updates](../APP_UPDATES.md).
