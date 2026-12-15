# UnityHub Product Change Checklist

> Canonical backlog for the product changes requested on 2026-12-01. Keep this file updated across milestones and PRs. Check an item only after implementation, automated validation, and any required database/security verification are complete. Physical-device checks remain open until performed on a real device.

## Status key

- [ ] Not started
- [~] In progress / implemented but awaiting validation
- [x] Complete and validated
- [!] Blocked or needs a decision

## Product-wide implementation rules

## Navigation shell
- [x] Keep the top app-bar actions in the order **Chat → Notifications → Settings**; access personal profile from Community and Account settings rather than a duplicate top-bar shortcut.

- [ ] Preserve existing organization scoping, Supabase Row Level Security (RLS), role enforcement, offline caches, queued responses, notification delivery, deep links, and Android back behavior.
- [ ] Reuse UnityHub's UI/UX component library, butter-cream / forest-green / terracotta / muted-gold theme, Material 3 typography, spacing, shapes, and light/dark palettes.
- [ ] Prefer task-focused screens over decorative cards, unnecessary helper copy, emoji, or duplicated actions.
- [ ] Add loading, empty, error, success, offline, permission-denied, and retry states appropriate to each workflow.
- [ ] Make status understandable by text and shape/icon as well as color; keep touch targets at least 48 dp wherever practical.
- [ ] Support screen readers, 1.3x–2.0x font scale, compact phones, keyboard/IME, system back, and state restoration.
- [ ] Add unit tests for domain rules, repository tests for data boundaries, Compose UI tests for interactions, and RLS tests/SQL verification for server authorization.
- [ ] Do not ship mock church, member, availability, calendar, or event data as if it were real.
- [ ] Keep this checklist as the canonical product scope; record implementation PRs, migrations, and validation evidence in the milestone notes.

---

## 1. Community — My Church

### Entry points and visibility
- [ ] Add **My Church** as a Community destination without consuming a core bottom-navigation slot.
- [x] Show a concise church summary on Home: church name, short description, next upcoming regular service day/time, and one primary Details action (M70).
- [x] Keep the Home summary compact and hide fields that are not configured; show the organization name even before optional church profile fields are added (M70).
- [ ] Allow members to view church details while restricting edits to authorized church administrators/leaders.

### Church profile and details
- [ ] Church name, logo/cover image, concise bio, full description, denomination/tradition (optional), and founding year (optional).
- [x] Use a sectioned full-screen church profile editor with Save/Close actions pinned outside the scroll area; preserve the existing saved form state and show write failures without closing the editor (M69).
- [ ] Address, city/region, map link, primary phone, email, website, and social links.
- [x] Manage one or more church service schedules with day, start/end time, timezone, venue, and service type; contact and schedule editors use the shared full-screen form pattern (M77).
- [x] Manage contact persons with name, role, and contact method; preserve member/leader visibility choices and server-enforced role policies (M77).
- [ ] Church vision/mission, pastoral/team leadership, ministry groups, and membership guidelines where configured.
- [ ] Link church events, upcoming services, announcements, members, and shared resources from one details screen.
- [ ] Add edit/create form validation, image/file limits, preview, upload progress, retry, and destructive confirmation.
- [ ] Preserve compatibility with existing organization records; use the existing organization as the church/workspace identity unless a verified product requirement proves otherwise.

### Members and announcements
- [x] Show an organization-scoped My Church member directory with search across names, app roles, and ministry assignments; combine leadership/member grouping with a ministry-position filter and display assigned positions in member previews. M44 passed Android, Compose emulator, and Community SQL/RLS validation in PR #111.
- [x] Display member name, avatar when available, ministry positions, and app role according to existing visibility rules; M52 passed Android, Compose emulator, and Community SQL/RLS validation in PR #119 (workflow #47635699800).
- [x] Link directory rows to existing member profiles; do not duplicate profile data (preserved and verified as part of M44/M52).
- [x] Add church announcements with title, body, author, audience, publish time, expiry, pinned status, and optional attachment; M53 expiry controls passed Android, Compose emulator, updater, and Community SQL/RLS validation in PR #120 (workflow #47637459727).
- [x] Provide leader-only All / Published / Drafts / Archived filters and per-member All posts / Unread / Read filters; mark published posts read explicitly and when opened from a notification (M71).
- [x] Notify only the intended organization/audience through the existing in-app/push notification pipeline; announcement alerts are audience-scoped and deduplicated.
- [x] Keep announcement authoring and moderation behind server-enforced roles; retain the existing leader-only database policies and verify member insert/update denial plus owner-only read receipts in RLS behavior tests (M71).

---

## 2. Community — My Availability

### Availability calendar
- [ ] Add **My Availability** as a Community destination.
- [x] Provide month, week, and agenda/list views with previous/next/today controls; M45 also aligns data loading and recurrence projection to each active visible window.
- [ ] Show the signed-in member's availability and other organization members' availability according to privacy settings and role permissions.
- [ ] Use distinct, accessible states: Available, Busy, Unavailable, Tentative, and Not set.
- [ ] Support all-day and time-range blocks, timezone display, recurring weekly patterns, and one-off exceptions.
- [~] Detect conflicts for the signed-in member's accepted service assignments, rehearsal invitations, and going/maybe event RSVPs against their own busy/unavailable blocks and active leave requests; ignore other members' private blocks and never surface leave reasons.
- [ ] Let a user create, edit, and remove their own availability blocks; do not permit users to alter another member's private blocks.
- [ ] Add filters for ministry, member, availability state, and date range; show a clear legend and no-results state.
- [ ] Allow a user to choose visibility: private to self/leaders, visible to leaders, or visible to organization members; enforce visibility in RLS, not only in Compose.
- [ ] Respect offline read snapshots and clearly indicate when calendar data is stale or not synced.
- [x] Query availability blocks by interval overlap, including blocks that began before the visible month and continue into it.
- [x] Render multi-day blocks on every local calendar day they overlap; treat end timestamps as exclusive so midnight boundaries do not create an extra day.
- [x] Use distinct daily labels for a block's start, continuation, and end days rather than repeating the original start time on every date.
- [x] Validate Community date ranges as actual instants rather than lexicographically comparing timestamp strings with different offsets.

### Leave / absence request form
- [x] Provide leave type, inclusive start/end dates, full-day/partial-day selection, partial start/end times, and explicit device timezone in the leave request form.
- [~] Require a concise reason and support optional notes; emergency contact and attachments remain intentionally out of scope until a concrete workflow need and secure storage policy justify additional data fields.
- [x] Let members identify affected services (including their assigned role), accepted/invited rehearsals, and relevant Going/Maybe or organizer events across the full leave date range (M55).
- [~] Collect handoff/coverage suggestions; do not recommend or assign replacements until a role-aware replacement workflow is defined.
- [x] Show a pre-submit impact summary across the entire inclusive leave range, with each service/rehearsal/event date and its response/role state (M55).
- [~] Provide Submit, Save draft, Edit, Withdraw, and filtered All/Open/History views. Approved-request cancellation is intentionally unavailable: the existing owner RLS policy only permits withdrawal of pending requests; a separate cancellation rule and RLS change are required before enabling Cancel.
- [x] Display Pending, Approved, Declined, Withdrawn, and Cancelled states with submitted/reviewed timestamps, permitted reviewer notes, and role-scoped visibility.
- [x] Notify the member and permitted leaders when the request is submitted, withdrawn, or decided; private reasons and reviewer notes are excluded.
- [~] Preserve entered form data after validation/network errors; server-enforced duplicate/overlap prevention still needs a separately designed database rule.
- [x] Keep decisions admin/worship-leader only; allow owners to edit/delete drafts and withdraw pending requests, make reviewed decisions terminal, and keep leave writes online-only. Approved-request cancellation remains unavailable under the current owner RLS policy.
- [ ] Never automatically decline service assignments or remove a member from a rehearsal without an explicit, authorized workflow.

### Availability insights
- [x] Show selected-day unique-member coverage with a no-visible-response count; align totals to the active member/ministry/search scope and never infer private or unshared entries as unavailable (M72).
- [ ] Help leaders identify unfilled roles and conflicts without exposing private reasons.
- [ ] Keep private leave reasons visible only to the member and authorized reviewers.

---

## 3. Community — Events

### Event discovery and lifecycle
- [ ] Add **Events** as a Community destination.
- [x] Provide Upcoming, Past, Draft, and Cancelled filters with search, date range, and category filters; date-range results include overlapping one-off events and recurring occurrences (M73).
- [ ] Add month calendar and agenda/list views; keep list as the default entry view.
- [ ] Event details: title, summary, full description, banner/thumbnail, category, start/end date and time, timezone, venue/address, map link, online meeting URL, organizer, audience, and capacity.
- [x] Show the complete event start–end date/time in the event's saved IANA timezone on event cards and details, and identify the event organizer by member display name when available (M75).
- [x] Present Event details in a full-screen Community surface with scrollable event information, RSVP, attendee/check-in, waitlist, and reminder sections; keep Close and role-gated Edit actions pinned (M74).
- [ ] Support RSVP states: Going, Maybe, Not going, and Not responded.
- [ ] Show attendee list/count according to event visibility; include waitlist/capacity behavior if capacity is enabled.
- [ ] Add reminders and in-app/push notification deep links.
- [ ] Support event create/edit/publish/cancel/archive with role-aware controls and confirmation.
- [ ] Support recurring events only after recurrence editing/deletion semantics are defined.
- [ ] Link events to relevant church announcements, service plans, rehearsals, ministries, and shared files where useful.
- [ ] Support optional attendance/check-in for events with organizer-authorized records.
- [ ] Define who may see private, ministry-only, or organization-wide events and enforce this on the backend.
- [ ] Include loading, empty, error, offline, permission, RSVP success, and cancelled-event states.

---

## 4. App launch and splash

- [ ] Use AndroidX SplashScreen compat API for a consistent launch on Android 8.0+ and Android 12+.
- [ ] Use a branded UnityHub animated vector icon in the forest-green / cream visual system.
- [ ] Keep the launch animation short, purposeful, and non-blocking; do not add arbitrary delay to app startup.
- [ ] Add an in-app Compose loading transition for session restoration with subtle motion, progress semantics, and reduced-motion behavior.
- [ ] Ensure startup continues correctly into auth, password recovery, push deep links, session restoration, and offline states.
- [ ] Validate on Android 8, Android 12+, light/dark appearance, and cold/warm start.

---

## 5. Songs

### ChordPro chart layout
- [ ] Fix congested Intro chord rows where chord positions overlap or are adjacent, ensuring a readable minimum gap without breaking lyric alignment for normal chord rows.
- [ ] Preserve original ChordPro text, chord positions, transposition, bounded parsing, section handling, and offline chart rendering.
- [ ] Add regression tests for overlapping Intro chord positions, slash chords, adjacent chords, long rows, and normal aligned rows.

### Practice Mode
- [ ] Make Practice Mode a dedicated full-screen page/navigation destination, not a small modal dialog.
- [ ] Retain song context and show the same song's title, artist, chords/lyrics, performance settings, section navigation, BPM, and reference song controls.
- [ ] Keep navigation back to the exact viewed chart and preserve relevant transpose/text-size/scroll state.
- [ ] Add a real-time metronome that ticks at the selected BPM while the mode is playing.
- [ ] Preserve tap tempo and add start/stop, beat pulse, time signature/accent behavior, and accessible controls.
- [ ] Schedule ticks from a stable audio clock rather than delay-based UI recomposition; handle tempo changes, lifecycle pause, and audio-focus behavior.
- [ ] Make metronome volume/tone configurable or muted; honor silent/vibration options where supported.
- [ ] Keep reference audio playback, seeking, A/B loop, and YouTube reference controls visible within Practice Mode.
- [ ] Fix the YouTube embedded-player error 152-4 with verified player configuration, privacy/referrer behavior, and a clear external-open fallback.
- [ ] Never display a fake player success state when the official embed cannot play; explain the fallback without losing the reference URL.
- [ ] Add tests for tempo bounds, beat interval calculations, tap-tempo smoothing, start/stop lifecycle, and YouTube URL validation.

### PDF printing
- [ ] Change Export PDF to open Android's native print flow and print preview first.
- [ ] Let users choose print destination, printer, page range, and Save as PDF from the system UI.
- [ ] Preserve chart metadata, chords, lyrics, page breaks, readability, and current transposition when printing.
- [ ] Handle printer unavailable, print cancellation, and document generation errors without silently opening a save-file picker.

### Song bookmarks
- [ ] Replace visible Favorites/star language and star controls with a **Bookmark** icon and Bookmarks filter.
- [ ] Retain each member's existing saved-song records and organization/user scoping; no destructive data migration solely for a display rename.
- [ ] Add accessible selected/unselected semantics and clear success/failure feedback.

---

## 6. Setlists

### Library filters and actions
- [ ] Provide custom filters based on useful library behavior: All, Bookmarked, Recently updated, and song-count ranges (with additional filters only where useful).
- [ ] Remove the With cover / No cover and other cover-presence filters.
- [ ] Keep setlist search and meaningful sorting (recently updated, name, song count).
- [ ] Move Add/Change cover, Edit, Delete, and Duplicate actions to the setlist library card/row.
- [ ] Show those actions as labeled icon buttons with content descriptions/tooltips and minimum touch targets.
- [ ] Keep destructive delete behind a confirmation dialog.
- [ ] Reduce or remove management actions from the viewed setlist detail screen; keep the song-reading/playing task primary.

### Reordering interaction
- [ ] Remove the separate move/drag icon from the left of song name and order number.
- [ ] Make the complete song row/bubble the long-press drag target while keeping song open and trailing actions independently usable.
- [ ] Provide clear pressed/dragged/drop-target states and smooth spring-based placement animation; avoid constant hover motion or robotic easing.
- [ ] Add semantic reorder actions for TalkBack/keyboard users.
- [ ] Keep stable lazy-list keys, save order only after a valid move, and restore the previous order if persistence fails.
- [ ] Verify drag gestures do not conflict with vertical scrolling, row click, overflow actions, or system back.

---

## 7. Services and rehearsals

- [ ] Make **List** the default view for Services and Rehearsals; keep Month/Week available as alternate views.
- [ ] In month and week calendars, distinguish Draft, Published/Scheduled, Completed, and Cancelled services using compact status markers/chips or stacked semantic dots with a visible legend.
- [ ] Apply consistent status semantics to rehearsals (Scheduled, Completed, Cancelled) with a visible legend.
- [ ] Do not encode status by color alone; show labels in selected-day cards and accessible descriptions on date cells.
- [ ] Use a muted amber/yellow warning token for **Awaiting** assignment/response counts and chips in summaries and lists.
- [ ] Keep Confirmed/Available and Declined/Unavailable distinct and consistent across summary, calendar, and detail views.
- [ ] Preserve search, status filters, date selection, offline snapshots, and navigation behavior.
- [ ] Add UI tests for default List view, calendar status markers/legends, awaiting color semantics, and selected-day descriptions.

---

## 8. Legal & Policies

### License and repository notices
- [ ] Adopt Apache License 2.0 for UnityHub source code, unless a dependency or ownership review identifies a conflict.
- [ ] Add the complete canonical LICENSE text at repository root and a project NOTICE file for required attribution.
- [ ] Clarify that UnityHub name, logo, and other trademarks are not granted for use as endorsements merely by the code license.
- [ ] Preserve third-party dependency licenses and notices; do not claim that all dependencies are Apache-2.0.
- [ ] Add a maintained Open Source Notices page listing first-party direct dependencies and their licenses, with a process for updating/transitive notices from the resolved dependency graph.

### In-app Legal & Policies
- [ ] Add a Legal & Policies section reachable from Account/Profile settings.
- [ ] Add in-app License, Terms of Service, and Open-source Notices screens.
- [ ] Terms must explain accounts, organization membership, user content, acceptable use, team/admin responsibility, availability/event accuracy, notifications, third-party services, suspension/termination, disclaimers, and contact/support route.
- [ ] Make Terms distinguishable from the source-code license and avoid claiming UnityHub owns church/member content.
- [ ] Provide a version/date for Terms and a process for users to review material changes.
- [ ] Ensure legal copy is reviewed for the operating jurisdiction and the actual service practices before production release.

---

## 9. UI/UX component library additions required by this roadmap

- [ ] Church header/profile card with logo, concise identity, service schedule, contacts, and optional map/link actions.
- [ ] Home church summary card that suppresses unconfigured fields.
- [ ] Announcement card, pinned/expired state, audience label, and attachment preview.
- [ ] Event card, event date/time block, RSVP state selector, attendee summary, and event status chip.
- [~] Shared calendar primitives: the six-week Monday-first month grid, date selection, and accessible date descriptions are shared across Availability, Events, Services, and Rehearsals; week/agenda views and feature-specific legends remain screen-owned.
- [ ] Availability-state chip, availability block editor, recurring schedule selector, and conflict indicator.
- [ ] Leave request form sections, date-range/time-range inputs, reason field, attachment picker, impact summary, and approval timeline.
- [ ] Shared warning/amber semantic token for Awaiting/Pending state, applied consistently in both themes.
- [ ] Practice transport controls, metronome beat/pulse indicator, tap-tempo control, reference-media player, and loop range selector.
- [ ] Print preview action state and document-generation progress/error feedback.
- [ ] Bookmark icon button with selected/unselected semantics.
- [ ] Setlist library overflow icon menu and long-press reorder row with drag/drop semantics.
- [ ] Shared motion tokens for enter/exit, pressed, selection, reorder, and reduced-motion behavior.
- [ ] Legal document viewer with clear title, version/date, readable long-form layout, and external-link handling.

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
| M20 — Community notification delivery | Notify the intended announcement audience and leave-request participants through the existing in-app/FCM pipeline; support notification deep links | Implemented in PR #79; Android unit tests, emulator navigation tests, 26 notification pgTAP assertions and existing Community RLS suites passed (run #876); production migration applied and Edge Function v10 deployed; physical-device FCM/tap verification pending | [Community Notification QA](COMMUNITY_NOTIFICATION_QA.md) |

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


### 2026-12-03 — M20 Community notification delivery

- [x] Added audience-scoped in-app notification rows for published church announcements, excluding the publishing actor.
- [x] Added leader notifications for newly submitted or withdrawn leave requests.
- [x] Added requester-only notifications for approved, declined, or cancelled leave requests.
- [x] Kept leave reasons, notes, handoff details and reviewer notes out of notification content.
- [x] Added private SECURITY DEFINER trigger handlers with an empty search path; direct EXECUTE is revoked from PUBLIC, anon and authenticated.
- [x] Preserved recipient-only notification RLS and column-scoped read_at updates; app clients receive no direct notification INSERT permission.
- [x] Added announcement/leave request IDs to the signed database webhook and data-only FCM payload; Android notification taps route into My Church or My Availability.
- [x] Passed Community SQL/pgTAP and Android unit/emulator validation in [run 47008369937](https://github.com/vcatindig06/UnityHub/actions/runs/47008369937) for [PR #79](https://github.com/vcatindig06/UnityHub/pull/79).
- [x] Applied production migration version `20261203011007` and deployed `send-notification-push` Edge Function version 10.
- [ ] Verify actual FCM receipt, Android notification permission behavior, and announcement/leave deep links on physical devices with an administrator, worship leader and team member account.
- Stable update publication remains intentionally held.


### M21 — App-wide accessible font scaling
- [x] Expand the in-app text-size presets through 2.0x, with compact multi-row controls.
- [x] Normalize older saved preferences without reducing a previously larger setting.
- [x] Preserve Android's system font scale as a minimum and combine it as an absolute scale rather than multiplying it.
- [x] Add unit regression coverage for legacy values, range limits, invalid values, and system/app scale interaction.
- [ ] Verify text clipping, navigation, dialogs, forms, and calendar layouts at 1.3x, 1.6x and 2.0x on compact and large Android devices.
- Release and stable update publication remain on hold.


### M22 — Personal commitment conflict insights
- [~] Base the commitments list on the signed-in member's service assignments, accepted rehearsal invitations, and owned/Going/Maybe published events rather than every organization commitment.
- [~] Detect overlaps against only the signed-in member's own Busy / Unavailable blocks and Pending / Approved leave windows.
- [~] Use half-open instant intervals so adjacent appointments do not create false conflicts; treat service plans without an end time as start-time checks only.
- [~] Keep other members' private blocks and all leave reasons, notes, handoff notes, and reviewer notes out of personal conflict messages.
- [~] Change availability coverage counts to unique members by state for the selected day instead of counting duplicate blocks across the entire month.
- [~] Add unit regression tests for member privacy, interval boundaries, point-time commitments, leave lifecycle, invalid windows, and blank identities.
- [ ] Run device QA with Admin, Song Leader, Team Member and Guest accounts; confirm assignment/RSVP visibility and conflict copy with real workspace data.
- No schema changes, production migrations, app version bump, or stable update publication.

### M23 — Practice, Chat, and cross-app interaction consistency (2026-12-03)

**Implemented in the milestone branch; CI and physical-device validation are still required.**

#### Songs / Practice Mode
- [x] Keep section-chip navigation inside the Practice Mode chart; scroll the matching chart line into view without closing Practice Mode or jumping to the library chart.
- [x] Move performance settings, MP3 controls, and YouTube controls/player into a fixed, collapsible Practice Mode header.
- [x] Keep media-player composables mounted while the header is collapsed so hiding controls does not intentionally stop playback.
- [~] Show a short Practice Mode entry/loading overlay while the first frame is prepared; validate the transition on low-memory devices and larger charts.
- [~] Accentuate beat one with a separate higher-output click generator and downbeat tone; this improves audibility but is not sample-accurate metronome scheduling.
- [ ] Evaluate an AudioTrack low-latency implementation with native sample-rate selection, pre-generated click buffers, buffer/underrun tuning, and physical-device timing measurements before claiming precision comparable to dedicated tuner apps.
- [ ] Validate MP3 playback, YouTube playback, loop continuity, header hide/show, lifecycle stop, chart navigation, and metronome timing on physical Android devices.

#### Chat
- [x] Hide the quick reaction tray by default and show it only after long-pressing a message.
- [x] Use the Messenger-style ❤️ 😆 😮 😢 😠 👍 quick-reaction set with the expanded emoji picker; render system emoji glyphs on Android.
- [x] Translate the message bubble along the horizontal reply swipe and spring it back when the gesture ends; preserve the existing reply threshold.
- [x] Allow the message composer to grow from one to five lines and replace the text send button with a send-icon button.
- [ ] Verify gesture arbitration, TalkBack alternatives, reaction replacement-per-user, and composer behavior with the Android keyboard on small devices.

#### Availability / Notifications / About
- [~] Consolidate filter dimensions behind filter-icon dialogs on My Availability, My Church members, Events, Assignment Overview, and Notifications; repeat the pattern in remaining filterable pages.
- [x] Simplify each notification's title and message into one clipped line.
- [x] Add pull-to-refresh to Notifications and move its All/Unread filter into a filter-icon dialog.
- [x] Restrict the About app-details rows to App version and Build number.
- [x] Condense release history and startup What's New entries into one-line summaries.
- [~] Use the requested date/time format in the updated chat, notifications, and availability labels; audit and migrate all remaining screens, exports, and notification templates.
- [~] Replace Terms of Service copy with a consolidated review candidate. The legal operator, effective date, governing law, service contact, published Privacy Notice, and qualified legal approval must be confirmed before the terms can be effective.

#### Global application behavior
- [~] Apply pull-to-refresh to the primary lists in Home/Community/Shared Files and the M23 Church, Events, Availability, Member Profile, Assignment, Songs, Services, Rehearsals, and Notifications screens; remaining secondary lists and manual retry controls still need an app-wide audit. Filter-icon dialogs and content minimization are not yet complete across every filterable page.
- [~] Keep Home, Songs, Services, and Community pages warm after first entry. M24 adds a bounded identity-scoped memory cache for their read-only data; Compose screen state is still disposed on tab changes, so full state retention is not yet complete.
- [ ] Design a bounded preloading strategy for other pages that does not eagerly mount every network-heavy screen, replay permission prompts, or retain sensitive data across account/workspace changes.
- [ ] Add consistent pull-to-refresh and refresh-state tests to every list/calendar screen with a refresh action.
- [ ] Audit every date/time display and persisted/displayed timezone conversion; canonical display target is MM-DD-YYYY and hh-mm AM/PM in the device/workspace timezone as appropriate.
- [ ] Remove redundant tips, helper paragraphs, and placeholder copy app-wide while preserving necessary privacy, legal, validation, error, and permission information.
- [ ] Run complete Compose UI and physical-device regression checks across compact and large Android devices, text scale settings, offline/online transitions, account changes, and all four roles.

**Delivery gate:** M23 does not authorize a release or stable update publication. Merge only after Android and Community SQL CI pass; keep physical-device audio/media, navigation, gesture, date/time, performance, and legal sign-off open until verified.

### M24 — Core workspace page warm-data cache (2026-12-03)

**Implemented on the milestone branch; Android unit, emulator, and regression checks are required before merge.**

- [x] Add a bounded, process-local page snapshot cache with a two-minute freshness window and LRU eviction at 24 entries.
- [x] Scope every entry by authenticated user ID, organization ID, and stable page key.
- [x] Clear cache entries outside the active account/workspace scope when the root workspace identity changes.
- [x] Hydrate Home dashboard data, Getting Started song/setlist counts, and church summary before issuing duplicate requests when a fresh cache exists.
- [x] Hydrate Community overview members, ministry positions, upcoming services, assignments, and attendance from the matching fresh snapshot.
- [x] Hydrate Songs and Services library lists from fresh memory snapshots when screens are recreated.
- [x] Bypass warm snapshots on explicit pull-to-refresh and normal mutation reload paths; successful refreshes write the new data back to cache.
- [~] Add cache invalidation for every cross-screen mutation (church schedules/announcements, events/RSVPs, services/assignments, and songs) so affected summaries update immediately instead of waiting for the TTL or a manual refresh.
- [~] Extend scoped snapshots to My Church, My Availability, Events, Shared Files, Member Profile, Notifications, Chat, and secondary feature pages. M29 adds a short-lived Shared Files metadata snapshot; sensitive member activity, notifications, chat, signed URLs, and file bytes remain live-loaded.
- [x] Preserve `rememberSaveable`-backed scroll position, selected filters, and form drafts on workspace destination switches with a bounded `SaveableStateHolder`; screens remain demand-composed rather than permanently mounted.
- [ ] Add navigation instrumentation and physical-device measurements for cold launch, first page open, repeat tab open, cache hit/miss, memory use, and account/workspace switching.
- [ ] Verify cache behavior after sign-out, user switch, organization switch, role change, offline transitions, and background/foreground lifecycle.
- [ ] Add targeted tests for refresh bypass, mutation write-back/invalidation, and cached snapshots being replaced after successful server loads.

**Delivery gate:** no eager mounting of every screen and no stable release. Keep audio/media, chat subscriptions, availability/leave details, and permission-sensitive screens demand-loaded. M24's memory cache is a fast re-entry layer, not persistent storage or a replacement for server authorization.



### M25 — Cross-screen cache consistency (2026-12-03)

**Implemented on the milestone branch; Android unit/build and emulator validation are required before merge.**

- [x] Add organization-scoped invalidation for selected page snapshots across all users in that organization; do not invalidate other organizations or unrelated page keys.
- [x] Invalidate Home and Songs snapshots after song create/update/delete, practice-reference update, and tempo update.
- [x] Invalidate Home, Services, and Community overview snapshots after service plan and setlist-item mutations.
- [x] Invalidate Home and Community overview snapshots after service assignment creation, response, and removal.
- [x] Invalidate Community overview after ministry position create/update/delete and member-position assignment/removal.
- [x] Invalidate Home church and Community summary snapshots after church profile, service schedule, and announcement mutations.
- [x] Add a regression test proving organization-wide invalidation removes only the selected page keys and preserves other organizations and unrelated snapshots.
- [x] Add scoped invalidation for persisted church, event, and personal-availability snapshots, plus in-memory Community member/profile snapshots after successful relevant writes.
- [x] Keep RSVP, waitlist, reminder, attendance, and leave-request records out of these persisted snapshots; they remain server-loaded, so their mutations do not purge unrelated calendar data.
- [x] Test that snapshot invalidation runs after a successful fake backend mutation and does not run when the fake write fails; verify organization and user scoping.
- [~] Add repository mutation tests with fake data gateways; M32 introduces an injectable event-status write boundary and verifies commit/failure invalidation. Other Community write paths still need equivalent coverage.
- [~] Continue the full mutation-entry-point audit; the church, event, availability-block, membership, and profile paths above now invalidate only after success. Leave/RSVP/waitlist/reminder/attendance records are not cached by these snapshots and remain server-loaded.

**Delivery gate:** M25 covers the existing Home/Community/Songs/Services memory snapshots; M27 adds targeted persisted Community cache invalidation for church, events, and personal availability plus member/profile invalidation. The broader repository fake-gateway audit and physical-device QA remain open; no release or stable update publication is authorized.


### M26 — Community calendar cache lifecycle (2026-12-03)

**Implemented on the milestone branch; validation is pending.**

- [x] Add explicit purge operations for the persisted event and personal-availability snapshots.
- [x] Clear both Community snapshots on sign-out before handing off to the authentication flow.
- [x] Clear both Community snapshots when the active organization changes or is removed.
- [x] Keep first workspace resolution and same-organization refreshes from unnecessarily deleting usable offline snapshots.
- [x] Add unit tests for first resolution, same-organization retention, organization switch, and leaving an organization.
- [x] Preserve privacy boundaries: event snapshots still contain only published organization-wide events; availability snapshots still contain only the signed-in user's own blocks; RSVP records, team schedules, leave requests, and private reasons remain excluded.
- [x] Add Android emulator instrumentation coverage proving event and personal-availability preference entries are physically removed by sign-out cleanup.
- [ ] Verify offline behavior on a physical device after sign-out, re-authentication, and organization switching.

**Delivery gate:** M26 initially covered the two Community calendar cache stores. M30 completes persisted Community snapshot cleanup across events, personal availability, and My Church while leaving separate workspace/offline sync data intact. No stable release publication is authorized.


### M27 — Community mutation cache consistency (2026-12-03)

**Implemented on the milestone branch; Android unit/build and emulator validation are required before merge.**

- [x] Add organization-scoped invalidation for persisted My Church and Events snapshots, clearing the affected organization for all local user scopes without deleting other organizations' data.
- [x] Add user-and-organization-scoped invalidation for personal Availability month snapshots after availability block create, update, delete, and recurrence-exception writes.
- [x] Invalidate in-memory Community overview snapshots after member role changes, member removal, ownership transfer, approved join requests, and profile edits.
- [x] Keep cache invalidation after successful repository writes; a failed write leaves the existing snapshot untouched.
- [x] Preserve data minimization: RSVP, waitlist, reminder, attendance, and leave-request detail rows are not included in these persisted snapshots and remain server-loaded.
- [x] Add unit tests for organization/user key scoping, invalidator callback dispatch, and successful/failed fake mutation boundaries.
- [x] Add Android emulator instrumentation proving organization-scoped event/church invalidation, member-scoped availability invalidation, and sign-out preference cleanup physically remove the expected stored keys.
- [ ] Run physical-device checks with two or more member accounts for event edits, availability edits, role changes, profile edits, and offline re-entry.
- [ ] Complete the M26 instrumentation test that verifies SharedPreferences keys are physically removed after workspace switch and sign-out.

**Delivery gate:** no schema migration, app version bump, or stable update publication. Keep device QA and the wider repository mutation-gateway audit open.


### M28 — Bounded workspace screen-state retention (2026-12-03)

**Implemented on the milestone branch; Android unit and emulator navigation validation are required before merge.**

- [x] Wrap the active workspace destination in Compose `SaveableStateHolder` so saveable filters, text drafts, and lazy-list scroll positions return when the user revisits a destination.
- [x] Use distinct stable keys for Home, Songs, Services, Community, My Church, My Availability, Events, Shared Files, Member Profile, Team Management, Team Chat, Notifications, Profile, and Settings.
- [x] Scope state keys to authenticated user, organization, role, and destination; clear old scope keys when the user, workspace, or role changes.
- [x] Explicitly clear retained workspace screen state before sign-out.
- [x] Keep screens demand-composed; do not keep network-heavy screens, subscriptions, media players, or permission-sensitive UI mounted in the background.
- [x] Add unit tests for route priority and account/workspace/role isolation.
- [x] Add an Android emulator navigation test proving search draft and list position survive when a tab leaves composition and is reopened.
- [ ] Verify actual Home, Songs, Services, and Community scroll/filter/draft retention on a physical Android device.
- [ ] Audit screen-local state that still uses plain `remember`; only values that are safe and useful to restore should be migrated to `rememberSaveable`.
- [ ] Verify process recreation, workspace switching, role changes, and sign-out do not restore another identity's UI state.

**Delivery gate:** no eager screen mounting, no persistent cache of private page payloads, no schema migration, no app version bump, and no stable update publication.


### M30 — Complete Community snapshot privacy lifecycle (2026-12-03)

**Implemented on the milestone branch; Android unit and emulator validation are required before merge.**

- [x] Centralize clearing of persisted Events, personal Availability, and My Church snapshots in one lifecycle coordinator so sign-out and workspace cleanup cannot omit a store.
- [x] Clear all three persisted Community snapshot stores on explicit sign-out.
- [x] Clear all three stores when the authenticated account changes, even when the new account joins the same organization.
- [x] Clear all three stores when the active organization changes or the member leaves an organization.
- [x] Preserve available offline snapshots during first workspace resolution and when the account/organization scope has not changed.
- [x] Keep the existing snapshot privacy filters: published organization-wide events, only the signed-in member's availability blocks, and published organization-wide church announcements with profile and active schedules. Private leave details, restricted announcements, RSVP notes, and member activity remain excluded.
- [x] Add unit coverage for first resolution, unchanged scope, account switch, organization switch, and leaving an organization.
- [x] Add Android instrumentation verifying all three SharedPreferences stores are physically cleared by sign-out and account/workspace transitions, while first resolution preserves offline copies.
- [ ] Verify lifecycle behavior on physical devices with two signed-in accounts, organization switching, offline re-entry, and re-authentication.

**Delivery gate:** no schema migration, app version bump, release, or stable update publication. The separate offline workspace cache and sync database are not cleared by this Community-only cleanup.

### M31 — Pull-to-refresh consistency for Setlists and Team Management (2026-12-03)

**Implemented on the milestone branch; Android build and Compose regression validation are required before merge.**

- [x] Add pull-to-refresh to the Setlists overview and selected-setlist song list using the existing server reload path.
- [x] Add pull-to-refresh to Team Management while retaining its accessible manual Refresh action.
- [x] Prevent duplicate gesture refreshes and block refresh while a write is in progress.
- [x] Keep refresh state separate from initial loading so a refresh does not replace an already visible list with a full-screen loader.
- [x] Add unit coverage for idle, duplicate, and save-in-progress refresh gating.
- [ ] Verify pull gestures on compact and large Android devices, including empty lists, error states, and nested list scrolling.

**Delivery gate:** no schema migration, app version bump, release, or stable update publication. Preserve the existing filter, scroll, and saveable screen-state behavior.

### M32 — Community event mutation gateway verification (2026-12-03)

**Implemented on the milestone branch; Android unit/build and Community SQL/RLS validation are required before merge.**

- [x] Extract event status writes behind an injectable, suspendable mutation gateway used by the production Community repository.
- [x] Keep the production gateway bound to the existing Supabase `church_events` update filtered by both event ID and organization ID.
- [x] Centralize allowed-status validation and invalidate the target organization's Events snapshots only after the remote write returns successfully.
- [x] Add fake-gateway tests proving commit-before-invalidation ordering, failure propagation without invalidation, invalid-status rejection before a write, and blank-organization invalidation safety.
- [~] Extend fake-gateway coverage: M33 adds ministry-position create/update/delete; event create/edit, church profile/schedule/announcement writes, availability mutations, and member/role/ownership RPCs remain open.
- [ ] Add repository-level tests for RLS-scoped zero-row updates/deletes and ensure UI success is not reported when no authorized row was changed.

**Delivery gate:** no schema migration, production data change, app version bump, stable update publication, or release. Existing Supabase filters and RLS remain authoritative.


### M33 — Team Management ministry-position mutation boundaries (2026-12-04)

**Implemented on the milestone branch; Android unit/build and Community SQL/RLS validation are required before merge.**

- [x] Extract ministry-position create/update/delete writes behind an injectable suspendable gateway used by the production Team Management repository.
- [x] Preserve organization-scoped update/delete filters; require a returned row for update/delete so an RLS-filtered zero-row mutation is surfaced as a failure.
- [x] Invalidate the Community overview snapshot only after the corresponding write succeeds.
- [x] Add fake-gateway tests for create/update/delete commit ordering, failed-write propagation without invalidation, blank organization rejection, and blank position-ID rejection.
- [ ] Extend the same gateway pattern to member role/removal/ownership RPCs and member-position assignment/removal.
- [ ] Add repository-level integration coverage for RLS-scoped zero-row writes and physical-device checks for administrator/member role behavior.

**Delivery gate:** no schema migration, production data change, app version bump, stable update publication, or release. Keep server-side RLS authoritative and preserve the existing Team Management UI.


### M34 — Team Management member, ownership, and assignment mutation boundaries (2026-12-04)

**Implemented on the milestone branch; Android unit/build, emulator, and Community SQL/RLS validation are required before merge.**

- [x] Route member role changes, member removal, ownership transfer, and member ministry-position assignment/removal through an injectable mutation coordinator.
- [x] Validate organization/member/position identities before remote writes.
- [x] Preserve the existing Supabase RPCs and organization-scoped RLS-backed table operations; no client-side authorization is introduced.
- [x] Invalidate Community, shared-file permission, and ownership-related caches only after successful writes.
- [x] Require a returned assignment row for removal so an RLS-filtered zero-row delete is not reported as success.
- [x] Add fake-gateway tests for successful operation ordering, failure propagation, invalid identities, and cache invalidation behavior.
- [ ] Verify the existing member-management RPCs raise on unauthorized/no-op outcomes; add server-side affected-row acknowledgement only if current function behavior permits silent no-ops.
- [ ] Add repository-level integration coverage for RLS-scoped writes and complete physical-device role/ownership QA.

**Delivery gate:** no schema migration, production data change, app version bump, stable update publication, or release. Keep existing server-side RPC authorization and RLS authoritative.


### M37 — Availability Conflict Intelligence (2026-12-04)

**Implemented on the milestone branch; validation is pending.**

- [x] Expand weekly recurring busy/unavailable blocks into actual future conflict windows using the block's time zone.
- [x] Support weekly RRULE day selection, interval, count, and until boundaries with a bounded expansion window.
- [x] Respect partial-day leave start/end times instead of treating every partial-day request as a full-day conflict.
- [x] Preserve half-open interval semantics so adjacent commitments do not produce false conflicts.
- [x] Keep conflict analysis scoped to the signed-in member's own blocks and leave requests.
- [x] Keep leave reasons, notes, handoff notes, and reviewer notes out of conflict labels.
- [x] Add regression tests for future weekly recurrence, interval/until handling, and partial-day leave windows.
- [x] Confirm the existing My Availability screen consumes the conflict engine and surfaces affected service/rehearsal/event commitments in its selected-date commitment summary.
- [ ] Add end-to-end verification for recurring blocks across daylight-saving transitions and real commitment feeds.

**Delivery gate:** no schema migration, production data change, app version bump, stable update publication, or release.


### M38 — My Availability calendar recurrence parity (2026-12-04)

**Implemented on the milestone branch; Android unit/build and Community SQL/RLS validation are required before merge.**

- [x] Replace the calendar's one-day-only weekly recurrence loop with the shared timezone-aware recurrence engine used by availability conflict analysis.
- [x] Render weekly BYDAY and INTERVAL occurrences consistently in the month calendar.
- [x] Apply per-occurrence skip and replacement exceptions using the block's local timezone.
- [x] Preserve non-recurring blocks that overlap the displayed month, including blocks crossing a month boundary.
- [x] Add projection tests for BYDAY/INTERVAL, skip/replace exceptions, and month-boundary behavior.
- [ ] Verify long-running weekly series older than the recurrence engine's bounded expansion window and daylight-saving transitions on physical devices.
- [ ] Verify recurrence edits and exception changes refresh the displayed month without stale occurrences.

**Delivery gate:** no schema migration, production data change, app version bump, stable update publication, or release. Keep the existing month/agenda UI and server-side RLS unchanged.


### M39 — Multi-day availability calendar accuracy (2026-12-04)

**Implemented on the milestone branch; Android unit/build, emulator, and Community SQL/RLS validation are required before merge.**

- [x] Project availability occurrences by interval overlap with the displayed month, rather than requiring the occurrence start date to fall inside the month.
- [x] Preserve the occurrence's original start date for resolving skip/replacement exceptions.
- [x] Include non-recurring blocks that begin in the previous month and continue into the visible month.
- [x] Include recurring multi-day occurrences that begin before the visible month and overlap it.
- [x] Add regression tests for previous-month overlap and recurring multi-day occurrences.
- [ ] Verify month-boundary rendering and continuation-day labels in Compose emulator/device tests.

**Delivery gate:** no schema migration, production data change, app version bump, stable update publication, or release. Keep the existing calendar layout and server-side RLS unchanged.


### M40 — Leave-request mutation owner invalidation (2026-12-04)

**Integrated on a fresh branch from current main; validation is required before merge.**

- [x] Route leave-request draft creation/edit/delete, submission, withdrawal, and leader review through a mutation coordinator.
- [x] Require affected rows for backend transitions so stale or RLS-filtered zero-row writes fail visibly.
- [x] Keep owner, organization, and expected-status filters on member transitions; require pending status for leader review.
- [x] Return the reviewed request owner's ID from the confirmed backend row and invalidate that owner's availability snapshot—not the reviewer's.
- [x] Preserve draft reason as optional while requiring a reason for submission.
- [x] Add unit coverage for successful lifecycle ordering, failures, invalid inputs, and correct owner cache invalidation.
- [ ] Run Android unit tests, debug APK build, Compose emulator tests, and Community SQL/RLS validation.

**Delivery gate:** no schema migration, production data change, app version bump, stable update publication, or release.


### M41 — Personal availability mutation integration and acknowledgement (2026-12-04)

**Integrated on top of M40; validation is required before merge.**
- [x] Port the personal availability mutation coordinator onto current main without merging stale M35/M36 branch history.
- [x] Route availability block create/update/delete and recurrence-exception writes through the coordinator.
- [x] Require returned rows for block creation and recurrence-exception creation, in addition to existing update/delete affected-row checks.
- [x] Preserve organization/user filters for block update/delete and keep cache invalidation scoped to the signed-in member after acknowledged writes.
- [x] Add regression coverage for create/exception zero-row acknowledgements, failed writes, invalid identities, and cache invalidation ordering.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS validation (PR #107 workflow run 47260956957 passed).
- [ ] Verify recurring availability edit/exception refresh behavior on physical Android devices.

**Delivery gate:** no schema migration, production data change, app version bump, stable update publication, or release. Keep server-side RLS authoritative.



### M42 — Availability exception and leave lifecycle RLS regression coverage (2026-12-04)

- [x] Add real authenticated-role tests proving members can create and read recurrence exceptions only for their own availability series.
- [x] Verify cross-member series access and owner-identity spoofing are rejected by RLS.
- [x] Verify invalid replacement intervals and duplicate per-date exceptions are rejected by database constraints.
- [x] Verify a member can submit their own saved leave draft and withdraw their submitted request.
- [x] Verify a withdrawn leave request cannot be edited by its owner.
- [x] Run the Community SQL/RLS workflow and Android unit/debug/emulator validation before merge (workflow run 47263232969 passed).
- [x] Confirm no migration is required; this milestone is regression coverage for existing policies and constraints.

**Delivery gate:** no production data changes, app version bump, stable update publication, or release.


### M43 — Church event calendar interval accuracy (2026-12-04)

- [x] Project one-off events into calendar windows using half-open interval overlap, including events that begin before the visible window.
- [x] Expand weekly recurring occurrences from the prior event-local dates needed to include multi-day overlap.
- [x] Preserve recurring event wall-clock start/end times in the event timezone across daylight-saving transitions.
- [x] Expand month-view occurrences across the entire 42-cell calendar grid and count an event on every local date it overlaps.
- [x] Keep active multi-day events in Upcoming until their interval ends; use the next weekly occurrence rather than the original series start for recurring-event date filters.
- [x] Keep exclusive end timestamps from creating an extra event day at midnight; ignore invalid intervals and reversed windows.
- [x] Add regression tests for one-off/weekly multi-day overlap, active/upcoming and past filters, DST, midnight boundaries, invalid intervals, and reversed windows.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS validation (workflow run 47265497254 passed; test-channel update verification passed and stable publishing was skipped).
**Delivery gate:** no database migration, production data change, app version bump, stable update publication, or release.


### M44 — My Church ministry-aware member directory (2026-12-04)

- [x] Reuse the existing organization-scoped Team Directory rules rather than introducing another membership query or duplicating Team Management.
- [x] Search My Church member previews by display name, user-facing app role, and assigned ministry position.
- [x] Combine the existing All / Leaders / Members grouping with a ministry-position filter.
- [x] Show each listed member's assigned ministry positions and display the Guest label for legacy viewer accounts.
- [x] Add unit coverage for combined group/ministry filters and role/ministry search.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS validation (PR #111 workflow run 47266742511 passed; debug APK and isolated test-channel update were verified).

**Delivery gate:** no schema migration, production data change, app version bump, stable update publication, or release.


### M45 — My Availability visible-window data parity (2026-12-04)

- [x] Derive the actual half-open visible date window for Month (42-cell grid), Week (Monday–Sunday), and Agenda (14 days) views.
- [x] Load organization-scoped availability blocks using the active view's date window instead of always querying the selected month.
- [x] Load recurrence exceptions far enough before the visible window to cover long multi-day occurrences that began earlier.
- [x] Project weekly occurrences and skip/replace exceptions into arbitrary date windows while preserving block timezones and exclusive-end semantics.
- [x] Group blocks by local date over arbitrary windows so week/agenda views can include dates in adjacent months.
- [x] Key personal-only offline snapshots by the visible date window; keep team data, leave details, and exception data out of the persisted personal cache.
- [x] Add regression tests for cross-month week projection, prior-month recurring occurrences and exceptions, exclusive boundaries, and reversed windows.
- [x] Add regression coverage for weekly series older than 740 days and verify that `COUNT` remains accurate when expansion jumps forward to the visible window.
- [x] Apply and test replacement exceptions whose original recurring occurrence falls just before the visible window but whose replacement interval moves into it.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS validation (PR #112 workflow run 47270172793 passed; debug APK and isolated test-update publication verified; stable publisher skipped).

**Delivery gate:** no schema migration, production data change, app version bump, stable update publication, or release.


### M46 — My Church mutation acknowledgement and cache consistency (2026-12-04)

- [x] Route church profile create/update, contact create/update/deactivate, service schedule create/update/deactivate, and announcement create/update through an injectable mutation gateway.
- [x] Require an acknowledged returned row for inserts, updates, and soft deletes so RLS-filtered zero-row writes cannot be reported as successful.
- [x] Preserve organization-scoped filters for all row updates and deactivations; Supabase RLS remains the authorization boundary. Add a narrow policy allowing leaders to read inactive contacts in their organization so soft-delete UPDATE ... RETURNING can acknowledge the affected row; regular members still cannot read inactive contacts.
- [x] Validate profile/contact limits, schedule weekday/time/timezone rules, and announcement audience/status/publication-expiry ranges before remote writes.
- [x] Invalidate the organization church snapshot and only the affected Home/Services/Community memory pages after successful writes; include contact changes in cache invalidation.
- [x] Add fake-gateway tests for all six write paths, invalid inputs, zero-row acknowledgements, backend failures, and invalidation ordering.
- [x] Add a Community RLS regression proving a leader's contact soft-delete returns its changed row while ordinary members cannot read inactive contacts.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS validation on the latest M46 branch head (PR #113 workflow run 47283920458 passed all jobs; stable publisher was skipped).

**Delivery gate:** one narrow RLS policy migration only; no table-shape migration, production data change, app version bump, stable update publication, or release. Do not change existing organization scoping or widen ordinary member visibility.

### M47 — Worship, Studio chord charts, rehearsal stage, and collaboration polish (2026-12-04)

- [x] Consolidate the four core bottom-navigation destinations as **Home · Worship · Studio · Community**. Worship contains Songs & setlists and Services behind one in-section switcher; Studio contains Chord charts and shared Files. The centered add action changes between Song, Setlist, and Service according to the active section.
- [x] Add interactive guitar and piano chord charts with 12 chromatic root notes, sharp/flat spelling, common triads, suspended/diminished/augmented, sixth, seventh, ninth, eleventh, thirteenth, and altered chord qualities; generate up to six playable guitar voicings and distinct piano inversions that move notes on the keyboard.
- [x] Keep the song title/actions, performance settings, colored section chips, and reference audio in sticky chart headers while scrolling; reuse the existing reference MP3 player and A/B looping controls.
- [x] Restrict Live Stage to rehearsal details. Scheduling/editing a rehearsal includes a Reference setlist selector that reuses the existing organization-scoped service-plan run sheet; stage playback loads that plan's ordered items and is hidden when no reference items are available. No separate `song_setlists` foreign key or production migration was added.
- [x] Match chat controls more closely to the supplied reference: hide the signed-in user's avatar, retain other members' avatars, use ❤️ 😆 😮 😢 😡 👍 as quick reactions, keep the full emoji picker, and show a long-press Reply / Copy / Delete (own messages only) / More action sheet.
- [x] Replace the long What's New release history prompt with a compact five-highlight modal and Dismiss action; show an unread dot on the notifications bell until the prompt is dismissed.
- [x] Mark existing unread notifications as viewed when the notification center opens, remove individual Mark read buttons, and use compact notification rows with concise date/time labels.
- [x] Add unit tests for 12 root spellings, common/altered chord extensions, bounded guitar voicings with defining tones retained, and distinct piano triad/seventh inversions.
- [x] Run Android unit tests, debug APK assembly, all 20 Compose workspace navigation emulator tests, Community SQL/RLS/pgTAP validation, isolated update-publisher tests, and pull-request test update publication on M47 PR #114 (workflow run 47287383099 passed; stable update publication was skipped).
- [ ] Verify chord charts on a physical phone, including root/flat toggling, six-variation limits, keyboard/fretboard scaling, and accessibility.
- [ ] Verify rehearsal reference setlists, rehearsal-only Live Stage, chat long-press/copy/reaction behavior, What's New unread dot, and notification auto-read on a physical Android device.

**Delivery gate:** no schema migration, production data change, app version bump, stable update publication, or release. Preserve current organization-scoped data, existing song/service/rehearsal schemas, notification recipient RLS, and offline response queues.


### M48 — Event mutation acknowledgement and cache consistency (2026-12-06)

**Merged to `main` in PR #115; Android CI and Community SQL/RLS validation passed.**

- [x] Route event creation, editing, publish/cancel/archive status changes, and RSVP creation/update through one injectable mutation boundary.
- [x] Require PostgREST-returned rows for event inserts and filtered updates; zero-row/RLS-filtered writes now fail visibly instead of being treated as success.
- [x] Keep organization, event, and member filters on RSVP updates; validate event identity, audience, status, capacity, timezone, and event time range before the backend write.
- [x] Invalidate organization event snapshots only after an acknowledged event create/update/status write. RSVP writes do not clear the event-list snapshot because RSVP rows are not part of that cached projection.
- [x] Add fake-gateway regression coverage for create/update/status/RSVP acknowledgements, zero-row responses, invalid inputs, normalized RSVP notes, and cache invalidation ordering.
- [x] Run Android unit tests, debug APK assembly, workspace navigation Compose emulator tests, and Community SQL/RLS workflow (PR #115 workflow run 47628418413 passed all jobs; isolated pull-request test update publication passed and stable publishing was skipped).

**Delivery gate:** no schema migration, RLS policy change, production data change, app version bump, stable update publication, or release. Existing RLS remains the authorization boundary.


### M49 — Privacy-aware availability response coverage across the visible calendar window (2026-12-06)

**Implemented on `feat/unityhub-m49-availability-coverage`; PR #116 workflow #1020 passed all automated gates.**

- [x] Add a pure coverage projection for each date in the active Month (42-day grid), Week, or Agenda window.
- [x] Count each organization member at most once per date for response coverage, regardless of how many availability blocks they created.
- [x] Keep separate per-state unique-member counts while calculating overall response coverage from unique member-days, avoiding double-counting people with multiple status blocks.
- [x] Add member, ministry, and search scope to the leader coverage summary while keeping the status filter from hiding other states in the summary.
- [x] Label the remainder as **No visible response**, not as unavailable; private blocks and their reasons remain undisclosed and are never inferred.
- [x] Make each date in the horizontal coverage strip select that date in the existing calendar.
- [x] Add regression tests for duplicate blocks, mixed statuses, private/unshared data, scoped member denominators, empty dates, and invalid ranges.
- [x] Run Android unit tests, debug APK assembly, workspace navigation Compose emulator tests, and Community SQL/RLS workflow on this milestone branch (PR #116 workflow #1020 / run 47631099720 passed; debug APK upload and isolated test-channel publication passed; stable publisher was skipped).

**Delivery gate:** no schema migration, RLS policy change, production data change, app version bump, stable update publication, or release. Coverage is derived only from availability rows already visible through the signed-in leader's existing RLS access.


### M50 — Service planning write acknowledgement and cache consistency (2026-12-06)

**Implemented on `feat/unityhub-m50-service-write-integrity`; PR #117 workflow #47632589018 passed all automated gates.**

- [x] Centralize service-plan create/update/status writes behind an injectable mutation coordinator and require returned PostgREST rows.
- [x] Require acknowledged rows for run-sheet song/custom-item inserts, setlist imports/copies, item edits, item deletes, and both halves of item reordering.
- [x] Invalidate organization service snapshots only after acknowledged writes; if a reorder's first update succeeds but its second fails, invalidate the potentially partially changed snapshot before propagating the failure.
- [x] Require returned rows for assignment creation, response updates, and assignment removal; preserve organization, service, and member filters.
- [x] Invalidate Home, service-planning, and Community snapshots after acknowledged assignment changes; keep zero-row responses from being reported as success.
- [x] Add fake-gateway regression tests for create/update/status, batch item inserts, item edits/deletes, partial reorder failure, assignment creation/responses/removal, and invalidation ordering.
- [x] Run Android unit tests, debug APK assembly, workspace navigation Compose emulator tests, and Community SQL/RLS workflow on this milestone branch (PR #117 workflow #47632589018 passed; debug APK upload and isolated pull-request test-update publication passed; stable publisher was skipped).

**Delivery gate:** no schema migration, RLS policy change, production data change, app version bump, stable update publication, or release. Existing service-plan, run-sheet, assignment, organization-scoping, and RLS contracts remain unchanged.


### M51 — Rehearsal and roster write acknowledgement (2026-12-06)

**Merged to `main` in PR #118; Android CI and Community SQL/RLS validation passed.**

- [x] Centralize rehearsal create/update/status/delete, team roster synchronization, availability responses, and attendance marking behind an injectable mutation coordinator.
- [x] Require returned rehearsal and assignment rows for inserts and filtered updates/deletes; zero-row/RLS-filtered mutations fail instead of appearing successful.
- [x] Keep organization, rehearsal, member, and assignment filters on all writes; do not alter existing RLS policies or offline response queues.
- [x] Handle the two-request rehearsal-create/roster flow with a best-effort parent rollback; invalidate snapshots if rollback cannot be confirmed.
- [x] Invalidate Home, service-planning, and Community snapshots after acknowledged rehearsal changes, including when roster synchronization partially fails after the rehearsal row has committed.
- [x] Add fake-gateway regression tests for create/roster acknowledgement and rollback, update and partial roster failure, status/delete zero-row outcomes, member response matching, attendance acknowledgement, and cache invalidation.
- [x] Run Android unit tests, debug APK assembly, workspace navigation Compose emulator tests, Community SQL/RLS, isolated update-publisher tests, and pull-request test-channel publication on PR #118 (workflow run 47633928298 passed all jobs; stable publishing was skipped).

**Delivery gate:** no schema migration, RLS policy change, production data change, app version bump, stable update publication, or release. Preserve rehearsal and assignment table shapes, organization scoping, and the existing offline availability-response queue.

### M52 — My Church member directory avatars (2026-12-06)

**Merged to `main` in PR #119; Android, Compose emulator, and Community SQL/RLS validation passed in workflow #47635699800.**

- [x] Reuse the existing organization member directory's `avatarPath` rather than adding a duplicate profile query or storing duplicate member data.
- [x] Resolve saved profile-media paths through the existing `AccountRepository.publicMediaUrl` helper.
- [x] Display a compact `UnityHubAvatar` beside each member in the My Church preview list; use the member's initials when no avatar is saved.
- [x] Preserve the existing member-row profile navigation, app-role label, ministry-position labels, directory filters, and organization scope.
- [x] Add unit tests for two-name initials, extra whitespace, single-name fallback, and blank names.
- [x] Run Android unit tests, debug APK assembly, workspace navigation Compose emulator tests, and Community SQL/RLS validation on PR #119 (workflow run 47635699800 passed all jobs; debug APK and Compose emulator tests passed; stable update publication was skipped).

**Delivery gate:** no schema migration, RLS policy change, production data change, app version bump, stable update publication, or release. Continue to use the existing profile-media bucket and organization-scoped member directory data.


### M53 — My Church announcement expiry management (2026-12-06)

**Merged to `main` in PR #120; Android, Compose emulator, isolated test-channel publisher, and Community SQL/RLS validation passed in workflow #47637459727.**

- [x] Add an expiry-date picker to the existing leader announcement editor, with an explicit clear/no-expiry action.
- [x] Treat the selected date as inclusive and store the exclusive start of the following local day in `expires_at`, preserving the full selected date in the selected device timezone.
- [x] Restore the selected local expiry date when editing an existing announcement and show its expiry date in the My Church announcement list.
- [x] Hide expired announcements from ordinary member views, including previously cached offline snapshots and notification deep links; retain expired announcements for leaders to moderate.
- [x] Preserve the original `publish_at` when editing an already-published announcement so edits do not emit duplicate publication notifications.
- [x] Add unit tests for timezone conversion, DST boundaries, inclusive date round-tripping, exclusive expiry boundaries, and invalid expiry ordering.
- [x] Add Community RLS behavior tests proving members cannot read expired announcements while church leaders retain access for moderation.
- [x] Run Android unit tests, debug APK assembly, workspace navigation Compose emulator tests, isolated update-publisher tests, pull-request test-channel publication, and Community SQL/RLS validation (PR #120 workflow #47637459727 passed all automated gates; stable publishing was skipped).

**Delivery gate:** no schema migration, production data change, app version bump, stable update publication, or release. Reuse the existing `expires_at` column, existing announcement audience policies, and existing notification trigger; do not introduce scheduled publication or a client-side authorization substitute.

### M54 — Event interaction write integrity (2026-12-06)

**Merged to `main` in PR #121; Android, Compose emulator, updater, and Community SQL/RLS validation passed in workflow #47640193026.**

- [x] Route event waitlist join/accept/leave, attendee check-in/undo, and personal event reminder create/remove through the existing injectable event mutation boundary.
- [x] Require returned PostgREST rows for inserts, filtered updates, and deletes; zero-row/RLS-filtered operations fail visibly rather than reporting success.
- [x] Preserve organization, event, and member filters; keep expired waitlist offers ineligible for acceptance and leave server-enforced RLS as the authorization boundary.
- [x] Validate user/event identities, check-in actor, check-in note length, and supported reminder intervals before any remote write.
- [x] Keep waitlist, attendance, and reminder details out of the event-list snapshot; these records remain fetched when event details open, so ancillary writes do not invalidate unrelated list data.
- [x] Add fake-gateway tests for all seven write paths, successful acknowledgement, zero-row failures, invalid inputs, note normalization, and no unnecessary event-cache invalidation.
- [x] Extend Community RLS behavior tests proving regular members can manage only their own reminders, cannot self-authorize attendance, and church administrators can check in and undo attendee records.
- [x] Run Android unit tests, debug APK assembly, workspace navigation Compose emulator tests, isolated update-publisher tests, pull-request test-channel publication, and Community SQL/RLS validation on PR #121 (workflow #47640193026 passed all required jobs; stable publishing was skipped).

**Delivery gate:** no schema migration, RLS policy change, production data change, app version bump, stable update publication, or release. Reuse the existing event waitlist, attendance, reminder tables, organization scoping, and policies.

### M55 — Leave-request impact and history (2026-12-06)

**Merged to `main` in PR #122; Android, Compose emulator, and Community SQL/RLS validation passed in workflow #47655752773.**

- [x] Project the signed-in member's eligible service assignments, service role labels, accepted/invited rehearsals, and published Going/Maybe or organizer events into the full inclusive leave date range.
- [x] Include multi-day event overlaps and separate weekly recurring-event occurrences; clamp displayed occurrence dates to the requested leave window.
- [x] Show each impact row's local date/date span and commitment response or role state, and summarize the unique commitments selected for handoff.
- [x] Restore saved `affected_commitment_ids` when reopening a draft; report previously selected IDs that are no longer present in the current schedule rather than silently discarding them.
- [x] Scope the private leave editor, reason, notes, handoff text, affected IDs, and reviewer note to the active user and organization so saveable state is not reused after an identity/workspace switch.
- [x] Add All / Open / History filters to owner and permitted leader views; show submitted and reviewed timestamps in the request's timezone while preserving existing RLS privacy for draft, reason, and reviewer-note visibility.
- [x] Add pure projection tests for inclusive boundaries, multi-day overlaps, recurring occurrences, duplicate rows, deterministic ordering, reversed ranges, and saved-ID restoration.
- [x] Run Android unit tests, debug APK assembly, workspace navigation Compose emulator tests, isolated update-publisher tests, pull-request test-channel publication, and Community SQL/RLS validation (PR #122 workflow #47655752773 passed; stable publishing was skipped).

**Delivery gate:** no schema migration, RLS policy change, production data change, app version bump, stable update publication, or release. Reuse existing leave-request fields and policies. Do not auto-decline service assignments or remove rehearsal members; approved-request cancellation remains unavailable until its RLS/business rule is designed and validated.

### M56 — Community hub quick-access navigation polish (2026-12-06)

**Merged to `main` in PR #123; Android and Community SQL/RLS workflow #47658519856 passed.**

- [x] Surface **My Church**, **My Availability**, and **Events** as three compact, clearly labeled quick-access actions near the top of the Community hub.
- [x] Group **Team**, **Team Chat**, **Shared files**, and **My Profile** under a secondary **People and resources** section.
- [x] Reuse existing UnityHub surface cards, Material 3 typography, semantic primary colors, and minimum touch-target sizing; no new visual theme or navigation destination.
- [x] Preserve all existing destination callbacks, Community data loading, cache behavior, organization scope, role permissions, and backend contracts.
- [x] Add a Compose UI test for the three quick-access labels and click callbacks.
- [x] Run Android unit tests, debug APK assembly, workspace Compose UI tests, and APK artifact upload on PR #123 (workflow #47658519856 passed; stable publishing was skipped).

**Delivery gate:** UI-only change. No schema migration, RLS change, production data change, app version bump, stable update publication, or release. Complete physical-device checks for compact widths, 1.3x–2.0x font scale, TalkBack, and navigation gestures before marking the UI polish fully validated.

### M57 — Full-screen Community event editor (2026-12-06)

**Merged to `main` in PR #124; Android and Community SQL/RLS workflow #47659540402 passed.**

- [x] Add a reusable full-screen Community editor shell with a fixed title/header, scrollable content area, and persistent Close / primary action footer.
- [x] Keep the footer responsive to the Android IME and navigation-bar insets; disable dismissal while a save or banner upload is active.
- [x] Convert Events create/edit from a height-constrained AlertDialog into the full-screen editor.
- [x] Organize event details into labeled sections for event information, date/location, capacity/recurrence, banner, related services/rehearsals, and audience.
- [x] Make text fields use the available screen width and keep related-item chips horizontally scrollable on narrow phones.
- [x] Keep the existing event create/update validations, draft behavior, recurrence semantics, banner upload, linked item IDs, audience values, repository calls, cache invalidation, and organization/RLS boundaries unchanged.
- [x] Keep validation and save/upload errors visible within the editor instead of requiring the user to leave the form to see the error.
- [x] Add Compose UI tests for sticky action availability during form scrolling and the close callback.
- [x] Run Android unit tests, debug APK assembly, workspace Compose UI tests, Community SQL/RLS validation, and APK artifact upload on PR #124 (workflow #47659540402 passed; stable publishing was skipped).

**Delivery gate:** UI-only presentation change. No schema migration, RLS change, production data change, app version bump, stable update publication, or release. Physically verify date/time keyboard behavior, scrolling, banner selection/upload, TalkBack focus order, and compact-phone/1.3x–2.0x font layouts. Event details and My Church / leave-request editors remain candidates for subsequent full-screen conversions.



### M58 — Shared month-calendar grid (2026-12-06)

**Implemented on `feat/shared-calendar-month-grid-m58`; validation pending.**

- [x] Add a feature-neutral Compose month-grid component with a Monday-first 42-date projection, six consistent week rows, weekday labels, selected/today/adjacent-month states, and accessible date descriptions.
- [x] Reuse the same month-grid UI in My Availability, Church Events, Service Planning, and Rehearsal Management.
- [x] Keep feature-specific data projections and semantics intact: availability status dots, event counts, service status markers/legend, and rehearsal status markers/legend remain owned by their screens.
- [x] Align Services and Rehearsals to the shared 42-date window so the final adjacent-month week cannot render without its corresponding date data.
- [x] Keep date selection connected to each screen's existing selected-date and displayed-month state; selecting an adjacent-month date moves the calendar to that month.
- [x] Add unit tests for six-week Monday-first dates, leap-year February, and duplicate-free date generation; add Compose coverage for accessible date labels and adjacent-month selection.
- [x] Run Android unit tests and debug APK assembly, workspace Compose UI tests, Community SQL/RLS validation, APK and Gradle Wrapper artifact uploads, and isolated test-update publishing on PR #125 (workflow #47662563949 passed; stable publishing was skipped).

**Delivery gate:** UI/presentation and date-projection reuse only. No schema migration, RLS change, production data change, app version bump, stable update publication, or release. Verify touch targets and small-screen/large-font behavior on a physical device; keep week/agenda behavior and feature-specific legends unchanged.

### M59 — Animated skeleton loading and progressive disclosure (2026-12-07)

**Implemented on `feat/animated-skeleton-progressive-disclosure-m59`; Android CI validation pending.**

- [x] Add one shared, theme-aware animated shimmer primitive with content-shaped variants for Songs, Setlists, Services, and Community.
- [x] Replace initial full-screen loading spinners on the Songs, Setlists, and Service Planning lists with layout-matched skeleton placeholders; show a Community overview skeleton below its immediately available quick-access destinations.
- [x] Keep cached song, service, and Community snapshot content visible during refreshes rather than replacing it with loading UI; retain pull-to-refresh and offline fallback behavior.
- [x] Keep one meaningful accessibility loading announcement per skeleton and remove decorative placeholder blocks from TalkBack traversal.
- [x] Progressively disclose song category/sort controls, setlist filters/sort, service status filters, ministry coverage beyond the first three positions, participation detail, and upcoming services beyond the first two.
- [x] Keep search, core view switching, primary actions, quick-access destinations, and currently selected filter state available without opening secondary controls.
- [x] Add an Android Compose UI test that verifies the four skeleton variants expose their accessible loading announcements.
- [x] Update the UI/UX checklist with skeleton loading, cache-preserving refresh, and progressive-disclosure guidance.
- [ ] Run Android unit tests, debug APK assembly, Compose emulator tests (including the new skeleton test), and required repository workflows on the pull request.
- [ ] Verify shimmer smoothness, TalkBack announcement timing, reduced-motion expectations, 1.3x–2.0x font scale, narrow screens, and refresh-state clarity on a physical Android device.

**Delivery gate:** UI-only change. No schema migration, RLS policy change, production data change, app version bump, stable update publication, or release. Existing repository/cache contracts, offline behavior, permissions, and navigation destinations remain unchanged.

### M60 — Contextual empty states and primary next actions (2026-12-07)

**Implemented on `feat/animated-skeleton-progressive-disclosure-m59`; Android workflow validation pending.**

- [x] Make shared empty-state titles accessible headings while retaining one optional, clearly labeled primary action.
- [x] Add a permission-aware **Create service** action when a workspace has no planned services.
- [x] Add **Create event** for a genuinely empty church event list and **Clear filters** when the current filters hide existing events.
- [x] Add **Add availability** and **Request leave** actions for empty personal schedule and leave-request views; keep offline-unavailable leave data non-actionable.
- [x] Add context-sensitive My Church actions for service schedules, church contacts, and announcements; show **Clear filters** when member filters return no matches.
- [x] Add **Upload file** to the empty shared-files state and **Clear filters** to no-result file searches; avoid duplicating the top upload action.
- [x] Add **Add ministry position** when a team has no positions and the current role is permitted to manage them.
- [x] Add **Add song** / **View all songs** / **Clear filters** in the song library and **Add songs** / **Clear filters** in setlists, respecting existing edit permissions.
- [x] Keep first-use create actions in the empty state rather than duplicating the same primary action in the section header.
- [x] Add Compose coverage proving an empty-state primary action is displayed and invokes its callback exactly once.
- [x] Update the UI/UX checklist with one-action-per-empty-state guidance.
- [ ] Run Android unit tests, debug APK assembly, full Compose emulator tests, and required workflow gates on the pull request.
- [ ] Verify contextual actions on compact devices, at 1.3x–2.0x font scale, with TalkBack and all four app roles on a physical Android device.

**Delivery gate:** UI-only change. No database schema, RLS policy, production data, role-permission, app-version, stable-update, or release changes. Existing repository actions and destination callbacks remain authoritative; no new permissions are granted by the empty-state UI.


### M61 — Undo/redo and recently changed affordances (2026-12-07)

**Implemented on `feat/animated-skeleton-progressive-disclosure-m59`; Android CI validation pending.**

- [x] Add one shared, screen-scoped undo/redo controller with a bounded 20-action history, separate Undo and Redo stacks, and failure-safe recovery.
- [x] Add the reusable **Recently changed** surface with accessible Undo/Redo actions and inline failure feedback.
- [x] Record confirmed setlist song reorders, arrangement-note edits, and song removals; restore removed song snapshots with their original row identity and position.
- [x] Record confirmed service run-sheet reorder, item duration/notes edits, and item removal; restore removed item snapshots with their original identity and position.
- [x] Make setlist/service restoration and full-order replay idempotent so a retry converges after a partially acknowledged backend write; invalidate history rather than corrupting it if an overlapping edit occurs.
- [x] Record edits to existing church announcements with complete prior/current content, audience, publication status, pin, expiry and attachment snapshots.
- [x] Keep undo history local to the selected setlist, service plan or church workspace; do not persist history across accounts, workspaces or app sessions.
- [x] Keep failed writes out of history; retain failed undo/redo entries and show the backend error so the user can retry.
- [x] Add unit coverage for undo/redo, redo-stack invalidation, bounded history, failed undo and overlapping-write safety; add Compose coverage for the action bar.
- [ ] Run Android unit tests, debug APK assembly, full Compose emulator tests, and required repository workflow gates on the PR.
- [ ] Verify undo/redo feedback, screen-reader labels, rapid repeated actions, offline behavior and large font scales on a physical Android device.

**Delivery gate:** UI/editor behavior only. No schema migration, RLS policy change, production data change, role-permission change, app version bump, stable update publication, or release. Inverse mutations continue through the existing repository authorization/RLS boundary; history is in-memory and scoped to the currently open editor.


### M62 — Respect system reduced-motion settings (2026-12-07)

**Implemented on `feat/reduced-motion-skeleton-accessibility-m62`; CI validation pending.**

- [x] Read Android's system animator-enabled state before animating shared loading skeletons.
- [x] Render a stable, non-shimmering placeholder when system animations are disabled; retain the existing theme-aware shimmer when enabled.
- [x] Preserve the single TalkBack loading announcement and keep decorative skeleton blocks excluded from accessibility traversal.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and repository workflow gates.
- [ ] Verify both system animation states, TalkBack, compact widths, and 1.3x–2.0x font scales on a physical Android device.

**Delivery gate:** Presentation-only accessibility improvement. No schema migration, RLS change, production data change, permission change, app version bump, stable update publication, or release.


### M63 — Adaptive workspace content canvas (2026-12-07)

**Implemented on `feat/adaptive-workspace-content-m63-v2`; CI validation pending.**

- [x] Add a reusable Scaffold-aware adaptive content frame for workspace destinations.
- [x] Keep phone layouts edge-to-edge and center content on wide displays.
- [x] Cap the readable workspace canvas at 960dp while keeping the app bar and bottom navigation full-width.
- [x] Add unit coverage for compact, medium, wide, and invalid width calculations.
- [x] Add Compose layout coverage for compact-phone and wide-tablet content bounds.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and repository workflow gates.
- [ ] Manually verify portrait/landscape, split-screen, large font scales, and nested calendar/list scrolling on physical devices.

**Delivery gate:** Layout-only change. No schema migration, RLS change, production data change, permission change, app version bump, stable update publication, or release.


### M64 — Navigation chrome consistency (2026-12-07)

**Implemented on `feat/navigation-chrome-consistency-m64`; Android CI validation pending.**

- [x] Centralize visibility rules for root-level navigation actions and bottom navigation.
- [x] Keep Chat, Notifications, and Settings actions available on root workspace destinations only.
- [x] Hide root navigation chrome while a member profile or another nested destination is open, preventing accidental loss of the current task.
- [x] Preserve the four core destinations and the contextual center Song / Setlist / Service action.
- [x] Preserve bottom navigation on the Community hub only when Community is the selected destination.
- [x] Add unit coverage for root destinations, nested destinations, and the Community hub exception.
- [ ] Run Android unit tests, debug APK assembly, Compose emulator tests, and repository workflow gates.
- [ ] Verify root/nested navigation, notification deep links, system Back, TalkBack labels, landscape, and large font scales on physical Android devices.

**Delivery gate:** Navigation presentation/state visibility only. No database migration, RLS change, production data change, permission change, app version bump, stable update publication, or release.


### M65 — Navigation state restoration and Back consistency (2026-12-07)

**Merged to `main` after Android CI validation passed (2026-12-07).**

- [x] Persist pending chat, service, rehearsal, event, announcement, and leave-request target IDs with `rememberSaveable` so an Android activity/process recreation does not discard the target while the corresponding destination remains active.
- [x] Resolve Back behavior through one pure navigation rule shared by the toolbar Back action and Android system Back handler.
- [x] Preserve the established nested-destination precedence and Community overlay return behavior.
- [x] Add unit coverage for nested Back precedence, tab-history fallback, and the root no-op state.
- [ ] Run Android unit tests, debug APK assembly, Compose emulator tests, and repository workflow gates.
- [ ] Verify recreation while opening push-notification targets, Back from nested Community/chat/profile screens, and repeated Back presses on physical Android devices.

**Delivery gate:** Navigation state and UI only. No database migration, RLS change, production data, permission, app version, stable update, or release changes.


### M66 — Deterministic notification deep-link routing (2026-12-07)

**Merged to `main` after Android and Community SQL CI validation passed (2026-12-07).**

- [x] Extract notification/deep-link target selection into a pure resolver, keeping the established chat → rehearsal → service → event → announcement → leave-request priority.
- [x] Keep organization-scoped Community targets restricted to the active organization and route invalid or malformed targets to Notifications.
- [x] Preserve the existing fallback request IDs for rehearsal and service navigation.
- [x] Add unit coverage for each target, priority collisions, missing/blank IDs, malformed chat payloads, cross-organization targets, and request-ID fallbacks.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and repository workflow gates.
- [ ] Verify push notification routing with multiple target fields and two organization accounts on physical Android devices.

**Delivery gate:** Navigation resolution and UI only. No database migration, RLS change, production data, permissions, app version, stable update, or release changes.


### M67 — Deep-link state isolation and identifier normalization (2026-12-07)

**Merged to `main` after Android and Community SQL CI validation passed (2026-12-07).**

- [x] Treat every incoming push request as a fresh navigation transaction and clear prior nested destinations and pending target IDs before applying the new destination.
- [x] Clear stale member-profile selection and route-specific overlays so a later link cannot inherit a previous screen.
- [x] Re-resolve pending notification links when the active organization changes.
- [x] Trim incoming identifiers and treat blank IDs as absent.
- [x] Fall back to the target ID when notification IDs are null, empty, or whitespace-only.
- [x] Add unit coverage for padded IDs, organization identifiers, and blank notification request IDs.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and repository workflow gates.
- [ ] Verify sequential links across chat, service, event, and availability destinations on physical Android devices.

**Delivery gate:** Navigation state and input normalization only. No database migration, RLS change, production data, permissions, app version, stable update, or release changes.


### M68 — Organization-scoped service and rehearsal deep links (2026-12-07)

**Implemented on `fix/organization-scoped-deep-links-m68`; Android and Community SQL CI passed in PR #133 (workflow run [47773419954](https://github.com/vcatindig06/UnityHub/actions/runs/47773419954)).**

- [x] Require the incoming organization ID to match the active organization before opening service-plan or rehearsal targets.
- [x] Route missing or mismatched organization identifiers to Notifications instead of attempting to open a potentially foreign target.
- [x] Add regression tests for cross-organization and missing-organization service/rehearsal payloads.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and repository workflow gates (PR #133, workflow run [47773419954](https://github.com/vcatindig06/UnityHub/actions/runs/47773419954)).
- [ ] Verify service and rehearsal notifications after switching between two organization accounts on physical Android devices.

**Delivery gate:** Deep-link validation only. No database migration, RLS change, production data, permissions, app version, stable update, or release changes.


### M69 — My Church full-screen profile editor (2026-12-08)

**Merged to `main` in PR #134 after Android and Community SQL CI passed (workflow run [48008074552](https://github.com/vcatindig06/UnityHub/actions/runs/48008074552)).**

- [x] Replace the height-limited church profile AlertDialog with the shared full-screen Community editor shell.
- [x] Group the existing church profile fields into Church identity, Vision and mission, Location and contact, and Online presence sections.
- [x] Keep Save and Close actions visible while the profile fields scroll; keep dismissal disabled during writes.
- [x] Preserve the existing organization-scoped `church_profiles` data contract, mutation acknowledgement, cache invalidation, and server-enforced administrator/worship-leader RLS.
- [x] Keep profile form values in the existing organization-scoped `rememberSaveable` state and show save failures in the editor.
- [x] Add Compose UI coverage for grouped fields, editing, sticky Save behavior, error visibility, and Close callback.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, updater simulation, and Community SQL/RLS workflow gates (PR #134, workflow run [48008074552](https://github.com/vcatindig06/UnityHub/actions/runs/48008074552)).
- [ ] Verify keyboard insets, large font scales, TalkBack field order, and phone/tablet behavior on a physical Android device.

**Delivery gate:** Profile editor presentation only. No schema migration, RLS policy change, production data change, app-role change, app version bump, stable update publication, or release.


### M70 — Home church summary and next-service accuracy (2026-12-08)

**Merged to `main` in PR #135 after Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS validation passed (workflow run [48013606677](https://github.com/vcatindig06/UnityHub/actions/runs/48013606677)).**

- [x] Pass the existing organization name into the Home dashboard and display it in the My Church summary.
- [x] Keep the summary available when optional profile details or service schedules have not yet been configured.
- [x] Hide blank descriptions and missing service details instead of displaying placeholder copy.
- [x] Resolve the next active regular service by its actual upcoming instant, comparing each schedule in its own IANA timezone.
- [x] Skip inactive or malformed legacy schedule rows without preventing the Home screen from rendering.
- [x] Use one explicit Details action rather than overlapping card and button click targets.
- [x] Add unit tests for next-service ordering, same-day services, timezone comparisons, exact-start boundaries, and invalid rows.
- [x] Add Compose tests for organization-name visibility, optional-field suppression, and the Details callback.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS workflow gates (PR #135, workflow run [48013606677](https://github.com/vcatindig06/UnityHub/actions/runs/48013606677)).
- [ ] Verify the Home church summary and time-zone display with configured/unconfigured profiles on a physical Android device.

**Delivery gate:** Home presentation and next-service projection only. No schema migration, RLS policy change, production data change, app-role change, app version bump, stable update publication, or release.


### M71 — My Church announcement read-state and lifecycle filters (2026-12-08)

**Merged to `main` in PR #136 after Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS validation passed (workflow run [48015753947](https://github.com/vcatindig06/UnityHub/actions/runs/48015753947)).**

- [x] Load read receipts by active organization and signed-in account; never use another member's read state for the current user's filter.
- [x] Provide leader-only All / Published / Drafts / Archived filters and member-scoped All posts / Unread / Read filters.
- [x] Allow an explicit mark-as-read action and acknowledge published announcement notification deep links.
- [x] Keep members restricted to published announcements in the local projection while relying on server RLS as the authorization boundary.
- [x] Add unit and Compose tests for role-aware filters, read-state filtering, and unavailable read-receipt behavior.
- [x] Add multi-identity SQL/RLS coverage for owner-only read receipts and member announcement write denial.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS workflow gates (PR #136, workflow run [48015753947](https://github.com/vcatindig06/UnityHub/actions/runs/48015753947)).
- [ ] Verify announcement read/unread sync, notification taps, and leader/member role behavior on physical Android devices with two accounts.

**Delivery gate:** Uses the existing announcement/read-receipt schema and RLS. No schema migration, production data change, app-role change, app version bump, stable update publication, or release.


### M72 — My Availability selected-day coverage clarity (2026-12-08)

**Merged to `main` in PR #137 after Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS validation passed (workflow run [48015541176](https://github.com/vcatindig06/UnityHub/actions/runs/48015541176)).**

- [x] Reuse the privacy-aware availability coverage projection for the selected day instead of separately counting raw availability blocks.
- [x] Align selected-day totals to the active member, ministry, and search scope while deliberately ignoring the state filter so the summary continues to show every visible state.
- [x] Count distinct members per state and separately show members with no visible response.
- [x] Explain that no visible response is not an unavailable status; private or otherwise hidden entries are not inferred.
- [x] Add unit tests for duplicate blocks, duplicate member IDs, all visible states, and members with no visible response.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS workflow gates (PR #137, workflow run [48015541176](https://github.com/vcatindig06/UnityHub/actions/runs/48015541176)).
- [ ] Verify filtered coverage and private availability behavior with administrator, worship leader, and member accounts on physical Android devices.

**Delivery gate:** Availability projection and presentation only. No schema migration, RLS policy change, production data change, app-role change, app version bump, stable update publication, or release.


### M73 — Events date-range filtering (2026-12-08)

**Merged to `main` in PR #138 after Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS validation passed (workflow run [48017656782](https://github.com/vcatindig06/UnityHub/actions/runs/48017656782)).**

- [x] Add organization-scoped, saveable From / Through date controls to the existing Events filter dialog.
- [x] Keep range selection valid by defaulting the other boundary to the chosen date and adjusting the opposite boundary when dates are selected out of order.
- [x] Filter by local-date interval overlap for one-off and multi-day events.
- [x] Include weekly recurring occurrences in the selected range using the event's timezone and existing recurrence expansion rules.
- [x] Apply the same range to list, month, and agenda projections; constrain displayed occurrences to the selected bounds.
- [x] When Upcoming is combined with a date range, look for future occurrences anywhere within that range instead of only the default seven-day preview.
- [x] Add unit coverage for one-off overlap, recurring occurrences, recurrence end dates, future-only Upcoming behavior, and reversed ranges.
- [x] Add Compose tests for date-range controls and clearing the selected range.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS workflow gates (PR #138, workflow run [48017656782](https://github.com/vcatindig06/UnityHub/actions/runs/48017656782)).
- [ ] Verify date selection, timezone boundaries, recurring events and filter reset with administrator and member accounts on physical Android devices.

**Delivery gate:** Event discovery filters and local projections only. No schema migration, RLS policy change, production data change, app-role change, app version bump, stable update publication, or release.


### M74 — Full-screen Event details (2026-12-09)

**Merged to `main` in PR #139 after Android unit tests, debug APK assembly, full Compose emulator tests, and Community SQL/RLS validation passed (workflow run [48258712650](https://github.com/vcatindig06/UnityHub/actions/runs/48258712650)).**

- [x] Replace the fixed-height Event details AlertDialog with the shared full-screen Community surface.
- [x] Keep the event title and Close action pinned while event information, participation responses, attendee/check-in controls, waitlist state, and reminders share one scrollable content area.
- [x] Keep Edit event visible only to authorized event managers; hide the primary management action for members.
- [x] Disable dismissal and management actions while an RSVP/reminder/check-in operation is in progress.
- [x] Preserve the existing organization-scoped repository calls, audience visibility checks, RSVP/waitlist state, reminder scheduling, and check-in authorization boundaries.
- [x] Add Compose coverage for long-content scrolling, pinned actions, role-gated Edit visibility, and saving-state dismissal protection.
- [x] Run Android unit tests, debug APK assembly, full Compose emulator tests, and Community SQL/RLS workflow gates (PR #139, workflow run [48258712650](https://github.com/vcatindig06/UnityHub/actions/runs/48258712650)).
- [ ] Verify full-screen layout, system Back, large font scales, TalkBack order, RSVP, waitlist, and check-in on a physical Android device.

**Delivery gate:** Event detail presentation only. No schema migration, RLS policy change, production data change, app-role change, app version bump, stable update publication, or release.


### M75 — Event schedule and organizer clarity (2026-12-09)

**Merged to `main` in PR #140 after Android unit tests, debug APK assembly, full Compose emulator tests, updater validation, and Community SQL/RLS validation passed (workflow run [48260355162](https://github.com/vcatindig06/UnityHub/actions/runs/48260355162); isolated test-channel publication passed and stable publication was skipped).**

- [x] Show both start and end timestamps on event cards and full-screen details.
- [x] Format event wall-clock times in the event's saved IANA timezone, not the viewing device timezone.
- [x] Keep the timezone identifier visible so members can distinguish local event time from their own device time.
- [x] Show the organizer's member display name on event cards and details, with a neutral fallback if the member label is unavailable.
- [x] Handle events that cross a local midnight by showing both local dates.
- [x] Add unit tests for same-day, cross-midnight, malformed/reversed schedule data, and invalid legacy timezone fallback.
- [x] Run Android unit tests, debug APK assembly, full Compose emulator tests, updater validation, and Community SQL/RLS workflow gates (PR #140, workflow run [48260355162](https://github.com/vcatindig06/UnityHub/actions/runs/48260355162)).
- [ ] Verify event time displays across two device timezones, date rollover, organizer fallback, and large text on physical Android devices.

**Delivery gate:** Display and formatting only. No schema migration, RLS policy change, production data change, app-role change, app version bump, stable update publication, or release.


### M76 — Timezone-safe event editing (2026-12-09)

**Merged to `main` in PR #141; Android unit tests, debug APK, full Compose emulator suite and isolated updater validation passed in run [48259827134](https://github.com/vcatindig06/UnityHub/actions/runs/48259827134), and refreshed-head Community SQL/RLS passed in run [48264021296](https://github.com/vcatindig06/UnityHub/actions/runs/48264021296). Stable publication was skipped.**

- [x] Resolve existing event start and end instants in the event's stored IANA timezone when populating the editor, rather than the viewing device timezone.
- [x] Preserve the stored event timezone when converting edited local date/time values back to instants and when updating the event row.
- [x] Keep new events defaulted to the device timezone while resetting the editor's timezone state between create/edit sessions.
- [x] Use one normalized timezone label for the event display and editor; unknown legacy timezone identifiers fall back to UTC consistently.
- [x] Reject malformed or reversed legacy schedules instead of opening an editor that could save fabricated values.
- [x] Preserve the original valid UTC offset during autumn DST overlap edits and reject nonexistent spring-forward wall-clock times.
- [x] Add unit tests for timezone-safe round-tripping, cross-midnight local dates, unknown-timezone UTC fallback, malformed/reversed ranges, and daylight-saving edge cases.
- [x] Run Android unit tests, debug APK assembly, full Compose emulator tests, updater validation, and Community SQL/RLS workflow gates (PR #141; Android/updater run [48259827134](https://github.com/vcatindig06/UnityHub/actions/runs/48259827134), refreshed SQL/RLS run [48264021296](https://github.com/vcatindig06/UnityHub/actions/runs/48264021296)).
- [ ] Verify editing from a device in a different timezone, overnight events, DST transitions, and invalid legacy timezone fallback on physical Android devices.

**Delivery gate:** Event editor timezone correctness only. No database migration, RLS policy change, production data change, app-role change, app version bump, stable update publication, or release.


### M77 — Full-screen My Church contact and service schedule editors (2026-12-09)

**Merged to `main` in PR #142 after Android unit tests, debug APK assembly, full Compose emulator tests, updater validation / isolated PR test-channel publishing, and Community SQL/RLS checks passed (workflow run [48265087864](https://github.com/vcatindig06/UnityHub/actions/runs/48265087864)). Stable publication was skipped.**

- [x] Replace the height-limited Church contacts AlertDialog with the shared full-screen Community editor.
- [x] Replace the height-limited service schedule AlertDialog with the shared full-screen Community editor.
- [x] Keep Close and Save actions pinned while form fields scroll; disable dismissal and saving actions while a write is in progress.
- [x] Keep contact visibility choices explicit (All members / Leaders only) and preserve the existing server-enforced role policies.
- [x] Replace numeric weekday entry with accessible weekday selection chips while retaining the existing 1–7 database representation.
- [x] Validate contact bounds, service day, strict HH:mm values, end-after-start, and IANA timezone before enabling Save; keep repository validation and acknowledged writes as the final boundary.
- [x] Keep save failures visible inside the open editor and preserve current form values for retry.
- [x] Add four Compose tests and three pure unit tests for scrolling, sticky actions, visibility/day selection, saving-state dismissal, write errors, and form validation.
- [x] Run Android unit tests, debug APK assembly, full Compose emulator tests, updater validation / isolated PR test-channel publishing, and Community SQL/RLS workflow gates on the cumulative M76 + M77 head (PR #142, workflow run [48265087864](https://github.com/vcatindig06/UnityHub/actions/runs/48265087864)).
- [ ] Verify contact privacy with member/leader accounts and schedule entry at compact phone size, large font scale, and different device timezones on physical Android devices.

**Delivery gate:** My Church editor presentation and client-side validation only. No schema migration, RLS policy change, production data change, app-role change, app version bump, stable update publication, or release.



### M78 — Actionable My Church contact and location details (2026-12-11)

**Merged to `main` in PR #143 on 2026-12-15. Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS checks passed (workflow run [48690251980](https://github.com/vcatindig06/UnityHub/actions/runs/48690251980)); isolated update publication was blocked by the Supabase storage-quota restriction.**

- [x] Make the saved church address open a map search using a safely encoded `geo:` URI without storing a fabricated map URL or requesting location permission.
- [x] Make valid public phone numbers open the Android dialer only; do not request or use direct-call permission.
- [x] Make valid public email addresses open a mail handler and allow only safe HTTP(S) website/social destinations to open in a browser.
- [x] Display configured Facebook, Instagram, and YouTube links as named actions; retain invalid or unsupported saved values as non-clickable text.
- [x] Apply the same safe, type-aware actions to church contact-person values while preserving leaders-only visibility and existing management controls.
- [x] Add pure unit coverage for URI validation/normalization and Compose coverage for the accessible action-row interaction.
- [x] Run Android unit tests, debug APK assembly, Compose emulator tests, and Community SQL/RLS workflow gates (PR #143, workflow run [48690251980](https://github.com/vcatindig06/UnityHub/actions/runs/48690251980)).
- [ ] Verify dialer, mail, browser, map handoff, screen-reader action labels, and compact/large-font behavior on physical Android devices.

**Delivery gate:** Client-side navigation to external system handlers only. No location permission, direct-call permission, database migration, RLS/policy change, production data change, app-role change, app version bump, stable update publication, or release.

### M79 — Auth page provider, validation, and copy fixes (2026-12-11)

**Implemented on `feat/auth-screen-oauth-fixes-m79`; provider credentials and live auth verification remain externally blocked.**

- [x] Replace the GitHub button with Facebook and wire Google/Facebook through Supabase PKCE OAuth with the existing `unityhub://auth` deep-link callback.
- [x] Add Google multicolor G and Facebook blue-circle mark beside equal-weight social sign-in buttons; use explicit “Continue with …” action text.
- [x] Distinguish invalid login credentials, disabled OAuth providers, network/rate-limit failures, and Supabase project quota restrictions in auth feedback.
- [x] Mark email/password red only after local validation detects invalid input or Supabase specifically rejects the credentials; keep focus styling forest green.
- [x] Change “Sign up free” to “Create an account”.
- [x] Rename the signup field heading to “Team Role” and remove the extra explanatory paragraph below the selector while keeping descriptions inside the role menu.
- [x] Add unit tests for input error states and failure classification, plus Compose coverage for provider buttons and signup copy.
- [ ] Project owner must create/configure Google Web OAuth client credentials and Facebook App ID/Secret in Supabase Auth → Providers; follow `docs/AUTH_PROVIDER_SETUP.md`. Secrets must not be committed or shared in chat.
- [ ] Restore the Supabase project service after its storage-quota restriction (HTTP 402), then verify an existing account can sign in and both OAuth callbacks complete.
- [ ] Run Android unit tests, debug APK assembly, full Compose emulator suite, updater validation / isolated test-channel publishing, and Community SQL/RLS workflow gates on the M79 head. The isolated publisher is currently affected by the same Supabase project restriction.
- [ ] Physically verify provider handoff, callback return, TalkBack labels, field error colors, compact phone width and large-font layouts.

**Delivery gate:** Android auth UI and client-side OAuth initiation only. No database migration, RLS/policy change, production data mutation, Storage object deletion, app-role change, app version bump, stable update publication, or release.

### CI maintenance — Isolated test-channel storage retention (2026-12-15)

**In progress on the M79 authentication PR branch; production release storage is out of scope.**

- [x] Trace the Supabase storage quota block to the dedicated `unityhub-updates-test` bucket; distinguish it from the stable `unityhub-updates` bucket and user-content buckets.
- [x] Add test-channel-only retention: preserve the APK referenced by the current test manifest and the five newest test APKs; delete older test APKs through the Supabase Storage API, never by deleting `storage.objects` rows with SQL.
- [x] Verify the post-prune listing before publishing a replacement test manifest.
- [x] Extend the offline publisher harness to assert that only stale test APKs are removed and the current manifest target and recent APKs remain.
- [ ] Validate the offline harness and live isolated-channel cleanup/publish on the current PR head; confirm project storage usage has fallen and repeat Android sign-in verification after Supabase restores service.

**Safety boundary:** The cleanup is restricted to objects under `unityhub-updates-test/releases/`. The stable update bucket, production manifest, community assets, church/profile media, chat attachments, song artwork, and reference audio are not modified. No SQL deletion, schema migration, RLS change, stable publication, or app version bump is included.
