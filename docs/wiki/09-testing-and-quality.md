# 9. Testing and quality

## Automated checks

The baseline command is:

```bash
./gradlew clean testDebugUnitTest assembleDebug
```

Add focused unit tests for pure rules and transformations. Good candidates include:
- ChordPro parsing and chart bounds.
- Search/filter/sort rules.
- Service calendar and run-sheet calculations.
- Service-template copying and snapshot preservation.
- Rehearsal calendar and roster calculations.
- Offline scope and queue eligibility.
- Navigation/back-stack decisions.
- Update manifest and APK validation rules.

## Manual regression matrix

| Area | Essential checks |
|---|---|
| Authentication | Register, sign in/out, recovery deep link, expired session |
| Workspace | Create organization, request to join, approve/decline, switch workspace |
| Roles | Admin/member restrictions, owner protection, ownership transfer, last-admin safeguard |
| Songs | Search, favorites, edit permissions, import/export, chart preview, transpose, auto-scroll |
| Services | Create/edit, filters, setlist order, template append, run sheet, Live Stage |
| Rehearsals | Schedule, invite, response, reminders, attendance, offline response |
| Chat | Everyone/direct/group, membership, pagination, realtime, reactions, attachments, voice notes |
| Shared files | Upload, preview, search, category, rename, delete, signed access |
| Notifications | Unread counts, mark read, realtime, deep links, push recipient scope |
| Offline | Cached reads, queued responses, account isolation, retry and sign-out |
| Updates | Manifest, download integrity, package/signature checks, Android install approval |
| Accessibility | TalkBack, font scale, focus order, contrast, touch targets |

## Security testing

Use at least two test organizations and multiple users with different roles. Verify denied access directly against Supabase APIs/SQL policies, not only through the app UI.

Test:
- Cross-organization SELECT and mutation denial.
- Non-member conversation access denial.
- Notification recipient isolation.
- Member self-response constraints.
- Owner/admin role constraints.
- Storage path and object access restrictions.
- Restricted column updates such as notification read timestamps.

## Device coverage

Test API 26 or the lowest supported runtime where practical, plus a current Android version. Include a low-memory device profile, small display, keyboard-visible state, and dark/light/system themes.

## Definition of done

A change is ready for review when:
- The behavior is implemented and scoped.
- Existing navigation and features remain intact.
- Loading, empty, error, and disabled states are handled.
- Accessibility and theme behavior are considered.
- Tests/build pass or known failures are clearly recorded.
- Related docs and migration notes are updated.
- No secrets, local files, or generated artifacts are committed.
