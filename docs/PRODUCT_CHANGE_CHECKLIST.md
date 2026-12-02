# UnityHub Product Change Checklist

> Canonical backlog for the product changes requested on 2026-12-01. Keep this file updated across milestones and PRs. Check an item only after implementation, automated validation, and any required database/security verification are complete. Physical-device checks remain open until performed on a real device.

## Status key

- [ ] Not started
- [~] In progress / implemented but awaiting validation
- [x] Complete and validated
- [!] Blocked or needs a decision

## Product-wide implementation rules

- [~] Preserve existing organization scoping, Supabase Row Level Security (RLS), role enforcement, offline caches, queued responses, notification delivery, deep links, and Android back behavior. These patterns and authorization regression tests exist; full role-by-role end-to-end journeys remain open.
- [~] Reuse UnityHub's UI/UX component library, butter-cream / forest-green / terracotta / muted-gold theme, Material 3 typography, spacing, shapes, and light/dark palettes. The shared components/theme are established and used across the app; the full component inventory is not yet implemented consistently.
- [~] Prefer task-focused screens over decorative cards, unnecessary helper copy, emoji, or duplicated actions. The main screens follow this direction; a full app-wide UX review remains.
- [~] Add loading, empty, error, success, offline, permission-denied, and retry states appropriate to each workflow. Shared loading/empty/feedback components and per-feature handling exist; coverage is not yet uniform.
- [~] Make status understandable by text and shape/icon as well as color; keep touch targets at least 48 dp wherever practical. Calendar descriptions and 48 dp rehearsal action tests exist; a complete screen audit remains.
- [~] Support screen readers, 1.3x–2.0x font scale, compact phones, keyboard/IME, system back, and state restoration. App-level font scaling now supports 1.0x–2.0x without reducing a larger Android system scale; the full cross-screen accessibility audit remains. PR #76 validation pending.
- [~] Add unit tests for domain rules, repository/data-boundary rules, Compose UI tests, and RLS/SQL verification. Broad coverage exists for songs, setlists, services, rehearsals, Community privacy and navigation; new Events/Availability interactions still need dedicated UI tests.
- [x] Do not ship mock church, member, availability, calendar, or event data as if it were real. Production views load organization-scoped data and use explicit empty/offline states.
- [x] Keep this checklist as the canonical product scope; record implementation PRs, migrations, and validation evidence in the milestone notes.

---

## 1. Community — My Church

### Entry points and visibility
- [~] Add **My Church** as a Community destination without consuming a core bottom-navigation slot. Added in PR #76; branch validation pending.
- [~] Show a concise church summary on Home: church name, short description, next service day/time, and one primary open-details action. The card now shows the workspace name and only configured description/service fields; PR #76 validation pending.
- [x] Keep the Home summary compact and hide fields that are not configured; do not show placeholder values. Configured church fields are conditionally rendered; PR #76 adds the organization name.
- [x] Allow members to view church details while restricting edits to authorized church administrators/leaders.

### Church profile and details
- [~] Church name, logo/cover image, concise bio, full description, denomination/tradition (optional), and founding year (optional). The existing organization name and church bio/vision/mission fields are reused; logo/cover, denomination and founding year are not implemented.
- [~] Address, city/region, map link, primary phone, email, website, and social links. My Church now exposes the saved address as a Google Maps search and configured Website/Facebook/Instagram/YouTube URLs as validated external actions; profile image/contact-person workflows remain incomplete.
- [~] Primary service schedule with day, start/end time, timezone, venue, and service type; support multiple service schedules. Multiple active schedules with day/time/timezone/venue are implemented; service type is not modeled.
- [ ] Contact persons with name, role, and contact method; expose private contacts only to permitted roles. A dedicated contact-person directory is not implemented.
- [~] Church vision/mission, pastoral/team leadership, ministry groups, and membership guidelines where configured. Vision/mission and the existing member/ministry directory are available; dedicated leadership, ministry-group pages and membership guidelines are not.
- [~] Link church events, upcoming services, announcements, members, and shared resources from one details screen. Services, announcements and members are linked; Events and shared files are not integrated on this screen.
- [~] Add edit/create form validation, image/file limits, preview, upload progress, retry, and destructive confirmation. Profile text validation and role-gated editing exist; profile image upload/preview/progress is missing.
- [x] Preserve compatibility with existing organization records; use the existing organization as the church/workspace identity unless a verified product requirement proves otherwise.

### Members and announcements
- [x] Show an organization-scoped member directory with search and ministry/role filters. Team Management already scopes members by organization and supports search, team-role filters and ministry sorting/filters.
- [x] Display member name, avatar when available, ministry positions, and app role according to existing visibility rules.
- [x] Link to existing member profiles; do not duplicate profile data.
- [~] Add church announcements with title, body, author, audience, publish time, expiry, pinned status, and optional attachment. Published title/body/audience/pinned/timing fields are represented; author display, expiry and attachments need completion.
- [~] Provide draft/published/archived states and read/unread state where useful. The client currently displays published announcements; authoring, archive and read-state workflows are missing.
- [ ] Notify only the intended organization/audience through the existing in-app/push notification pipeline. Announcement-targeted notification delivery is not wired.
- [~] Keep announcement authoring and moderation behind server-enforced roles. Read access is scoped; an announcement authoring/moderation flow and its full role policy still need implementation.

---

## 2. Community — My Availability

### Availability calendar
- [~] Add **My Availability** as a Community destination. Added in PR #76; branch validation pending.
- [~] Provide month, week, and agenda/list views with previous/next/today controls. Month, week and agenda modes are implemented with adjacent-month query coverage; PR #76 validation pending.
- [x] Show the signed-in member's availability and other organization members' availability according to privacy settings and role permissions. The client relies on organization-scoped repository access and server RLS visibility.
- [~] Use distinct, accessible states: Available, Busy, Unavailable, Tentative, and Not set. Shared state chips include all five labels; the visible calendar legend currently lists the four saved states.
- [~] Support all-day and time-range blocks with timezone-aware display. Recurring weekly patterns and one-off exceptions are not implemented.
- [ ] Support conflicts/overlaps with service assignments, rehearsals, church events, personal busy blocks, and leave requests.
- [~] Let a user create, edit, and remove their own availability blocks; do not permit users to alter another member's private blocks. Creation and owner-scoped deletion are implemented; editing an existing block is not.
- [~] Add filters for ministry, member, availability state, and date range; show a clear legend and no-results state. Date navigation, a four-state legend and no-results state exist; member/ministry/state filters are missing.
- [x] Allow a user to choose visibility: private to self/leaders, visible to leaders, or visible to organization members; enforce visibility in RLS, not only in Compose.
- [x] Respect offline read snapshots and clearly indicate when calendar data is stale or not synced.
- [x] Query availability blocks by interval overlap, including blocks that began before the visible month and continue into it.
- [x] Render multi-day blocks on every local calendar day they overlap; treat end timestamps as exclusive so midnight boundaries do not create an extra day.
- [x] Use distinct daily labels for a block's start, continuation, and end days rather than repeating the original start time on every date.
- [x] Validate Community date ranges as actual instants rather than lexicographically comparing timestamp strings with different offsets.

### Leave / absence request form
- [~] Build a comprehensive leave request form with leave type, start date, end date, full-day/partial-day, start/end time when partial, and timezone. Full-day/partial-day and timezone-aware time ranges are implemented; attachments, affected commitments and history actions remain. PR #76 validation pending.
- [~] Require a concise reason/excuse and support optional notes. Emergency contact and attachment fields are not implemented.
- [ ] Allow the member to identify affected services, rehearsals, or assigned ministry roles. Affected commitments are not resolved or selectable in the leave form.
- [~] Include handoff/coverage suggestion and optional replacement recommendation. A free-text handoff note exists; suggested replacements are not available.
- [ ] Show an impact summary before submission: affected commitments, dates, and response/coverage status. No pre-submission assignment impact summary is available.
- [~] Provide Submit and leader review actions plus a request-status list. Save draft, requester edit, withdraw/cancel and a dedicated history timeline remain incomplete.
- [~] Support Pending, Approved, Declined and Cancelled review states with reviewer metadata; Withdrawn is not implemented for requester-initiated cancellation.
- [ ] Notify the member and permitted leaders when the request is submitted or decided. Leave-specific notifications are not wired.
- [~] Preserve leave form data on validation/network errors and validate date/time intervals. Server-side duplicate/conflict detection remains unimplemented.
- [~] Leader review is role-gated and leave writes require an online connection; requester cancellation and edit-after-submit rules remain to be defined.
- [x] Never automatically decline service assignments or remove a member from a rehearsal without an explicit, authorized workflow.

### Availability insights
- [ ] Show availability totals and response coverage for a selected period. A selected-period summary is not exposed on My Availability.
- [ ] Help leaders identify unfilled roles and conflicts without exposing private reasons. Role gaps and availability conflicts are not summarized in this screen.
- [x] Keep private leave reasons visible only to the member and authorized reviewers.

---

## 3. Community — Events

### Event discovery and lifecycle
- [~] Add **Events** as a Community destination. Added in PR #76; branch validation pending.
- [~] Provide Upcoming, Past, Draft, and Cancelled filters with search, date range, and category filters. Status, search, category and date-range filters are implemented; PR #76 validation pending.
- [ ] Add month calendar and agenda/list views; keep list as the default entry view. Events currently use a list view with status, search, category and date-range filters.
- [~] Event title, summary, full description, category, start/end date/time, timezone, venue/address, online meeting URL and audience are represented; banner, map action, organizer display and capacity are missing.
- [~] Going, Maybe and Not going responses are supported; Not responded is represented by the absence of an RSVP rather than a first-class state.
- [ ] Show attendee list/count according to event visibility; include waitlist/capacity behavior if capacity is enabled. Attendee summaries and waitlists are not implemented.
- [ ] Add reminders and in-app/push notification deep links. Event reminders/deep-linked notifications are not wired.
- [~] Draft creation, publishing/cancellation and role-aware visibility exist; editing event details and a complete archive workflow remain.
- [ ] Support recurring events only after recurrence editing/deletion semantics are defined. Recurrence is intentionally not enabled before those semantics exist.
- [ ] Link events to relevant church announcements, service plans, rehearsals, ministries, and shared files where useful. Cross-module event links are not implemented.
- [ ] Support optional attendance/check-in for events with organizer-authorized records. Event attendance/check-in is not implemented.
- [x] Define who may see private, ministry-only, or organization-wide events and enforce this on the backend.
- [~] Include loading, empty, error, offline/cached and RSVP feedback states; dedicated permission-denied and cancelled-event presentation still needs end-to-end verification.

---

## 4. App launch and splash

- [x] Use AndroidX SplashScreen compat API for a consistent launch on Android 8.0+ and Android 12+.
- [x] Use a branded UnityHub animated vector icon in the forest-green / cream visual system.
- [x] Keep the launch animation short, purposeful, and non-blocking; do not add arbitrary delay to app startup.
- [~] In-app Compose loading/session states exist; a consistent animated transition with verified progress semantics and reduced-motion behavior remains.
- [~] Auth, password recovery, session restoration, push deep-link routing and offline handling are implemented; full integrated startup journeys still need device QA.
- [ ] Validate on Android 8, Android 12+, light/dark appearance, and cold/warm start.

---

## 5. Songs

### ChordPro chart layout
- [x] Fix congested Intro chord rows where chord positions overlap or are adjacent, ensuring a readable minimum gap without breaking lyric alignment for normal chord rows.
- [x] Preserve original ChordPro text, chord positions, transposition, bounded parsing, section handling, and offline chart rendering.
- [x] Add regression tests for overlapping Intro chord positions, slash chords, adjacent chords, long rows, and normal aligned rows.

### Practice Mode
- [~] Practice Mode opens as a full-screen Dialog with no platform width limit; it is not yet a dedicated navigation destination.
- [x] Retain song context and show the same song's title, artist, chords/lyrics, performance settings, section navigation, BPM, and reference song controls.
- [~] Closing full-screen Practice Mode returns to the retained chart composition; a dedicated restoration test for all transpose/text-size/scroll state is still needed.
- [x] Add a real-time metronome that ticks at the selected BPM while the mode is playing.
- [~] Tap tempo, start/stop and beat pulse are implemented with a 4/4 downbeat accent; configurable time signatures/accent patterns remain.
- [~] Ticks are scheduled against SystemClock.elapsedRealtimeNanos and stop on lifecycle backgrounding/tempo changes; platform audio-focus handling remains.
- [ ] Make metronome volume/tone configurable or muted; honor silent/vibration options where supported. The current ToneGenerator level/tone are fixed.
- [x] Keep reference audio playback, seeking, A/B loop, and YouTube reference controls visible within Practice Mode.
- [~] YouTube host validation, embed configuration and external-open fallback exist; error 152-4 still requires physical-device verification.
- [x] Never display a fake player success state when the official embed cannot play; explain the fallback without losing the reference URL.
- [~] Unit tests cover tempo bounds, beat interval calculations, tap-tempo smoothing and YouTube URL validation; a lifecycle integration test remains.

### PDF printing
- [x] Change Export PDF to open Android's native print flow and print preview first.
- [x] Let users choose print destination, printer, page range, and Save as PDF from the system UI.
- [x] Preserve chart metadata, chords, lyrics, page breaks, readability, and current transposition when printing.
- [x] Handle printer unavailable, print cancellation, and document generation errors without silently opening a save-file picker.

### Song bookmarks
- [x] Replace visible Favorites/star language and star controls with a **Bookmark** icon and Bookmarks filter.
- [x] Retain each member's existing saved-song records and organization/user scoping; no destructive data migration solely for a display rename.
- [x] Add accessible selected/unselected semantics and clear success/failure feedback.

---

## 6. Setlists

### Library filters and actions
- [~] All, Bookmarked and 5+/10+ song-count filters exist; Recently updated is a sort option rather than a separate filter.
- [x] Remove the With cover / No cover and other cover-presence filters.
- [x] Keep setlist search and meaningful sorting (recently updated, name, song count).
- [x] Move Add/Change cover, Edit, Delete, and Duplicate actions to the setlist library card/row.
- [~] Library actions have accessible content descriptions and standard IconButton touch targets; visible text labels/tooltips are not consistently shown.
- [x] Keep destructive delete behind a confirmation dialog.
- [~] Library-level management is available; arrangement notes and some setlist editing actions remain in the detail view.

### Reordering interaction
- [x] Remove the separate move/drag icon from the left of song name and order number.
- [x] Make the complete song row/bubble the long-press drag target while keeping song open and trailing actions independently usable.
- [x] Provide clear dragged scale/elevation and row-placement animation without continuous hover motion.
- [ ] Add semantic reorder actions for TalkBack/keyboard users. Drag gestures are implemented, but explicit TalkBack/keyboard reorder actions are absent.
- [x] Keep stable lazy-list keys, save order only after a valid move, and restore the previous order if persistence fails.
- [~] Long-press drag and row click/trailing actions coexist in Compose; physical gesture-conflict verification remains open.

---

## 7. Services and rehearsals

- [x] Make **List** the default view for Services and Rehearsals; keep Month/Week available as alternate views.
- [x] In month and week calendars, distinguish Draft, Published/Scheduled, Completed, and Cancelled services using compact status markers/chips or stacked semantic dots with a visible legend.
- [x] Apply consistent status semantics to rehearsals (Scheduled, Completed, Cancelled) with a visible legend.
- [x] Do not encode status by color alone; show labels in selected-day cards and accessible descriptions on date cells.
- [~] Warning status tokens exist, but Awaiting count coloring is not consistently wired to the semantic warning tone in all summary/list surfaces.
- [x] Keep Confirmed/Available and Declined/Unavailable distinct and consistent across summary, calendar, and detail views.
- [x] Preserve search, status filters, date selection, offline snapshots, and navigation behavior.
- [~] Calendar accessibility and roster touch-target UI tests exist; explicit default-List and Awaiting-warning-token UI assertions remain.

---

## 8. Legal & Policies

### License and repository notices
- [x] Adopt Apache License 2.0 for UnityHub source code, unless a dependency or ownership review identifies a conflict.
- [x] Add the complete canonical LICENSE text at repository root and a project NOTICE file for required attribution.
- [x] Clarify that UnityHub name, logo, and other trademarks are not granted for use as endorsements merely by the code license.
- [x] Preserve third-party dependency licenses and notices; do not claim that all dependencies are Apache-2.0.
- [~] Add a maintained Open Source Notices page listing first-party direct dependencies and their licenses, with a process for updating/transitive notices from the resolved dependency graph. The direct-dependency inventory exists; the resolved/transitive inventory still requires generation and review.

### In-app Legal & Policies
- [x] Add a Legal & Policies section reachable from Account/Profile settings.
- [x] Add in-app License, Terms of Service, and Open-source Notices screens.
- [~] Terms must explain accounts, organization membership, user content, acceptable use, team/admin responsibility, availability/event accuracy, notifications, third-party services, suspension/termination, disclaimers, and contact/support route. Draft content exists; verified operator contact details are still missing.
- [x] Make Terms distinguishable from the source-code license and avoid claiming UnityHub owns church/member content.
- [x] Provide a version/date for Terms and a process for users to review material changes.
- [!] Ensure legal copy is reviewed for the operating jurisdiction and the actual service practices before production release. Requires a verified operator and qualified legal review.

---

## 9. UI/UX component library additions required by this roadmap

- [~] My Church screen/profile card and service summary exist, including configured map and website/social actions; logo and contact-person directory remain incomplete.
- [~] Home church summary conditionally renders configured fields and organization name; PR #76 validation pending.
- [~] Published announcement cards and pinned ordering exist; expired-state, full audience display and attachment preview are not implemented.
- [~] Event cards, date/time, RSVP controls and event status are implemented; attendee summary is not.
- [~] Shared calendar markers/legend and service/rehearsal calendar content exist; Availability adds month/week/agenda views in PR #76. A unified reusable calendar primitive and day-overflow behavior remain.
- [~] Availability-state chip and one-off block editor exist; recurring schedule selector and conflict indicator are missing.
- [~] Leave type/date/time/reason/handoff and leader decision controls exist; attachment, impact summary and approval timeline need completion.
- [~] Shared warning feedback tone exists; consistent amber Awaiting/Pending application across all relevant screens/themes remains.
- [~] Practice transport, beat indicator, tap tempo, media player and A/B loop controls exist; configurable metronome options remain.
- [~] PrintManager action and unavailable/error feedback exist; generation progress is not exposed separately.
- [x] Bookmark icon button with selected/unselected semantics.
- [~] Setlist library actions and long-press reorder row exist; explicit TalkBack/keyboard drag/drop actions are missing.
- [ ] Shared motion tokens for enter/exit, pressed, selection, reorder, and reduced-motion behavior. Some transitions use component-level animation; a shared motion-token/reduced-motion system is not implemented.
- [x] Legal document viewer with clear title, version/date, readable long-form layout, and external-link handling.

---

## 10. Delivery milestones and evidence

| Milestone | Scope | Status | PR / evidence |
|---|---|---|---|
| M0 — Request baseline | Canonical product checklist and UI/UX library mapping | Complete in PR #74 | [PR #74](https://github.com/vcatindig06/UnityHub/pull/74) |
| M1 — UI foundation + launch | Reusable roadmap components, amber Awaiting semantic, native animated splash | Implemented; combined Android CI passed; device motion/accessibility QA pending | [PR #74](https://github.com/vcatindig06/UnityHub/pull/74) |
| M2 — Service/calendar polish | List-first default and status-coded service/rehearsal calendars | Implemented; combined Android CI passed; physical-device calendar QA pending | [PR #74](https://github.com/vcatindig06/UnityHub/pull/74) |
| M3 — Song chart & bookmarks | Intro chord spacing, bookmark UI, Android print preview | Implemented; combined Android CI passed; physical print-preview QA pending | [PR #74](https://github.com/vcatindig06/UnityHub/pull/74) |
| M4 — Dedicated Practice Mode | Full-screen practice, stable metronome, reference audio/YouTube fix | Implemented; combined Android CI passed; physical audio/YouTube QA pending | [PR #74](https://github.com/vcatindig06/UnityHub/pull/74) |
| M5 — Setlist interaction | Library action placement, custom filters, long-press reorder, whole-row open | Implemented; combined Android CI passed; physical drag/tap QA pending | [PR #74](https://github.com/vcatindig06/UnityHub/pull/74) |
| M6 — My Church | Church profile, Home summary, members, services, announcements | UI/repository implementation complete; production migration applied 2026-12-02; RLS/grant presence verified; physical-device and signed-in role-flow QA pending | [PR #74](https://github.com/vcatindig06/UnityHub/pull/74) |
| M7 — My Availability | Calendar blocks, privacy, leave requests, approvals | UI/repository implementation complete; production migration applied 2026-12-02; RLS/grant presence verified; physical-device and signed-in role-flow QA pending | [PR #74](https://github.com/vcatindig06/UnityHub/pull/74) |
| M8 — Events | Event lifecycle, calendar/list, RSVP, reminders, attendance | Core event and RSVP flow implemented; production migration applied 2026-12-02; RLS/grants verified; reminder/attendance enhancements and physical-device QA remain follow-up work | [PR #74](https://github.com/vcatindig06/UnityHub/pull/74) |
| M9 — Legal & Policies | Apache-2.0, Terms, Notice, in-app legal viewer | Implemented in PR #74; Terms remain a legal-review draft | [PR #74](https://github.com/vcatindig06/UnityHub/pull/74) |
| M10 — Release QA | RLS review, migration verification, accessibility, physical-device QA, debug artifact, legal review | **Release held by product owner.** Production migration applied and database checks passed; signed-in role-flow/physical-device QA, accessibility, dependency notices, and legal review remain open | [QA notes](RELEASE_QA_NOTES.md) |
| M11 — Community calendar correctness | Multi-day availability, month-edge overlap, exclusive-end date semantics, timezone-safe validation | Implemented with automated regression tests; Android CI passed | [PR #74](https://github.com/vcatindig06/UnityHub/pull/74) |
| M12 — Community offline read reliability | Account-scoped church, public-event and personal-availability snapshots; cache expiry; stale-data labels; safe online-only writes and RSVP reconciliation | Implemented; combined Android CI run #777 passed; physical-device offline/reconnect QA pending | [Offline behavior](OFFLINE_RESPONSES.md) |

### Milestone notes

- 2026-12-01 — Request recorded from the product owner. Existing UnityHub features and data must be preserved. Splash implementation follows AndroidX SplashScreen guidance and uses the existing brand mark/palette. My Church, Availability, and Events require organization-scoped data contracts and RLS review before production writes are enabled.
- 2026-12-01 — PR #74 (`feat/community-roadmap-ui-library-splash`) fixes the initial Compose compiler errors and passes GitHub Actions run [46629950390](https://github.com/vcatindig06/UnityHub/actions/runs/46629950390), including unit tests, debug APK assembly, and workspace navigation Compose emulator tests. PR #74 remains open and the SQL migration is not deployed to production.
- 2026-12-01 — Full-screen Practice, BPM metronome, Android native print adapter, app-ID YouTube Referer configuration, and whole-row setlist tap behavior have been consolidated into PR #74. The next workflow run must validate the combined branch; test YouTube embeds on a physical device with both embeddable and restricted videos.
- Status rule: implementation in a review branch is not the same as production release. Keep release QA open until PR #74 is merged, database migration/RLS are applied and verified in the intended environment, and a physical-device regression pass is complete. Terms remain a review draft until counsel confirms the final operating-jurisdiction copy.

- 2026-12-01 — YouTube WebView identity was refined using the official app-ID Referer guidance: the WebView base URL now uses `https://{applicationId}/` (from `Context.packageName`), and the IFrame API `origin` uses that same app origin. An `origin` query parameter alone is not a substitute for the HTTP Referer.
- 2026-12-01 — The app's splash implementation was informed by open-source AndroidX/Compose samples: [kibotu/androidx-splashscreen-compose](https://github.com/kibotu/androidx-splashscreen-compose) and [js-bhavyansh/SplashScreen](https://github.com/js-bhavyansh/SplashScreen). These are implementation/design references, not copied runtime dependencies.
- 2026-12-01 — M11 fixes Community availability interval overlap so blocks crossing the visible month's boundary are returned and rendered on every local date they cover. Daily summaries distinguish start/continuation/end segments. Leave-request summaries convert exclusive database end timestamps to inclusive displayed dates in the request's stored timezone. Availability, leave, and event date validation compares parsed instants, not timestamp text. Regression tests cover timezone offsets, multi-day blocks, month edges, midnight boundaries, segment labels, and malformed ranges. Production release and migration remain on hold.
- 2026-12-01 — M12 adds a seven-day, account-and-organization-scoped My Church read snapshot for church profile, active service schedules and published announcements. Cached content is labeled with its last refresh time and retained if the network refresh fails. Personal leave requests, member availability and RSVP notes are excluded; cached content does not enable offline writes.


### 2026-12-01 — Combined Android CI and staging gate
- [x] Combined PR #74 Android workflow passed: [run 46631580812](https://github.com/vcatindig06/UnityHub/actions/runs/46631580812).
- [x] Unit tests and debug APK assembly passed.
- [x] Workspace navigation Compose UI tests passed on the Android emulator.
- [x] Debug APK artifact `unityhub-debug-apk` uploaded to the workflow run.
- [ ] Run behavioral pgTAP tests for community RLS on an isolated Supabase development branch (awaiting owner approval for branch compute cost).
- [ ] Run the new community migration in staging; do not apply it to production as part of this milestone.
- [ ] Verify splash, YouTube 152-4 behavior, audible metronome timing, PrintManager preview, availability, event RSVP, and setlist drag/tap on a physical Android device.
- [ ] Complete final legal review and the resolved/transitive open-source notice inventory.

See [docs/RELEASE_QA_NOTES.md](RELEASE_QA_NOTES.md) for the production database snapshot, advisor findings, and staging approval requirement.


- 2026-12-01 — M12 Events slice: added a seven-day user-and-organization-scoped read snapshot for published organization-wide events only. Drafts, leader-only events, cancelled/archived events, and RSVP records are excluded. Events remain visible from cache while refreshing and are labeled with the last successful refresh time. RSVP writes remain online-only; after an interrupted write, the app re-reads the user's RSVP to reconcile whether the server committed it before reporting failure. Added cache-boundary unit tests; the combined Android CI run #777 passed. Release remains held.


- 2026-12-01 — M12 Availability slice: added a seven-day snapshot scoped to the signed-in user, organization, and displayed month. The cache stores only blocks owned by the signed-in user; team-member availability, member names, leave requests, reasons, handoff notes, and reviewer notes are excluded. Offline UI labels the copy and explains which information requires a connection. Availability changes and leave actions remain online-only. Automated cache privacy tests added; combined Android CI run #777 passed.


| M13 — Community authorization regression guardrails | pgTAP assertions for RLS enablement, grants, membership scoping, audience/lifecycle checks, owner-only writes, reviewer identity, and cross-organization row movement | 17 policy-expression assertions added (44 total); requires isolated staging execution; no production migration | [Community RLS tests](../supabase/tests/community_rls.test.sql) |

### M13 — Community authorization regression guardrails

- 2026-12-01 — Added 17 pgTAP policy-expression regression assertions on top of the existing schema/RLS/grant checks. Coverage now checks that the actual catalog predicates retain authenticated membership and organization scope; visibility and lifecycle rules for announcements/events; self-owned availability and RSVP writes; pending-only leave creation/withdrawal; reviewer identity checks; and leader-only management of church profiles and schedules. These are policy-definition guards, not proof of live row-level behavior. They must be executed against the migration in an isolated staging database with multiple authenticated identities before release. No production schema was changed.
- 2026-12-01 — M12 combined Android CI validated on run [46640505314](https://github.com/vcatindig06/UnityHub/actions/runs/46640505314) at PR head `5778448bfe8be579cf1d9fb71e5742456e5aa3c4`; unit tests, debug APK assembly, workspace navigation Compose emulator tests, and artifact upload passed. Debug artifact: [unityhub-debug-apk](https://api.github.com/repos/vcatindig06/UnityHub/actions/artifacts/15484498713/zip). Release remains held.


| M14 — Test-build provenance | Embed source branch, commit, workflow run, and build channel in debug APKs; show provenance in Account → About; document safe PR artifact installation | Implemented in PR #74; Android CI run #777 passed | [Build workflow](../.github/workflows/android-build.yml) |

### M14 — Test-build provenance

- 2026-12-01 — Added non-secret build provenance fields to debug APKs. GitHub Actions passes the PR source SHA/ref and run number into Gradle; Account → About exposes them only in debug builds. The screen explicitly explains that PR artifacts are not published to the normal in-app update channel. Added a documented artifact-install and signing-mismatch safety procedure. No app version bump, update publication, production migration, or PR merge was performed.


| M15 — Isolated in-app test update channel | Separate Supabase Storage bucket for PR builds, monotonic test version codes, build-channel-aware manifest lookup, cache-busted manifest checks, and verified in-app updates between PR commits | Implemented in PR #74; isolated test-channel publication verified by Android CI run #777; on-device update test pending | [Update workflow](../.github/workflows/android-build.yml) |

### M15 — Isolated in-app test update channel

- 2026-12-01 — Added a test-only update channel using `unityhub-updates-test`; stable installations continue to read only `unityhub-updates`. PR builds use version codes derived from the CI run number (100000 + run number) and version names suffixed with the run number, ensuring each test build is newer than the prior test build without changing the production version. The test publisher uploads the signed APK first and the cache-limited manifest last, then fetches the manifest back and verifies its version. The Android client selects the bucket from a non-secret BuildConfig channel and cache-busts manifest reads. The persistent signing key is present in the latest PR build; the Supabase publisher secret and isolated test-bucket upload were verified by Android CI run #777. On-device update discovery/installation remains pending. No production manifest or SQL migration is changed.


### 2026-12-01 — PR #74 combined validation refresh (head 907d64e)

- [x] Latest PR head: `907d64ebe14d67f6a2a1d20e2c7c41331eaecd58` (115 commits ahead of `main`, 0 behind at validation time).
- [x] GitHub Actions Android workflow run [46648387519](https://github.com/vcatindig06/UnityHub/actions/runs/46648387519) completed successfully.
- [x] `testDebugUnitTest`, `assembleDebug`, workspace navigation Compose UI emulator tests, and debug artifact upload passed.
- [x] Isolated PR test update published successfully as `0.71.0-test.777` to the `unityhub-updates-test` bucket; stable `unityhub-updates` publication was skipped as intended.
- [x] Debug APK artifact `unityhub-debug-apk` uploaded (28,341,850 bytes; ZIP SHA-256 `7c2e491ad3b08ce2eedcc92bc308f18ec89965b9d142466e4f86982419e690d5`).
- [ ] Run Community migration and pgTAP against an isolated staging branch. Supabase quoted branch compute at US$0.01344/hour; branch creation requires explicit owner cost approval. Production migration remains prohibited in this validation milestone.
- [ ] Run multi-identity behavioral RLS tests and staging advisors.
- [ ] Complete physical Android device checks (splash, metronome, YouTube, print preview, Community flows, offline/reconnect, accessibility, and setlist gestures).
- [ ] Complete resolved/transitive dependency license inventory and jurisdiction-specific Terms review.
- [ ] Exercise the in-app test updater on a physical device after installing the signed PR bootstrap APK.

The Android workflow run cited above validates the earlier head only. The zero-cost SQL harness and follow-up Practice Mode fixes are newer changes and still require a fresh passing CI run. PR #74 remains a draft and release QA remains open until the outstanding database, physical-device, license, legal, and updater checks are complete. No production database migration or stable update publication was performed.


| M16 — Zero-cost Community database validation | Run the Community migration and pgTAP suite in an ephemeral Supabase-compatible PostgreSQL service inside the existing Android PR workflow; do not create a paid Supabase branch or touch production | Implemented in PR #74; first harness attempt exposed an unrelated historical push-notification migration dependency and was corrected to apply only the Community migration; integrated workflow result pending | [Android workflow](../.github/workflows/android-build.yml) |

### M16 — Zero-cost Community database validation

- 2026-12-01 — Supabase development branches would incur hourly compute charges, so the staging approach was replaced with an ephemeral PostgreSQL service in GitHub Actions. The first run correctly failed before Community migration execution because the harness replayed an unrelated historical FCM migration that expects the existing `public.notifications` table. The workflow now applies only the Community migration to a clean, explicitly bootstrapped baseline and runs the Community pgTAP suite. The SQL job was consolidated into the already-existing Android PR workflow to avoid duplicate CI jobs and unnecessary Actions minutes. This remains a disposable PostgreSQL compatibility test, not a hosted Supabase advisor run or proof of production-equivalent auth behavior. Latest execution is still pending; do not mark database validation complete until that job passes.

| M17 — Song & Practice Mode QA | Strengthen tempo and YouTube URL tests; ensure metronome has visible start/stop controls, beat feedback, and never auto-resumes after process restoration | Code review found and fixed missing metronome UI; added edge-case unit tests and a device QA checklist; latest PR CI/device validation pending | [Song Practice QA](SONG_PRACTICE_QA.md) |

### M17 — Song & Practice Mode QA

- 2026-12-01 — Practice Mode contained a BPM timing engine and lifecycle stop logic but exposed no user-facing metronome transport. Added Start/Stop controls and a beat counter, preserved an always-available Stop action, displayed a clear unavailable-audio state, and changed playback state from saveable to transient so Android process restoration cannot unexpectedly restart audio. Expanded tests for supported YouTube URL variants/lookalike hosts, tap-tempo interval boundaries, and BPM clamping. Added a physical-device QA checklist for metronome timing, audio loop, YouTube playback, and PrintManager. The latest code changes still require a fresh passing Android CI run and physical-device checks. Release remains held.


| M18 — Setlist & Services QA | Validate drag/drop rollback, setlist filters/actions, service status consistency, calendar navigation, rehearsal role behavior, and offline safety | Found and fixed optimistic reorder rollback and Completed status-tone inconsistency; added device QA checklist; latest Android CI and physical-device checks pending | [Setlist & Services QA](SETLIST_SERVICES_QA.md) |

### M18 — Setlist & Services QA

- 2026-12-01 — Code review found that setlist drag reorder updated the visible list optimistically but left the reordered list on screen if the repository write failed. The row now restores the pre-drag, server-confirmed order before reporting the error. Completed service status previously used Success in list cards but Warning in the calendar card/marker; these semantics are now consistent. Added a dedicated setlist/services device QA checklist covering drag/drop, role access, filters, status colors, calendar navigation, offline safety, rehearsal linking, Back behavior, and accessibility. Latest Android build validation and physical-device checks remain pending.


| M19 — Community behavioral authorization | Exercise Community RLS as authenticated admin, team member, and non-member identities in the zero-cost disposable PostgreSQL job | Added 19 behavioral assertions; corrected pgTAP dollar quoting and added a follow-up migration revoking PUBLIC/anon table privileges after CI exposed inherited anonymous grants; rerun pending | [Community Authorization QA](COMMUNITY_AUTHORIZATION_QA.md) |

### M19 — Community behavioral authorization

- 2026-12-01 — The original 44 pgTAP checks verified RLS enablement, grants, and key policy expressions, but did not execute requests as different authenticated users. Added a separate 19-assertion behavioral suite. It seeds two organizations and multiple identities, switches to the actual `authenticated` database role with distinct JWT subject claims, and checks both allowed and denied reads/writes for members, administrators, and a non-member. The existing disposable PostgreSQL workflow now applies a follow-up grant-hardening migration, then runs the structural and behavioral suites. The first execution exposed an SQL dollar-quoting defect in the new test and three real anonymous table-grant leaks in the structural checks; both are addressed in the PR branch and require a fresh passing CI run before Community authorization is considered validated. It still does not replace hosted Supabase advisors, Storage policy checks, or real-device/session tests.


### 2026-12-02 — Production Community database migrations

- [x] Applied `20261202065337_add_community_church_availability_events` to the UnityHub production project.
- [x] Applied `20261202065345_revoke_community_anon_table_privileges` immediately after the schema migration.
- [x] Verified all seven Community tables exist and have row-level security enabled.
- [x] Verified `anon` has no SELECT / INSERT / UPDATE / DELETE table privileges on the Community tables.
- [x] Verified authenticated grants on the seven tables and the column-scoped UPDATE grants on `member_leave_requests`.
- [x] Rechecked Supabase security issues: no new findings appeared from these migrations. Existing project warnings remain for leaked-password protection being disabled and ten authenticated-callable SECURITY DEFINER functions.
- [x] Renamed the repository migration files to the exact production migration versions so the checked-in history matches the versions recorded by Supabase.
- [ ] Complete signed-in admin/member/viewer functional tests, end-to-end Community flows, and physical Android QA before release. Production schema deployment does not by itself verify every client workflow.


### 2026-12-02 — Latest checklist and workflow audit

- [x] Inspected `docs/PRODUCT_CHANGE_CHECKLIST.md` against the `main` branch source and the latest Android workflow, run [#825](https://github.com/vcatindig06/UnityHub/actions/runs/46829706405), commit `7d7dc4476dd6a272d00b7e20aeb18ae0a3585920`.
- [x] Latest run #825 passed the disposable Community SQL migration, structural and multi-identity behavioral pgTAP tests, Android unit tests, debug APK assembly, workspace-navigation Compose emulator tests, and artifact upload.
- [~] Added the missing Community entry points for My Church, My Availability and Events. Their navigation callbacks and destination screens already existed; PR #76 build validation pending.
- [~] Added event search, category and date-range filters without changing organization scoping, repository access or existing event-status filters.
- [~] Added month/week/agenda availability views, adjacent-month query coverage and a regression test; added full-day and partial-day leave-request time ranges using existing timezone-aware fields.
- [~] Expanded app-level font scaling to 2.0x while respecting larger Android system font settings and avoiding compounded scaling.
- [ ] Physical Android checks, signed-in admin/member/viewer Community journeys, legal review, resolved/transitive dependency notices, event reminders/attendance, and updater installation remain open. Do not mark these complete based on CI alone.
- [~] PR #76 also adds the Home church name, event date-range filtering, Month/Week/Agenda Availability views, and church map/social link actions; current-head workflow validation and manual Community role journeys are still required.
