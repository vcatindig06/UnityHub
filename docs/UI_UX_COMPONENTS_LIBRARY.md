# UnityHub UI/UX Components Library

> **Status:** Master UI/UX inventory and implementation checklist  
> **Platform:** Android / Kotlin / Jetpack Compose  
> **Purpose:** The canonical reference for designing, implementing, auditing, and refining reusable UI/UX across UnityHub. This is an inventory, not a requirement to build every component immediately. Implement components only where they support an actual UnityHub workflow.

## Core principles

1. Build reusable components once; avoid screen-specific copies of common controls.
2. Centralize visual tokens, component variants, interaction states, and accessibility semantics.
3. Preserve UnityHub's established visual identity: butter cream, forest green, terracotta, and muted gold. Avoid introducing unrelated palettes or generic visual clutter.
4. Keep existing features and workflows intact when refining UI.
5. Every interactive element must have a meaningful action, clear feedback, and appropriate loading, disabled, error, and success states.
6. Treat offline behavior, state restoration, accessibility, and failure recovery as core UX—not optional polish.
7. Do not implement every catalog item indiscriminately. Prioritize by user value, feature relevance, stability, and maintainability.

---

## UnityHub Figma design source

- **Figma file:** [UnityHub — Android UI/UX Design System](https://www.figma.com/design/49JaP12fhiYc373ncwj5jD).
- **Pages:** 00 — Overview; 01 — Design System; 02 — App Screens & Flows. The three-page structure is intentional and accommodates the current Starter workspace limit.
- **Android implementation baseline:** Kotlin, Jetpack Compose, Material 3, Roboto, existing light/dark color schemes, and the official `unityhub_mark` drawable. Figma must refine the existing product—not replace its visual identity, navigation, feature behavior, or security model.
- **Core screen references:** Home; Worship — Songs & Setlists; Worship — Services; Studio — Chord charts; Community. Sample names, dates, counts, and assignments inside the frames are illustrative layout content, not live workspace records.
- **Token mapping:** Figma `palette/*` values preserve the existing UnityHub brand colors; `light/*` and `dark/*` semantic variables map to the existing Kotlin theme roles; `spacing/*`, `radius/*`, and `size/*` correspond to dp-based layout values. Do not add a second competing color system in Compose.
- **Shared components:** Button style/state variants, semantic status chips, Search Field, and the accessible `UnityHubSegmentedControl` are reusable patterns. Keep component implementation in the shared UI package and use theme values rather than hard-coded screen colors.

## 1. App structure and layout

- Screen/page; main container; safe area; status bar; navigation bar.
- Top app bar; bottom app bar; bottom navigation; floating action button (FAB); extended FAB; center FAB.
- Navigation drawer; modal navigation drawer; side sheet.
- Tab bar; scrollable tabs; segmented navigation.
- Split view; adaptive layout; nested layout; overlay container.
- Sticky header; sticky footer; collapsible header; expandable section.
- Content divider; section header; spacer.
- Grid layout; masonry layout.

## 2. Navigation

**UnityHub implementation:** `UnityHubSegmentedControl` is the shared, mutually exclusive section selector used by Worship (Songs & setlists / Services) and Studio (Chord charts / Files). Keep selected-state semantics, the 48 dp minimum option target, existing selection state, and section-specific routing. Do not use separate adjacent filter chips to represent two sibling destinations.

**Primary Android destinations:** Home, Worship, Studio, and Community. Community contains My Church, My Availability, Events, Team management, Team Chat, and the member's Profile. Studio contains Chord charts and Shared files. Worship contains Songs & setlists and Services.

**Primary controls:** four-item bottom navigation with the prominent centered 72 dp action. Its action is contextual: Song on Home, Studio, and Community; Setlist on Worship / Songs & setlists; Service on Worship / Services. Keep the existing action routing and request IDs intact.

**Secondary:** back, close, breadcrumbs, nested navigation, segmented section selection, dropdown navigation, contextual navigation, pagination, previous/next.

**Behavior and transitions:** preserve Android system back; notification and push deep links; tab history; per-destination scroll/filter/form state; navigation transitions; return-to-previous-screen. Nested destinations replace root navigation chrome where the existing navigation rules require it.

## 3. Buttons and actions

- Primary, secondary, tertiary, text, icon-only.
- FAB, extended FAB, outlined, filled, tonal.
- Destructive, success, loading, disabled.
- Split, dropdown, toggle, toggle group.
- Copy, share, download, upload, more options, undo, redo.

**Required interaction states:** default, pressed, focused, hovered where applicable, disabled, loading, success, and error. Provide adequate touch targets and accessible labels.

## 4. Forms and inputs

**Text:** single-line, multiline, search, password, email, username, phone, number, currency, URL, address, OTP/PIN/verification code, masked/formatted input, rich-text editor, Markdown editor.

**Selection:** checkbox, radio, switch/toggle, dropdown, single/multi-select, segmented control, chips, autocomplete/searchable dropdown, hierarchical selector, color picker, icon picker, file/image/contact picker.

**Date and time:** date, time, date range, calendar, month, year, date-time, duration.

**Value adjustment:** slider, range slider, stepper, number stepper, quantity selector, rating input, drag/drop, reorder control.

**Form enhancements:** labels, placeholders, helper text, character count, required indicator, validation and inline errors, password visibility, clear button, prefix/suffix icons, field grouping, conditional fields, autosave, progress, submit/reset.

## 5. Cards and content containers

Standard, elevated, outlined, filled, interactive, expandable, collapsible, image, profile, user, member, song, event, notification, message preview, file, folder, statistics, dashboard, summary, media, calendar event, task, checklist, announcement, recommendation, horizontal, carousel, selectable, swipeable, and draggable cards.

## 6. Lists and data display

**Lists:** standard/simple, interactive, expandable, nested, grouped, selectable, reorderable, swipe-action, infinite-scroll, paginated, horizontal, vertical, grid, searchable, filtered.

**List item anatomy:** leading icon/image/avatar; title; subtitle; description; trailing icon/action; checkbox/radio/switch; badge; timestamp; status; context menu.

**Data presentation:** data/compact tables, key-value lists, statistics, metrics, progress bars, charts, graphs, timelines, activity feeds, leaderboards, rankings, comparisons, summary panels.

## 7. Profile, avatar, and identity

Profile picture; avatar; avatar group; initials avatar; online/offline/busy/do-not-disturb indicators; name/display name/username/user ID; user role and role badge; verified badge; account status; profile header/details/menu; account switcher; organization switcher; team selector; permissions display; member information panel; profile editing form.

## 8. Feedback, notifications, and status

Snackbar; toast; banner; alert, confirmation, and error dialogs; success, warning, and information messages; tooltip; badge; notification dot/counter; linear/circular progress; spinner; skeleton; shimmer; status chip; connection indicator; sync indicator; update-available banner; permission prompt; offline banner.

Use consistent, non-color-only status communication. Feedback should explain what happened and, where appropriate, what the user can do next.

## 9. Dialogs, modals, and overlays

Alert/confirmation/destructive-confirmation dialogs; full-screen dialog; bottom, modal, persistent, and expandable bottom sheets; side sheet; popup/dropdown/context/overflow menus; action/share sheets; date/time picker dialogs; search/filter/sort/selection dialogs; permission/login/account-switcher dialogs; image/file preview; full-screen image viewer; video overlay; tooltip; tutorial/onboarding overlay; spotlight/coach mark; drag-and-drop overlay.

## 10. Search, filter, and sorting

**Search:** global/local search; search bar; expandable search; suggestions/autocomplete; history/recent/trending searches; results; highlighting; no-results and loading states.

**Filtering:** filter button/panel/chips; checkbox/radio/dropdown/date-range/category/status/multi-select/advanced filters; active-filter indicator; clear-all.

**Sorting:** sort menu/selector; direction toggle; ascending/descending; relevance, date, name, and custom sorting.

## 11. Media, images, and files

**Images:** thumbnail, viewer, full-screen viewer, carousel, gallery, grid, cropper, editor, uploader, preview, placeholder, lazy loading, zoom, profile image selector.

**Audio/video:** video player; audio player; play/pause; playback progress; volume; speed; duration; seek bar; waveform; thumbnail; full-screen playback; media queue; playlist; mini-player; media controls.

**Files:** picker, uploader, downloader, preview, attachment/list, file-type icon, size, upload/download progress, transfer status, rename/delete/move/copy, folder navigation, sorting, selection/multi-selection, storage usage.

## 12. Communication and chat

**Messaging:** chat screen; conversation list; incoming/outgoing/system bubbles; reply preview; forwarded/edited/deleted/pinned indicators; timestamps; read/delivery receipts; unread divider; date separator; typing indicator; online status; composer; emoji picker/reactions; reply/edit/delete/forward/copy/pin actions; context menu; voice recorder/player; attachment/link previews; image/video/file messages.

**Group communication:** direct messages; group chat/info/avatar/member list; group roles/invitations/settings; announcements; channel list/categories/permissions; mention suggestions; @everyone; message search; pinned messages; shared media/files.

**Real-time:** WebSocket connection status; reconnecting; live typing and delivery; presence; unread count; optimistic sending; retry failed messages.

## 13. Calendar, scheduling, and tasks

Calendar month/week/day/agenda views; event card/details/create/edit; reminders; recurring-event selector; date/time selector; availability; RSVP; attendance list; schedule timeline; task list/card/checklist; priority/status; assignment; due date/deadline countdown; task progress; Kanban board/column; drag-and-drop task; activity history.

## 14. Charts, analytics, and visualization

Bar, horizontal bar, line, area, pie, donut, stacked bar, scatter, radar, gauge, progress ring, sparkline, heatmap, calendar heatmap, and timeline charts; trend indicator; KPI/metric card; comparison chart; legend; tooltip; chart filter; date-range selector; analytics dashboard; export report.

## 15. Onboarding, authentication, and account

**Onboarding:** splash; welcome; intro carousel; feature walkthrough; Getting Started checklist; step-by-step tutorial; progress; skip/continue; permission onboarding; organization creation/joining; invitation acceptance; first-use empty states.

**Authentication:** login; registration; email/password; visibility toggle; remember-me; forgot/reset password; confirm password; email/OTP/phone verification; two-factor and biometric authentication; Google/Apple sign-in where configured; session expiration; logout confirmation; account recovery/deletion.

**Account management:** profile/account/security/privacy/notification/theme settings; connected accounts; active sessions; change password; delete account; export account data.

## 16. Settings and preferences

Settings screen/categories/list items; toggle/dropdown/radio/slider settings; theme (light/dark/system); language; font size; notification/privacy/security preferences; permission management; storage/cache; sync preferences; offline access; accessibility; about; app version; check for updates; update notes; terms; privacy policy; help/support; feedback.

## 17. Gestures and touch interactions

Tap; double tap; long press; swipe left/right/up/down; pinch in/out; drag/drop; edge swipe; fling; rotate.

Patterns: pull-to-refresh; swipe-to-delete/archive/reply; drag-to-reorder; drag-to-dismiss; long-press selection; multi-select/select-all; undo after swipe; haptic feedback; gesture-conflict handling.

Gesture affordances must be discoverable where needed and must not conflict with scrolling, system navigation, or accessibility actions.

## 18. Empty, loading, error, offline, and sync states

**Empty:** no data/messages/search results/notifications/team members/songs/setlists/files/upcoming events/online content/assigned tasks.

**Loading:** initial page; inline; full screen; skeleton; pull-to-refresh; pagination; image; upload; download; background sync.

**Errors:** network; server; authentication; permission; validation; upload/download; sync; data loading; invalid data; timeout; unexpected application error.

**Offline/sync:** offline/online; reconnecting; pending/in-progress/successful/failed sync; conflict detected; retry; last-synced timestamp; local-only changes; offline editing; background sync.

Never imply data is saved or synchronized until the underlying operation confirms it. Provide retry/recovery paths and preserve unsynced user work.

## 19. Accessibility and mobile usability

Screen-reader labels/content descriptions; semantic headings; accessible buttons and form labels; keyboard navigation; focus indicators/order; dynamic font sizing/scaling; high contrast; color-independent status; reduced motion; adequate touch targets; accessible dialogs and error announcements; captions/subtitles; image text alternatives; haptic preferences; voice input; screen-reader-friendly loading; accessible chart descriptions.

## 20. Native mobile and system integration

**Device:** status/navigation bar configuration; Android system back; iOS swipe-back; keyboard and visibility handling; clipboard; share intent; file system; camera; photo library; microphone; location; contacts; biometrics; NFC; Bluetooth; QR/barcode scanner; orientation/rotation; haptics; native permissions.

**Notifications:** push/local notifications; channels/categories; actions; grouping; badges; lock-screen and background notifications; deep-link navigation.

**Lifecycle:** splash; resume/background/foreground; session restoration; state preservation; background tasks; update prompt; force-update/minimum-version warning; maintenance screen; crash recovery.

## 21. Design system foundations

- **Color:** brand palette, surfaces, backgrounds, text, borders, and semantic success/warning/error/information colors.
- **Typography:** display, heading, body, label, caption; regular/medium/semibold/bold weights.
- **Spacing:** consistent scale (for example 4, 8, 12, 16, 24, 32 dp).
- **Shapes:** small/medium/large/full corner radii.
- **Elevation and shadows:** defined levels for cards, dialogs, and floating elements.
- **Borders:** subtle, standard, emphasized.
- **Iconography:** consistent navigation, action, status, and content icon language.
- **Motion:** duration, easing, transitions, and reduced-motion behavior.
- **Sizing:** small/medium/large component dimensions and touch targets.
- **Themes:** light, dark, and system where supported.
- **Responsive breakpoints:** compact, medium, expanded.
- Define reusable tokens, variants, and interaction states; do not style each screen independently.

## 22. UnityHub screen and workflow checklist

| Area | Screens and workflows |
|---|---|
| Authentication | Splash, login, signup, forgot password, verification |
| Home | Dashboard, Getting Started, announcements, activity |
| Songs | Song library, details, add/edit, lyrics editor, chord editor |
| Setlists | Library, create, edit, details |
| Team | Directory, member profile, invitations, join requests |
| Permissions | Role management, permission details, member role assignment |
| Community and chat | Conversations, direct messages, group chats, message details |
| Files | File library, folders, upload, preview |
| Calendar | Calendar, event details, create event, attendance |
| Tasks | Task list/details, assignment, progress |
| Notifications | Notification center and details |
| Profile | My profile, edit profile, account settings |
| Settings | Preferences, theme, security, privacy |
| Help | Help center, FAQs, feedback, support |
| Updates | Update available, release notes, version information |

## 23. Essential UX behavior standards

- Consistent navigation and clear location/context.
- Predictable back behavior and correct return destinations.
- Loading feedback for asynchronous work.
- Success/failure feedback for user actions.
- Clear validation and actionable error messages.
- Confirmation for destructive actions; undo for reversible actions where practical.
- State preservation across navigation, interruptions, and process recreation.
- Sensible offline behavior and transparent sync state.
- Retry and recovery for failed operations.
- Accessibility and responsive layouts.
- Touch-friendly controls and consistent styling.
- Smooth scrolling/animation and performance-conscious rendering.
- Secure sensitive operations.
- UI state must reflect actual local/server data state.
- Helpful empty states and contextual permission explanations.
- Lifecycle handling and crash recovery.

## 24. Implementation priority

### Priority 1 — Foundation
Design tokens/theme, typography, spacing, shapes, buttons, inputs, cards, navigation, dialogs, loading/error states, and accessibility foundations.

### Priority 2 — Core application experience
Dashboard, lists, search, filters, profiles, forms, bottom navigation, notifications, empty states, pull-to-refresh, and back navigation.

### Priority 3 — Advanced interactions
Bottom sheets, swipe actions, contextual menus, drag-and-drop, media previews, rich-text editors, charts, animations, and advanced search.

### Priority 4 — Reliability and native integration
Offline mode, background synchronization, conflict resolution, push notifications, biometric authentication, crash recovery, and lifecycle restoration.

Priorities are sequencing guidance, not permission to remove or defer existing working features.

## 25. Suggested Kotlin/Jetpack Compose organization

This is a proposed logical structure, not a claim about the repository's current structure. Adapt it to the existing modules and package conventions after inspecting the codebase.

```text
core/
└── ui/
    ├── theme/
    │   ├── Color.kt
    │   ├── Typography.kt
    │   ├── Spacing.kt
    │   ├── Shapes.kt
    │   └── Theme.kt
    ├── components/
    │   ├── buttons/
    │   ├── inputs/
    │   ├── cards/
    │   ├── navigation/
    │   ├── dialogs/
    │   ├── bottomsheet/
    │   ├── chips/
    │   ├── badges/
    │   ├── lists/
    │   ├── avatars/
    │   ├── progress/
    │   ├── notifications/
    │   ├── media/
    │   └── empty/
    ├── states/
    │   ├── LoadingState.kt
    │   ├── EmptyState.kt
    │   ├── ErrorState.kt
    │   ├── OfflineState.kt
    │   └── SuccessState.kt
    └── interactions/
        ├── PullToRefresh.kt
        ├── SwipeActions.kt
        ├── HapticFeedback.kt
        └── BackNavigation.kt
```

## Adoption checklist for each reusable component

- [ ] Confirm the component serves an actual UnityHub workflow.
- [ ] Define API, variants, sizing, tokens, and supported themes.
- [ ] Define default, pressed, focused, disabled, loading, success, and error states as relevant.
- [ ] Add accessibility semantics, labels, focus behavior, and touch-target sizing.
- [ ] Handle loading, empty, error, offline, and permission states where applicable.
- [ ] Verify responsive behavior and keyboard/system navigation interactions.
- [ ] Add previews and tests for important states and interactions.
- [ ] Replace duplicated implementations only after parity is verified.
- [ ] Confirm existing features, data flows, and navigation remain intact.

**Guiding principle:** Build each component once, establish its visual and behavioral standards, and reuse it throughout UnityHub. This inventory is the master checklist for future UI/UX milestones; it should evolve alongside the app rather than trigger a risky, all-at-once redesign.


---

## 26. Product-roadmap components (requested 2026-12-01)

These components extend the existing library for My Church, My Availability, Events, practice, setlist, calendar, and legal workflows. Keep domain data and authorization outside composables; components receive already-authorized display models and callbacks.

### Community / My Church
- **Church profile header:** church logo, name, short bio, verified contact links, and edit action only when permitted.
- **Home church summary:** concise name/description/next-service line with an open-details action; suppress missing fields instead of showing placeholders.
- **Church contact row:** label/value/link with accessible action description.
- **Service schedule row:** day, start/end time, timezone, location, and service category.
- **Member list row:** member identity, ministry positions, app role, and profile navigation using existing member profile components.
- **Announcement card:** author, publish/expiry state, audience, pin status, body preview, and attachment preview.

### Community / Availability
- **Availability chip:** Available, Busy, Unavailable, Tentative, Not set. Reuse `UnityHubAvailabilityChip`.
- **Availability calendar block:** all-day/time-range visualization with timezone and privacy-aware rendering. Multi-day blocks appear on every local day they overlap; the database interval uses an exclusive end, so a block ending at midnight does not occupy the following date. Daily rows distinguish start, continuation, and end segments instead of repeating the original start time.
- **Calendar interval query:** retrieve every block overlapping the visible range, including blocks that began before the month; do not filter only by the block's start timestamp.
- **Calendar status markers / legend:** color-coded date markers with a textual legend and accessible state description. Reuse `UnityHubCalendarStatusMarkers` and `UnityHubCalendarStatusLegend`.
- **Recurring availability editor:** repeat days, start/end, effective date range, exceptions, and clear recurrence summary.
- **Conflict row:** overlapping service, rehearsal, event, assignment, or leave range with the action needed to resolve it.
- **Leave request form sections:** leave type, date/time range, excuse, affected commitments, handoff/coverage, attachment, and review status.
- **Leave decision timeline:** submitted, reviewed, approved/declined, withdrawn/cancelled, reviewer, and optional note. Keep the excuse private to authorized reviewers.
- **Leave date summary:** convert the exclusive database end timestamp to the last covered local date in the request's stored timezone before presenting an inclusive human-readable range; fall back to the device timezone only if the stored zone is invalid.

### Community / Events
- **Event summary card:** title, date/time/timezone, location/meeting link, category, organizer, and event status.
- **RSVP selector:** Going, Maybe, Not going, and Not responded with clear selected semantics.
- **Attendee summary:** count/capacity/waitlist without exposing members outside the event audience.
- **Event status chip:** Draft, Published, Completed, Cancelled, Archived.
- **Event reminder row:** reminder schedule, permission state, and notification status.

### Songs / Practice / Print
- **Dedicated Practice page:** reuse the song chart content and performance controls without duplicating parser or chord rendering logic.
- **Metronome transport:** play/pause, BPM, beat pulse, meter/accent, tap tempo, mute/tone, and lifecycle state.
- **Reference media panel:** reference audio, waveform/progress/seek, A/B loop, YouTube embed, and external-open fallback.
- **Print entry point:** launch Android PrintManager preview and expose document-generation progress/error states.
- **Bookmark icon button:** use `UnityHubBookmarkIconButton`; preserve the existing per-user saved-song database records during the visual rename.

### Setlists
- **Library overflow actions:** cover, edit, duplicate, delete with permission-aware icon actions and descriptive labels.
- **Long-press reorder row:** complete row as drag target, stable lazy key, drag/drop state, smooth placement animation, and TalkBack move-before/move-after actions.
- **Custom filter bar:** useful data filters such as Bookmarked, Recently updated, and song-count ranges; avoid cover-presence filters.

### Shared status and motion rules
- Awaiting/Pending uses the muted-gold warning token in both light and dark palettes; never use the existing red/terrracotta destructive tone for Awaiting.
- A calendar date cell must provide an accessible description containing the date, item count, and the statuses represented by its markers.
- Use text labels/legends in addition to date dots; color is supplementary.
- Prefer spring-based reorder placement and short purposeful enter/exit transitions; do not add idle animation to static content.
- Respect Android animation scale / reduced-motion preferences; preserve a usable non-animated state.
- New long-form Legal & Policies screens use a readable document layout, version/date metadata, headings, external-link handling, and no dense stacked cards.

### Adoption rules for this roadmap
- Reuse the existing `UnityHubSurfaceCard`, `UnityHubSectionHeader`, `UnityHubStatusChip`, `UnityHubInlineFeedback`, `UnityHubEmptyState`, `UnityHubLoadingState`, and `UnityHubConfirmationDialog` where their behavior matches.
- Use `UnityHubAvailabilityChip`, `UnityHubCalendarStatusMarkers`, `UnityHubCalendarStatusLegend`, and `UnityHubBookmarkIconButton` for their defined semantics rather than recreating local variants.
- Keep components presentation-only. Supabase reads/writes, role decisions, availability privacy, RSVP authorization, leave approval, and event permissions belong in repositories/domain rules/RLS.
- Add preview states and Compose/domain tests before applying a new component to all screens.


---

## 27. Practice, metronome, print, and whole-row interaction refinements

### Practice workspace
- **Full-screen practice page:** the reusable chart renderer must display the same parsed ChordPro content as the song detail chart; never maintain a second parser or manually copy lyrics/chords.
- **Performance summary:** key, time signature, BPM, transpose, text scale, and section navigation stay visible or quickly reachable.
- **Metronome transport:** BPM range validation, monotonic-clock interval, audible downbeat accent, tap-tempo preservation, explicit start/stop, and automatic stop on background/disposal. Never keep ticking after the user leaves practice.
- **Reference media:** keep uploaded reference audio, A/B loop, and YouTube reference controls. When using YouTube in Android WebView, pass the app's actual reverse-DNS package ID as an HTTPS Referer via `loadDataWithBaseURL`; the IFrame API `origin` parameter is separate and must use that same app origin. Keep an external-open fallback for videos that cannot be embedded.
- **Reduced motion/audio:** don't force animation or sound. Respect device lifecycle and expose direct stop controls.

### Print preview
- **Native print pipeline:** call Android `PrintManager.print` with a `PrintDocumentAdapter`; show the system printer/preview UI before the user chooses a printer or Save as PDF. Do not invoke `CreateDocument` directly from the Export PDF action.
- **Print document:** include title/artist/metadata, transposed chords, readable line wrapping, page numbering, cancellation, and actionable errors.

### Interactive setlist row
- The entire song bubble is a chart-open target with a screen-reader action label.
- A long press initiates reorder; the drag target covers the full row, not a separate handle.
- Keep note/remove icon actions independently tappable and don't let their taps open the chart.
- Animate only while dragging/placing; support reduced-motion preferences and avoid a persistent wobble/pulse.


---

## 28. Splash-screen design and implementation references

The roadmap splash is based on the AndroidX SplashScreen API, with restrained brand motion and a static fallback. Open-source examples reviewed for implementation patterns:

- [kibotu/androidx-splashscreen-compose](https://github.com/kibotu/androidx-splashscreen-compose) — AndroidX SplashScreen with a Compose transition example.
- [js-bhavyansh/SplashScreen](https://github.com/js-bhavyansh/SplashScreen) — a Jetpack Compose and Android SplashScreen API sample.
- Keep app startup deterministic: native system splash first, then a short branded in-app loading state only while authentication/session restoration is genuinely pending.
- Use the app's established forest-green/cream/gold palette, avoid blocking animation loops, and honor system animation scale/reduced-motion preferences.
- Do not add third-party animation dependencies solely for the splash unless a future design genuinely requires one.


### Community offline read state

- **My Church offline snapshot:** show the last saved church profile, active service schedule and published announcements when the network is unavailable.
- **Stale-data label:** visibly identify cached content as an offline copy and show its last successful refresh time; never present cached data as live.
- **Cache identity and expiry:** scope each snapshot to both signed-in user and organization; reject snapshots older than seven days or with invalid/future timestamps.
- **Sensitive-data boundary:** do not include leave reasons, member availability details or RSVP notes in this first shared Community snapshot.
- **Write safety:** keep profile edits, event management and RSVP submission online-only. A local snapshot is display data, not permission to mutate server records.


### Community / Events offline and RSVP states

- **Published event offline snapshot:** cache only published events whose audience is organization-wide; do not cache drafts, leader-only/restricted events, cancelled/archived events, or RSVP rows.
- **Account/org cache boundary:** bind event snapshots to both the signed-in user ID and organization ID; reject invalid, future, expired (seven-day TTL), or mismatched snapshots.
- **Stale event state:** show an offline-copy label and last successful refresh timestamp; render cached events immediately while a refresh is running.
- **RSVP confirmation recovery:** reflect a changed selection only after server confirmation. If the request result is interrupted, re-read the current user's RSVP and reconcile the server value before showing success or failure.
- **No offline RSVP queue:** do not store RSVP notes or replay event responses later; event administration and RSVP writes remain online-only.


### Community / My Availability offline and privacy states

- **Personal availability snapshot:** cache only blocks whose user ID equals the active signed-in user; include private blocks only for that same user.
- **Month and identity scope:** key snapshots by user ID, organization ID, and YearMonth; reject mismatched identity/month, invalid/future timestamps, and snapshots older than seven days.
- **No shared/private-request cache:** never persist other members' availability, member names, leave requests, leave reasons, handoff notes, or reviewer notes.
- **Offline disclosure:** label the snapshot with its last successful refresh time and explicitly state that team availability and leave requests need a connection.
- **Write boundary:** adding/removing availability and submitting/reviewing leave remain online-only; local display data is not authorization.


### Community authorization regression states (M13)

- **RLS catalog regression tests:** pgTAP checks that the actual policy expressions continue to include identity, membership, role, visibility, audience, lifecycle, and organization constraints. A policy-name-only test is insufficient.
- **Requester/reviewer separation:** leave-request policy guards verify pending-only owner creation/withdrawal and authenticated reviewer identity for decisions.
- **Self-owned writes:** availability and RSVP policy guards verify authenticated user ownership and prevent user reassignment.
- **Security validation status:** policy-expression tests are guardrails, not live multi-user authorization tests. Staging execution and role-based behavior tests remain mandatory before release.


### Build provenance / test installation (M14)

- **Debug-only test identity:** show a compact TEST BUILD section in Account → About; never expose this section in a release build.
- **Traceable artifact:** display build channel, source branch, 12-character source commit, and CI run number supplied by GitHub Actions. Local builds use an explicit local label.
- **Review-channel disclosure:** state that PR artifacts are downloaded from GitHub Actions and are not published to the normal in-app update service.
- **No secret metadata:** build provenance must contain only public branch/ref, commit SHA, event type, and workflow run number; never embed signing credentials or Supabase secret keys.
- **Install safety:** warn testers not to uninstall an existing app until synced data and pending offline responses are safe when APK signing identities differ.


### In-app update channel separation (M15)

- **Stable channel:** ordinary/main-branch builds read only the `unityhub-updates` public manifest and APKs.
- **Preview channel:** pull-request builds read only the `unityhub-updates-test` bucket. Never point a test build at the stable bucket or publish preview manifests to the stable path.
- **Traceable test versions:** assign a monotonically increasing test version code from the workflow run number and display source branch/commit/run in Account → About.
- **Fresh manifest check:** bypass stale manifest cache on each explicit check and on app-start check; immutable versioned APK paths may remain CDN-cached.
- **Safe install:** validate size, SHA-256, package, version, and signing certificate before handing the APK to Android. Keep the standard Android install confirmation.
- **First install boundary:** users on the stable channel must sideload one signed test APK before the installed app can check the separate test bucket; subsequent preview updates install through the in-app flow.

---

## 27. Practice, Chat, and cross-app interaction refinements (2026-12-03)

These rules extend the shared component library for the M23 implementation. They preserve the existing UnityHub visual identity and reuse existing Compose Material 3 and UnityHub component primitives.

### Songs / Practice Mode
- **Practice entry state:** render a restrained, branded loading overlay while the practice surface reaches its first usable frame. Do not hold the user on an artificial timer; remove the overlay when the UI is ready.
- **Dedicated practice chart navigation:** a section chip requests scroll-to-line inside the Practice Mode chart. It must not close Practice Mode, mutate the library chart's scroll position, or route back to the source song screen.
- **Sticky practice control header:** keep the performance settings, reference MP3 player, YouTube player, and edit/save actions in one top control surface. The chart below owns its own vertical scroll region.
- **Collapse behavior:** collapse the header's visible height and clip its content, but do not remove the player composables from composition. Hiding controls must not dispose a playing MediaPlayer or WebView. Test lifecycle/background transitions separately.
- **Metronome accent:** distinguish beat one with a stronger timbre/level than subsequent beats, and reflect the beat count visually. The downbeat should be unmistakable but never clip or startle at normal device volume.
- **Timing integrity:** a louder ToneGenerator click is an audible-accent improvement, not a precision timing guarantee. For tight timing, evaluate AudioTrack low-latency output with native sink sample rate, pre-generated click buffers, bounded writes, underrun monitoring, and physical-device latency measurement. Gracefully fall back on unsupported devices.

### Chat
- **Quick reaction tray:** default hidden. A long press on one specific message reveals the tray anchored to that message; dismiss after selection, an ordinary tap, or an outside interaction. Do not render the tray persistently under every message.
- **Default reaction set:** use ❤️ 😆 😮 😢 😠 👍, matching Messenger's Love/Laugh/Wow/Sad/Angry/Like quick set. On Android, rely on the platform's installed emoji glyphs rather than drawing emoji text as custom artwork. Keep the full picker available for other Unicode emoji.
- **Swipe-to-reply:** the target message bubble follows the user's finger with a bounded horizontal translation. On release, cross the reply threshold to quote the message; animate the bubble back with a short spring. Cancel and reset on gesture cancellation. Do not block vertical list scrolling.
- **Accessible reply path:** preserve a menu/button reply action so swipe is never the only way to reply.
- **Expanding composer:** grow naturally from one to several lines with a short size transition, preserve multiline keyboard behavior, and place a send-icon button beside the input. Keep voice, file, image, and editing states mutually consistent.

### Filters and refresh
- **Filter icon pattern:** show a single filter icon in the screen toolbar. Place all filter dimensions, search, selected values, and Clear/Done actions in a compact dialog or bottom sheet. Do not leave a horizontal row of filter chips visible in the page body.
- **Active-filter state:** indicate when filters are active (badge or selected icon treatment) and support one-tap Clear All; preserve role-based filter availability.
- **Pull-to-refresh:** use Material 3 PullToRefreshBox around the screen's primary scroll container. Wire the gesture to the existing refresh action, retain initial loading and error states, and never duplicate refresh requests.
- **No redundant refresh icon:** remove a manual refresh action only after verifying pull-to-refresh is reachable and accessible. Keep an explicit retry action in an error state.

### Compact content and dates
- **Notification row:** combine title and supporting message into one line with ellipsis; preserve the timestamp and existing navigation/action affordances.
- **What's New:** render one concise line per release in both Account → About and the startup update dialog. Keep the version identifier separate and preserve the update/install workflow.
- **About metadata:** show only App version and Build number under app details; keep update controls and legal links in their existing functional sections.
- **Date/time tokens:** target MM-DD-YYYY for dates and hh-mm AM/PM for 12-hour times, with leading zeroes and a space before AM/PM. Format instants in the explicitly selected workspace timezone or the device timezone by screen contract; never treat UTC text as a local time without conversion.
- **Content minimization:** remove repeated onboarding hints, explanatory paragraphs, and decorative placeholder labels. Retain essential privacy disclosures, accessibility labels, legal notices, permission explanations, validation, and error recovery copy.

### Page warm-state and preload architecture
- **Keep core pages warm after first entry:** prefer a bounded, identity-scoped cache for fetched models and stable state for scroll/filter/selection, keyed by user ID and organization ID. A previously visited Home/Songs/Services/Community page should return without repeating its full initial data request when its cache is still valid.
- **Avoid eager mounting everything:** mounting every page at launch can trigger parallel network loads, duplicate realtime subscriptions, permission prompts, media players, and excessive memory use. Preload only lightweight, permission-safe resources; instantiate heavyweight feature screens on demand and retain their data/state afterwards.
- **Cache invalidation:** clear sensitive caches and page state on sign-out, account switch, organization switch, access-role change, or expired/stale data. Never reuse one user's private availability, leave details, or chat data for another identity.
- **Lifecycle correctness:** stop audio/recorders and detach WebViews when the owning feature truly leaves the app lifecycle; hiding a tab is distinct from destroying the player and must be deliberate.
- **Verification:** measure cold launch, first tab open, repeat tab switch, memory use, realtime subscriptions, and identity switching on physical low-memory and mid-range devices.

**Adoption status:** M23 introduces the first versions of these patterns in the affected screens. M24 adds a bounded memory snapshot cache for Home, Community overview, Songs, and Services. Remaining page coverage, full UI-state retention, cross-screen invalidation, device validation, and final metronome timing remain explicit roadmap items, not completed capabilities.

---

## 28. Core page warm-data and cache lifecycle

- **Cache only fetched view data:** retain immutable snapshots for Home, Community overview, Songs, and Services; do not cache active media players, WebViews, dialogs, permission results, draft edits, authentication tokens, or chat/realtime subscription objects.
- **Identity scope:** every cache key includes the authenticated user ID, organization ID, and a stable page key. Never fall back to an unscoped key.
- **Freshness:** a two-minute freshness window is the default for the in-memory page cache. Expired or future-dated entries are discarded. Explicit pull-to-refresh and successful mutation reloads bypass the cache and update it with the fresh server result.
- **Bounded memory:** keep a small LRU (24 snapshots maximum in M24). Avoid retaining unbounded lists, raw media bytes, signed URLs, or full attachment payloads in this cache.
- **Scope changes:** when the authenticated user or active organization changes, retain only the current identity/workspace scope. Clear the cache when there is no valid signed-in workspace.
- **Mutation policy:** updates to a cached page must write a new immutable snapshot or invalidate the key. Cross-screen writes must invalidate affected Home/Community summary keys; until that audit is complete, the TTL and pull-to-refresh are the fallback consistency mechanisms.
- **Loading states:** on a valid cache hit, render the cached data immediately and skip the duplicate initial request. Do not show an initial full-page spinner over already available data. Keep separate pull-refresh progress and errors for forced revalidation.
- **Demand loading:** do not mount every secondary page at startup. Keep chat/realtime channels, microphone/recorder controls, reference players, YouTube WebViews, and permission-gated features demand-loaded; cache only their safe read-only summaries where justified.
- **Navigation state:** data caching is distinct from retaining Compose state. Scroll, filter, selection, and form state should be retained deliberately with identity scoping and process/lifecycle tests, rather than by invisibly mounting every feature.
- **Validation:** measure cache hit/miss and page-open timing without logging private payloads. Verify logout, account switch, workspace switch, role change, offline state, TTL expiry, forced refresh, and low-memory process recreation.

**M24 implementation status:** Home, Community overview, Songs, and Services have first-pass memory snapshots. Remaining screens and cross-page invalidation are not complete.



---

## 29. Cross-screen cache invalidation

- **Invalidate after successful writes:** repository methods invalidate only after the Supabase mutation completes successfully. Do not invalidate optimistically before the server confirms a write.
- **Organization scope:** shared workspace summaries may be invalidated for every cached user in the affected organization. Never evict another organization's entries.
- **Page scope:** invalidate only dependent page keys; preserve unrelated snapshots to avoid unnecessary cold reloads.
- **Current dependency map:** song writes invalidate Songs and Home Getting Started; service-plan/setlist writes invalidate Services, Home service summaries, and Community overview; assignment writes invalidate Home service summaries and Community overview; ministry position/member-position writes invalidate Community overview; church profile/schedule/announcement writes invalidate Home church and Community overview (service schedules also invalidate service summaries).
- **Future mutation coverage:** add explicit dependency mappings for assignments, ministry positions, events/RSVPs, availability/leave requests, member profiles, files and notifications as their cached snapshots are introduced.
- **Testing:** test selected-key eviction, cross-user invalidation within one organization, isolation across organizations, and no invalidation when a repository write throws.

**M25 implementation status:** song, service-plan/setlist, service assignment, ministry position/member-position, and selected church mutations invalidate the current core snapshots. This is not yet a repository-wide invalidation audit.


---

## 30. Community calendar cache lifecycle and privacy

- **Event snapshots:** cache only published organization-wide events. Never persist drafts, leader-only events, cancelled/archived events, RSVP records, attendance, waitlist state, or reminders in the offline event snapshot.
- **Availability snapshots:** persist only the signed-in member's own availability blocks for the active organization/month. Do not persist other members' blocks, leave requests, reasons, reviewer notes, or team-wide availability aggregates in this cache.
- **Sign-out:** clear both Community event and personal-availability preference stores before invoking the sign-out handoff.
- **Workspace switch/removal:** clear both stores when the active organization changes or is removed. Do not clear on first workspace resolution or a refresh that stays in the same organization.
- **Offline behavior:** keep same-workspace snapshots available during ordinary offline refresh failures; cleanup must not be used as a substitute for TTL or identity checks.
- **Validation:** test lifecycle decisions and, on Android instrumentation, verify persisted preferences are actually removed. Test sign-out/re-authentication and organization switching on a physical device.

**M26 implementation status:** sign-out and organization-switch cleanup is implemented for the two Community cache stores; physical-device and instrumentation validation remain open.
