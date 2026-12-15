# UnityHub mobile UI/UX component inventory

**Platform:** Android · Kotlin · Jetpack Compose  
**Visual system:** butter-cream canvas, forest-green primary, terracotta emphasis, muted-gold details; Material 3 light/dark themes.  
**Purpose:** This is the app-wide reference for consistent components, screen composition, interaction behavior and regression checks. Items are a catalog, not a requirement to put every component on every screen.

## 1. Design-system foundations

| Element | Standard |
|---|---|
| Color roles | Primary, secondary, tertiary, background, surface, outline, error and semantic state colors in light and dark palettes |
| Typography | Display, headline, title, body and label hierarchy; respect system font scaling |
| Shapes | Shared small, medium, large and extra-large Material 3 corner tokens |
| Spacing | 4, 8, 12, 16 and 24 dp rhythm; 20 dp screen inset |
| Touch targets | Aim for at least 48 dp for primary interactive controls |
| Semantic states | Neutral, success, warning and error; do not communicate state with color alone |
| System bars | Status and navigation bar colors/icons follow active theme |
| Themes | System, light and dark modes |
| Motion | Purposeful, brief transitions and feedback; avoid decorative motion |
| Accessibility | Content descriptions, roles, focus order, TalkBack labels and high-contrast text |

Source: `ui/theme/Color.kt`, `ui/theme/Theme.kt`, `ui/components/UnityHubComponents.kt`.

## 2. Reusable UnityHub Compose components

The shared components live in `app/src/main/java/com/unityhub/app/ui/components/UnityHubComponents.kt`.

| Component | Use |
|---|---|
| `UnityHubSectionHeader` | Shared section title, optional supporting line and optional action |
| `UnityHubSurfaceCard` | Low-elevation surface card with standard border, shape, content inset and optional semantic container color |
| `UnityHubStatusChip` | Compact label for role, status or state |
| `UnityHubInlineFeedback` | Inline neutral, success, warning, offline or error feedback with optional action |
| `UnityHubEmptyState` | Factual empty-state title, optional description and next action |
| `UnityHubLoadingState` | Reusable inline or centered loading indicator and label |
| `UnityHubSearchField` | Labeled search input with leading search icon and accessible clear action |
| `UnityHubPrimaryButton` | Primary filled action with loading and disabled states |
| `UnityHubIconButton` | Icon-only action with required accessible description and 48 dp minimum target |
| `UnityHubMetricCard` | Compact value/label card for dashboard, assignment and member metrics |
| `UnityHubSettingsToggle` | Standard settings row with a description and native switch |
| `UnityHubInfoRow` | Aligned read-only label/value pair for account and detail screens |
| `UnityHubFilterChip` | Shared 48 dp minimum filter chip with Material 3 selected semantics |
| `UnityHubLabeledTextField` | Labeled form field with validation, supporting text, placeholders, keyboard options and visual transformations |
| `UnityHubSectionDivider` | Quiet theme-aware divider between related settings groups |
| `UnityHubConfirmDialog` | Shared confirmation dialog with destructive styling, loading state and gated dismiss/confirm actions |
| `UnityHubAvatar` | Circular member/profile identity with photo, initials or person-icon fallback |
| `UnityHubListItem` | Consistent one/two-line list row with optional leading and trailing slots |
| `UnityHubActionRow` | Touch-friendly icon-and-label secondary or destructive action |
| `ChurchExternalActionRow` | Accessible, full-row external action with a visible value and concise action label; omit click semantics for invalid destinations |
| `UnityHubSelectableCard` | Theme-aware selectable surface with explicit selected border; used for conversation selection |
| `UnityHubExpandableCard` | Controlled expandable card with accessible expand/collapse action and optional leading slot |
| `UnityHubProgressIndicator` | Labeled, bounded progress display for onboarding and team coverage |
| `UnityHubChecklistItem` | Accessible completed/incomplete row with a contextual next action |
| `UnityHubSpacing` | Shared spacing tokens |
| `UnityHubFeedbackTone` | Semantic feedback tone enum |

Existing branding remains in `UnityHubBranding.kt`: logo mark, wordmark and branded loading screen.

## 3. Application structure and navigation

- Splash/loading screen and authenticated workspace entry.
- Top app bar with current destination, back navigation and contextual actions.
- Four core bottom destinations: **Home, Songs, Services and Profile**.
- Emphasized center action: **Song** by default and **Setlist** while on Songs.
- Community, Team management, Team Chat, shared files, Notifications, Settings and member details remain secondary destinations.
- Support Android system back, in-app tab history, push/deep-link navigation and return-to-origin behavior.
- Use scrollable containers and lazy lists for long content; preserve scroll position when returning where applicable.
- Pull-to-refresh belongs to content screens and should only trigger when the list is at its top.

## 4. Buttons and action controls

- Filled primary, tonal/secondary, outlined, text and destructive buttons.
- Icon-only and overflow buttons with meaningful content descriptions.
- Floating action button and contextual center navigation action.
- Default, pressed, focused, disabled, loading, success and error states.
- Create, edit, delete, refresh, retry, copy, share, upload, download, undo and confirmation actions.
- Switches, checkboxes, radio buttons, toggle buttons and segmented selections.

## 5. Forms and input

- Single-line and multiline text fields with labels, supporting text, placeholders and validation.
- Email, password, phone, numeric, OTP/PIN and masked inputs.
- Search fields with clear action and search suggestions when useful.
- Dropdowns, searchable dropdowns, checkboxes, radio buttons, switches, chips and multi-select.
- Date/time pickers, date ranges, sliders, steppers and rating inputs when relevant.
- File and image pickers; upload progress, required markers, character counters, input masks and retained form values after errors.
- Handle keyboard/IME visibility so submit actions remain reachable.

## 6. Cards, lists and content presentation

- Standard, outlined, tonal, interactive, expandable and selectable cards.
- Song, setlist, service, rehearsal, member, profile, file, folder, notification, task and event cards.
- Lazy vertical/horizontal lists, grouped/nested lists, selectable lists, swipe actions, reorderable lists and pagination.
- List leading/trailing icons, avatars, titles, subtitles, timestamps, status labels, badges and contextual actions.
- Metrics, key-value summaries, activity feeds and timelines.
- Keep card elevation and decoration restrained; use alignment and spacing for hierarchy.

## 7. Identity, profile and team

- User avatar, initials fallback, profile header, profile details and profile editor.
- Online/offline/busy presence indicators only when backed by real presence data.
- App role, ministry-position, membership and invitation status labels.
- Organization/team switcher and member permission/role management.
- Member directory rows, join requests, invitation actions, account settings and ownership management.

## 8. Feedback, notifications and state

- Snackbar/toast, inline feedback, banners, confirmation/alert dialogs and tooltips.
- Unread dot/count, notification badges, read/unread states and notification actions.
- Spinner, progress bar, skeleton/shimmer only where it communicates meaningful loading.
- Empty, success, warning, offline, reconnecting, retry and failure states.
- Pending sync, sync success/failure, last-sync time and conflict handling.
- Keep internal synchronization details out of the main workflow unless a user action or problem requires them.

## 9. Dialogs, sheets and menus

- Alert, confirmation and destructive-confirmation dialogs.
- Modal/persistent/expanded bottom sheets and side sheets.
- Dropdown, overflow, contextual menus and action sheets.
- Image, document and media previews; search, sort and filter dialogs.
- Permission prompts, onboarding overlays, coach marks and spotlight guidance.

## 10. Search, filtering and sorting

- Global and local search fields, suggestions, clear action and recent searches where appropriate.
- Search results, matched-term highlighting, loading and no-results states.
- Filter chips, filter panels, category/status/date filters, multi-select and clear-all.
- Sort selectors and direction toggles for date, name, relevance or supported custom ordering.
- Keep active filters visible and make clearing them straightforward.

## 11. Media and files

- Image thumbnail, gallery, cropper, zoomable/full-screen viewer and upload preview.
- Audio/video playback controls, seek bar, duration, waveform and mini-player where needed.
- File picker/uploader/downloader, attachment preview, file type/size, transfer progress, rename/move/copy/delete and folder navigation.
- Keep shared organization-library files separate from per-conversation attachments.

## 12. Communication and chat

- Conversation list, direct/group/organization conversations and group information.
- Incoming/outgoing/system message bubbles, timestamps, date separators, unread dividers and delivery/read states.
- Reply, edit, delete, forward, pin, copy, reactions, mentions and long-press contextual actions.
- Composer, attachment picker, emoji/reaction picker, voice-message recording/playback and link previews.
- Typing/presence/reconnect indicators, realtime updates, stable pagination, scroll anchoring, draft preservation and failed-send retry.
- Provide accessible non-gesture alternatives for message actions.

## 13. Calendar, service planning and tasks

- Month/week/day/agenda calendars, event detail/editor, RSVP and attendance.
- Service plans use shared section headers, search fields, status/view filter chips, service cards, status chips, inline error feedback, loading and empty states. Refresh requests are serialized, load failures with no cached records use a retry state instead of a false 'no services' message, and calendar-mode filters remain horizontally scrollable.
- Service calendar day cards use shared surfaces and semantic status chips; selected-day empty states use the shared surface pattern.
- Service detail uses shared offline/read-only surfaces, notes cards, run-sheet summary surfaces, setlist item cards, loading and permission-aware empty states. Team assignment sections use shared section headers, surface cards, semantic response chips, loading/empty/error feedback and shared ministry-role filter chips while retaining offline snapshots and assignment actions. Rehearsal list/calendar filters, cards, retry feedback and empty/loading states use the same shared component library.
- Service plans, run sheets, templates, rehearsal schedules and assignment views retain their existing scheduling, editing, attendance and assignment behavior. Rehearsal refreshes are guarded against overlap, selected-roster requests ignore stale responses, and both calendar and list modes share filtered empty states. Rehearsal details, availability, roster summaries and attendance rows use the shared surface, status, search, filter and feedback components; invite forms display user-facing role labels.
- Task/checklist, status, priority, due date, assignment, completion progress and history.
- Timeline and drag/reorder patterns only where they improve the planning workflow.

## 14. Analytics and visualization

- Metric/KPI cards, trend indicators, progress rings and sparklines.
- Bar, line, area, pie, donut, stacked chart, heatmap and timeline when supported by actual data.
- Legend, tooltip, date range and export actions.
- Provide a text equivalent and never communicate a value or status through color alone.

## 15. Authentication, onboarding and account

- Splash, login, registration, forgot/reset password, email/OTP verification and recovery.
- Password visibility, confirmation and inline field validation.
- Organization create/join, invitation acceptance and approval states.
- Getting Started checklist, first-use guidance and contextual permission education.
- Home Getting Started uses a reusable expandable surface, shared linear progress indicator, accessible checklist rows, completion state and retry feedback. Progress is derived from songs, setlists, service plans, rehearsals and workspace membership; task copy/actions adapt to the member's role.
- Community Hub reuses the same labeled progress component for ministry coverage, and uses shared metric/surface cards, filter chips, status chips and loading/empty/error feedback.
- Profile, security, privacy, session, connected account, data export and deletion settings.

## 16. Settings and preferences

- Account, security, privacy, notification, theme, language, font size, accessibility, offline and storage preferences.
- Theme modes: system, light and dark.
- App version, update check, release notes, terms, privacy policy, support and feedback.
- Settings remain secondary navigation, not a primary bottom destination.

## 17. Gestures and touch interactions

- Tap, long press, swipe, edge-swipe back, pull-to-refresh, pinch zoom, drag/drop, reorder and fling.
- Swipe-to-reply/archive/delete only when discoverable and paired with an accessible alternative.
- Keyboard/IME handling, haptic feedback preferences and gesture conflict handling.
- Preserve screen state and scroll position across navigation and lifecycle changes.
- Do not let a child gesture prevent the expected Android back or list scrolling behavior.

## 18. Empty, loading, error and offline states

- Empty states for songs, setlists, members, conversations, messages, files, notifications, events and search.
- Initial/inline/pagination/refresh/media/upload/download loading.
- Validation, network, permission, authentication, server, timeout and storage errors.
- Offline read-only content, queued responses, cached data, pending uploads, reconnect, retry and conflict states.
- Explain unavailable actions and retain drafts/form values after failed requests.

## 19. Accessibility and mobile usability

- Content descriptions for icon-only controls; semantic roles, labels, headings and selected/expanded states.
- TalkBack announcements for meaningful loading, errors and state changes.
- 48 dp+ touch targets where practical; visible focus, logical focus order and keyboard support.
- Dynamic font scaling, wrapping text, adequate contrast, non-color status cues and reduced-motion support.
- Validate narrow widths, long names, translated labels and at least 1.3x–2.0x font scale.

## 20. Native Android and lifecycle integration

- System status/navigation bars, Android back, keyboard/IME, clipboard, share intents and deep links.
- Camera, photo/file picker, microphone, notification and biometric permissions.
- Push/local notifications, notification channels/actions and notification-to-screen routing.
- Foreground/background/resume, state restoration, background work, update prompts and crash recovery.

## 21. Screen coverage map

| Screen / area | Shared components and patterns |
|---|---|
| Home | Section headers, metric cards, shared service/assignment surface cards, semantic response and service-status chips, loading/empty/error feedback, pull-to-refresh |
| Songs / Setlists | Shared search field, reusable filter chips, surface cards, semantic offline status surface, inline error feedback with retry, shared loading/empty states, permission-aware Add Song empty-state action |
| Services / Rehearsals | Shared service surfaces/status, search, view/status filters, empty/loading/error feedback, standard create/edit fields and shared copy confirmations |
| Team | Shared member surfaces with explicit profile/manage actions, role and ownership status chips, name/role/position search and combined role/position filters, sort chips, role-aware access descriptions, ownership-transfer surface, join requests, loading/error feedback, validated position fields and role/removal confirmations |
| Team Chat | Shared selectable conversation cards, list rows, unread count chips, message states, loading/empty/error feedback, composer and touch-friendly actions |
| Community Hub | Shared metric and surface cards, ministry coverage progress, semantic coverage chips, horizontally scrollable 48 dp period filters, participation summaries, service cards, loading/empty/error feedback and pull-to-refresh |
| Shared files | Search, category filters, file cards, upload progress, preview and confirmation |
| Notifications | Shared bordered surface cards, semantic unread chips, filter chips, inline errors, loading and empty states |
| Profile | Shared profile surfaces, section headers/dividers, role and ministry-position chips, social-link list rows, contribution metric cards, activity filters, loading/error/empty states and profile edit actions |
| Settings / Account | Fields, toggles, selectors, section headers and destructive confirmation |
| Account Settings | Shared account identity surface and role chip, reusable expandable section surfaces, shared appearance/font-size filter chips, settings toggles, aligned account values, standardized installed/latest release cards, loading/error/success feedback |
| Assignment Overview | Shared response-summary surface and section header, metric cards, search, response filters, status chips, assignment cards and empty/loading/error feedback |
| Service Assignments | Shared section header, assignment surface cards, response status chips, offline/error feedback, loading and permission-aware empty states, shared ministry-role selection chips |
| Member Profile | Shared profile surface with consistent role and ministry-position chips, participation metric cards, semantic service/rehearsal status chips, activity empty states and loading/error feedback |
| Rehearsals / Calendar | Shared rehearsal surfaces, search field, time/status/view filter chips, inline retry feedback, loading and permission-aware empty states; shared rehearsal list cards and calendar empty state |
| Setlists / Templates | Shared search, access/status labels, surface cards, fields, destructive confirmations, empty/loading/error feedback and dialog states |
| Offline Workspace | Shared offline status chip and surface card, preserving cached read-only behavior |
| Song Chart | Shared performance-settings surface, chart-loading, chart-error and empty-chart feedback |
| Authentication | Labeled fields, validation, primary action, loading and recovery feedback |

### Songs library implementation note

The Songs library screen now uses the shared section header, filter chips, surface cards, inline error feedback, loading state, and empty state. The offline-copy notice retains its semantic container color and read-only explanation. The empty-library action is shown only to members with song-edit permission. Search, sorting, category filtering, favorites, import, song editing/deletion, chart opening, and offline behavior remain on their existing handlers.

## 22. Regression and release checklist

- [ ] Run unit tests and the debug APK build.
- [ ] Verify Home, Songs, Services and Profile plus the contextual center action.
- [ ] Verify Community, Team, Chat, shared files, Notifications and Settings remain reachable.
- [ ] Verify Android system back, in-app back, tab history and push notification deep links.
- [ ] Verify light, dark and system themes.
- [ ] Check the smallest supported phone width and 1.3x / 2.0x font scale.
- [ ] Perform a TalkBack pass for navigation, fields, dialogs, message actions and state feedback.
- [ ] Verify keyboard/IME, pull-to-refresh and gestures on a physical device.
- [ ] Verify offline cached reads, queued changes, reconnect and sync retries.
- [ ] Confirm UI changes do not alter role permissions, database access or existing feature workflows.

Automated build success does not replace physical-device, accessibility-service or two-account realtime testing.
