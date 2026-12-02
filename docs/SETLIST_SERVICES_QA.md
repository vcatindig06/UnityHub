# Setlist & Services QA

This checklist tracks the PR #74 setlist, service-planning, calendar, and rehearsal behavior. It does not authorize production release.

## Automated and code-level regression work

- [x] Setlist minimum-song and validation rules have unit coverage.
- [x] Custom setlist filters and sort orders have deterministic unit coverage.
- [x] Drag reorder now restores the last confirmed order if the persistence request fails.
- [x] Completed service status uses the same success semantic in list cards and calendar cards/markers.
- [ ] Confirm the latest Android unit-test, debug APK, and Compose emulator workflow passes after these fixes.

## Physical-device checks still required

- [ ] Open a song from a setlist row; verify taps open the chart and long-press begins reorder without accidental navigation.
- [ ] Reorder several rows, including dragging to the first and last positions; verify saved order survives leaving and reopening the setlist.
- [ ] Simulate loss of network during reorder; verify the UI returns to the server-confirmed order and shows an actionable error.
- [ ] Verify bookmark, rename, duplicate, delete, cover upload, notes, and minimum-two-song restrictions with manager and viewer roles.
- [ ] Verify custom filters (bookmarked, five-plus songs, ten-plus songs), search, and sort order remain correct after refresh.
- [ ] Verify Services opens in list view, with Month and Week available as secondary views.
- [ ] Navigate across month boundaries and select days with multiple services; verify date labels, status markers, and selected-day details.
- [ ] Verify Draft, Published, Completed, and Cancelled use consistent labels and semantic colors in cards, calendar markers, and legend.
- [ ] Verify the Awaiting state remains amber and is not confused with destructive/error states.
- [ ] Verify offline service snapshots are clearly labeled and all management actions remain disabled while viewing cached data.
- [ ] Verify rehearsal status changes, assignment responses, roster filters, attendance, and service-plan linking with manager and member roles.
- [ ] Verify system Back from service detail and rehearsal detail returns to the correct parent screen without exiting the app.
- [ ] Verify TalkBack labels, large font scale, touch targets, and no clipped calendar/status content.

## Release gate

Automated checks do not replace device testing for gesture recognition, calendar navigation, role-based interactions, offline behavior, and accessibility. Keep PR #74 and stable release publication on hold until the physical-device checks and other release gates are complete.
