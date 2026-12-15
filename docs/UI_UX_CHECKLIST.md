# UnityHub mobile UI/UX checklist

This checklist records the app-wide design baseline introduced in UnityHub 0.21.0. It is intended to keep new screens consistent instead of treating each screen as a separate visual system.

## Implemented in 0.21.0

- [x] **Brand consistency:** use the butter-cream canvas, forest-green primary, terracotta emphasis, muted-gold details, scalable logo mark, and coordinated light/dark palettes.
- [x] **Light and dark appearance:** follow the Android system appearance automatically; the Account settings screen explains this behavior.
- [x] **System chrome:** status-bar and navigation-bar colors and icon contrast follow the active app theme.
- [x] **Readable type hierarchy:** apply consistent headline, title, body, and label weights; use scalable typography and comfortable body line heights.
- [x] **Consistent control shapes:** establish shared Material 3 shape tokens for fields, menus, dialogs, and controls that use theme defaults.
- [x] **Navigation clarity:** use a surface-backed bottom bar, persistent text labels, a clear selected indicator, and non-duplicative icon semantics.
- [x] **Text contrast regression checks:** verify normal text color pairs in both palettes against the WCAG AA 4.5:1 contrast threshold.
- [x] **State feedback baseline:** preserve visible loading, empty, offline, and retry/error states already implemented across the dashboard, songs, services, notifications, and team workflows.
- [x] **Form feedback baseline:** preserve Material 3 labels, supporting text, invalid states, disabled submit states, and progress feedback in existing forms.

## App-wide component system

- [x] Create a documented UI/UX component inventory in `docs/UI_UX_COMPONENT_INVENTORY.md`.
- [x] Add reusable section headers, surface cards, status chips, inline feedback, empty states, loading states, search fields, primary buttons and accessible icon buttons.
- [x] Add a shared animated shimmer skeleton system for Songs, Setlists, Service Planning and Community, shaped to the content each destination displays.
- [x] Respect Android's system animator setting: use shimmer when enabled and a stable placeholder when animations are disabled.
- [x] Announce skeleton loading once per screen to TalkBack and hide decorative placeholder blocks from accessibility traversal.
- [x] Preserve available cached rows and snapshots during refreshes; use inline progress only for background filtering and refresh work.
- [x] Give first-use empty states one permission-aware primary action and give filtered no-result states one clear/reset action; avoid duplicating the same primary action in the section header.
- [x] Use progressive disclosure for secondary song/setlist filters, service status filters, ministry lists, participation details and long upcoming-service lists.
- [x] Add reusable progress indicators and accessible checklist rows for role-aware Getting Started guidance.
- [x] Reuse the labeled progress indicator for ministry coverage and standardize Community Hub metric, surface, status, filter and feedback components.
- [x] Apply the shared components to Home, Songs, Team, Community Hub, Notifications, Profile and Team Chat.
- [x] Expand the shared library with metric cards, settings toggles, aligned info rows, filter chips, labeled fields and section dividers.
- [x] Apply shared states and surfaces to Account Settings, Assignment Overview, Member Profile, Rehearsal Management and Calendar, Setlists, Service Templates, Offline Workspace and Song Chart.
- [x] Add a shared confirmation dialog with loading/destructive states and reuse it for team member/position removal, setlist deletion and service/template confirmations.
- [x] Extend the shared labeled field for placeholders, keyboard options and visual transformations; apply it to Team position, Service Planning and Service Template forms.
- [x] Standardize Service Planning and Team Management filters, cards, and loading/empty/error states.
- [x] Prevent overlapping Service Planning and Rehearsal reloads; preserve actionable failure states instead of showing failed requests as empty schedules.
- [x] Show the same no-results state in Rehearsal calendar and list modes, with horizontally scrollable time filters.
- [x] Ignore stale roster responses when the selected rehearsal changes and apply shared surfaces, status chips, search and response filters to attendance details.
- [x] Add role filters that combine with member search and ministry-position filters; reset stale selections when members or positions change.
- [x] Use explicit profile and permission-aware management actions on member cards instead of nested clickable surfaces.
- [x] Preserve the last consistent Team snapshot during failed reloads and distinguish saved changes from refresh failures.
- [x] Expose shared section headers as accessible headings and keep filter chips at a 48 dp minimum touch height.
- [x] Keep the existing brand palette, Material 3 theme, typography, shapes, light/dark modes and font scaling.
- [x] Keep Home, Worship, Studio, and Community as the four core bottom destinations; open My Profile from Community and Account settings.
- [ ] Manually verify the updated navigation and shared components on a physical Android device.

## Visual restraint and product credibility

- Prefer clear hierarchy, alignment, and restrained surfaces over stacked cards, floating tiles, glass effects, or decorative gradients.
- Do not use emoji, unicode stars, fake ratings, avatar clusters, mock activity, testimonials, or placeholder dashboard artwork as decoration.
- Use Material vector icons for recognisable actions and navigation only; avoid repeated decorative icons in content rows.
- Remove helper copy when the heading, field label, button, or current state already explains the same thing.
- Avoid uppercase micro-labels, artificial slogans, redundant badges, and repeated calls to action.
- Keep empty states factual and brief. Do not add paragraphs that explain obvious next steps.
- Keep motion purposeful; avoid ambient animated backgrounds and effects that do not communicate state.

## Required for every new or substantially revised screen

- [ ] Keep the primary task and next action visually obvious.
- [ ] Use a consistent spacing rhythm; group related controls and separate unrelated sections.
- [ ] Keep all interactive targets comfortably tappable (at least 48 dp where practical).
- [ ] Give icon-only actions a meaningful content description or tooltip; do not duplicate a visible label in TalkBack.
- [ ] Never use color alone to communicate status; pair color with text or an icon.
- [ ] Support scrolling and Android's font scaling without clipping essential content.
- [ ] Keep expandable rows and row-level selection controls at least 48 dp high, expose their role and expanded/selected state to TalkBack, and avoid duplicate nested click semantics.
- [ ] Check narrow-width layouts with long names, translated labels, and 1.3x–2.0x font scale; allow text to wrap rather than forcing fixed-height rows.
- [ ] Provide loading, empty, failure, success, and offline feedback appropriate to the screen.
- [ ] Validate input before submission and retain form values when an action fails.
- [ ] Keep destructive actions separate and confirm irreversible operations.
- [ ] Check keyboard/IME behavior so primary form actions remain reachable.
- [ ] Use full-screen Community editors for long, multi-section forms; keep the title and primary action visible while the form body scrolls.
- [ ] Avoid decorative animation, excessive shadows, gradients, and corner radii; use them only when they support hierarchy or feedback.

## Navigation and refresh

- [x] Keep four core bottom destinations: Home, Worship, Studio, and Community.
- [x] Emphasize the center Song / Setlist action and change its action based on the selected destination.
- [x] Keep Notifications in the top-right app-bar action with an unread badge.
- [x] Keep My Church, My Availability, and Events visible in a quick-access row near the top of the Community hub.
- [x] Use a full-screen editor for Events create/edit with a sticky action footer and scrollable, sectioned form.
- [x] Present Event details in the shared full-screen Community surface; keep long RSVP, attendee/check-in, waitlist, and reminder content scrollable with pinned Close and role-gated Edit actions (M74).
- [x] Show event start and end in the saved event timezone on cards and details, include overnight date rollover, and show organizer identity (M75).
- [x] Use the shared Monday-first six-week month grid across Availability, Events, Services, and Rehearsals; retain feature-specific markers and accessible date descriptions.
- [x] Keep Team management and Team Chat reachable without consuming a core bottom-navigation slot.
- [x] Support pull-to-refresh from the top of the Home dashboard.
- [x] Remove the dashboard offline-sync status card while preserving local queues, offline caches, WorkManager retries, and background uploads.
- [ ] Manually verify the center action, notification deep links, and Home pull-to-refresh on a physical Android phone.

## Song library and ChordPro experience

- [x] Search covers song titles, artists, keys, time signatures, ChordPro lyrics and chords, and song notes.
- [x] Run full-text filtering off the UI thread and show progress while results are refreshed.
- [x] Bound manual/imported ChordPro input and limit the live editor preview to a sample of large charts.
- [x] Parse saved song charts and Live Stage snapshots away from the UI thread; cancel obsolete work when the selected song or setlist item changes.
- [x] Bound saved chart display parsing to 12,000 rows and 8,192 characters per row; show when the rendered copy is shortened without changing the original ChordPro source.
- [x] Keep the original ChordPro text unchanged when showing a preview sample or transposed chart.
- [x] Add emulator regression coverage for live ChordPro preview updates, saved-chart opening/back navigation, switching between saved charts, and the oversized-chart fallback.
- [ ] Manually test a long imported chart, rapid song/setlist switching, and auto-scroll on a physical Android device.

## Community Hub

- [x] Use shared metric cards and bordered surface cards for community and participation summaries.
- [x] Show ministry coverage with a labeled progress indicator and semantic coverage status chips.
- [x] Use 48 dp shared filter chips in a horizontally scrollable attendance-period selector.
- [x] Standardize service cards, section headers, loading feedback, empty states and retry errors.
- [x] Load community information as one consistent snapshot and prevent overlapping refresh requests.
- [x] Show My Church announcement publication filters to leaders and personal read/unread state to each member, with explicit mark-read actions and notification deep-link acknowledgement (M71).
- [x] Test leader/member announcement filter visibility and behavior; verify owner-only read receipts and member write denial through Community RLS tests (M71).
- [ ] Manually verify announcement read/unread state between two member accounts and leader/member roles on a physical Android phone.
- [ ] Manually verify period-filter scrolling, service navigation and pull-to-refresh on a physical Android phone.

## Team Chat

- [x] Load conversation history in stable 50-message pages using a timestamp-plus-ID cursor; retain the reader's position when older pages are prepended.
- [x] Merge Realtime inserts into paginated history without duplicates and follow new messages only when the reader is already near the bottom.
- [x] Show the unread Team Chat notification count on the active workspace's Team tab and clear the signed-in member's alerts through the validated viewport read cursor, including older messages outside the loaded page.
- [x] Store one organization-scoped read cursor per member, prevent backward cursor movement, and show the current-member read count on each sent message.
- [x] Restrict read-state visibility to current organization members and updates to the signed-in member's own cursor.
- [x] Support the Android keyboard Send action as well as the visible Send button.
- [x] Retain an unsent draft after a message-send failure and keep the Send action at least 48 dp high.
- [x] Keep the organization shared-files library in its own Community destination instead of embedding it in Team Chat.
- [x] Separate organization reference-file uploads from conversation attachment uploads.
- [x] Keep the four core bottom-navigation destinations unchanged when opening Community resources.
- [x] Assign persistent categories when uploading files to the organization library.
- [x] Search shared files by filename, MIME type, or uploader and filter by category.
- [x] Sort shared files by newest, oldest, or filename without changing their access scope.
- [x] Keep conversation attachments out of the organization-library query.
- [x] Preview supported images, PDFs, plain text, and CSV files in-app; retain external viewing for other file types.
- [x] Let uploaders rename their own library files and change categories with column-scoped database permissions.
- [x] Let uploaders delete their own library files with confirmation and uploader-scoped Storage deletion.
- [ ] Manually verify category selection, search, filtering, sorting, previews, rename, deletion, and uploads on a physical Android phone.
- [ ] Manually verify shared-file upload, preview/open, rename, deletion, refresh, and compact Team member cards on a physical Android phone.
- [ ] Manually verify keyboard behavior, TalkBack announcements, read receipts between two accounts, and incoming-message scrolling on physical Android devices.

## Release validation

- [x] Automated unit tests and the debug APK build run in GitHub Actions.
- [ ] Perform a manual TalkBack pass.
- [ ] Check the smallest supported phone width and larger font scale (at least 1.3x and 2.0x).
- [ ] Verify light and dark appearance on a physical Android device.
- [ ] Verify the keyboard and navigation gestures on a physical Android device.

The unchecked release checks require physical-device or accessibility-service testing; a successful CI build does not replace them.


- [x] Provide a screen-scoped **Recently changed** affordance with Undo and Redo for high-impact setlist, service run-sheet and announcement edits; make failed reversals retryable without losing the history entry.


- [x] Add a shared adaptive workspace content frame: preserve full-width app chrome, keep compact phones edge-to-edge, and center wide-screen content within a 960dp readable canvas.
- [x] Cover adaptive width rules with unit tests and phone/tablet content bounds with Compose UI tests.
- [ ] Manually verify landscape, split-screen, tablet, and large-font layouts on physical Android devices.


- [x] Centralize root app-bar action and bottom-navigation visibility so nested destinations consistently hide root navigation chrome.
- [x] Hide bottom navigation and root actions on member-profile overlays while preserving the Community hub's selected-tab behavior.
- [ ] Manually verify root and nested navigation, notification deep links, and system Back on a physical Android device.


- [x] Persist pending notification/deep-link target identifiers across Android activity recreation.
- [x] Use the same destination precedence for toolbar Back and Android system Back to prevent divergent navigation behavior.
- [ ] Manually verify notification deep-link restoration and nested Back behavior after rotation and process recreation.


- [x] Resolve notification deep-link destinations through a pure, unit-tested priority rule.
- [x] Fall back to Notifications for malformed or cross-organization Community targets.
- [ ] Verify push routing across organization accounts and mixed-target notification payloads on physical Android devices.


- [x] Clear stale nested-screen state and pending target IDs before handling each new notification deep link.
- [x] Treat blank notification identifiers as missing and trim incoming route identifiers.
- [ ] Verify sequential deep links across destinations on physical Android devices.


- [x] Restrict service-plan and rehearsal notification deep links to the active organization.
- [ ] Verify cross-organization service and rehearsal notification behavior on physical devices.


- [x] Use a sectioned full-screen My Church profile editor with persistent Save/Close actions; keep all profile fields scrollable and show save errors without dismissing the form.
- [ ] Verify My Church profile editor keyboard insets, TalkBack order, large font scale, and compact/wide layouts on physical Android devices.


- [x] Display the current organization name in the Home My Church summary even when optional profile fields are unset.
- [x] Display only configured church details and select the true next weekly service across schedule time zones.
- [x] Keep a single explicit Details action on the Home church summary; verify the action and blank-field behavior with Compose tests.
- [ ] Manually verify the Home summary with unconfigured and configured church profiles, multiple time zones, and large text on a physical Android device.


- [x] Keep selected-day availability coverage aligned with active member/ministry/search filters; count distinct members and clearly separate no-visible-response from Unavailable without inferring private entries (M72).


- [x] Add Events From / Through date controls in the filter dialog; apply selected bounds consistently to list, month and agenda views, including recurring occurrences (M73).


- [x] Preserve event local date/time in the saved IANA timezone when editing; retain valid DST offsets and reject nonexistent spring-forward wall times (M76).


- [x] Use the shared full-screen Community editor for My Church contact and service schedule forms; keep Save/Close pinned, show write errors inline, and disable dismissal while saving (M77).


- [x] Make configured My Church address/contact/social details actionable with accessible, permission-free map, dialer, mail and browser handoffs; invalid values remain visible without being launched (M78).
- [ ] Manually verify external app handoff, TalkBack action labels, and large-font/compact layouts for My Church details on a physical Android device.

- [x] Replace the GitHub auth option with Facebook; keep Google and Facebook sign-in actions visually balanced with recognizable provider marks (M79).
- [x] Show field-level red borders only for invalid email/password input or a confirmed invalid-credentials response; keep neutral focus styling forest green (M79).
- [x] Use “Create an account” and “Team Role” copy; remove the long signup role explanation below the selector (M79).
- [ ] Verify Google/Facebook provider credentials, OAuth handoff/deep-link return, account sign-in after Supabase service restoration, and accessibility on a physical Android device (M79).
