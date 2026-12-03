# UnityHub — Community notification delivery QA

**Milestone:** M20  
**PR:** [#79](https://github.com/vcatindig06/UnityHub/pull/79)  
**Merged commit:** `14ce8b85970dd57b0dccb99d226a7712d270c2c1`  
**Validation run:** [Android build run #876](https://github.com/vcatindig06/UnityHub/actions/runs/47008369937)  
**Production migration:** `20261203011007` (`community_notification_delivery`)  
**Push Edge Function:** `send-notification-push`, version 10

## Behavior

### Church announcements

- Draft announcements do not send alerts.
- Newly published, currently effective announcements notify only the selected audience: all organization members or leaders.
- The publishing actor does not receive their own alert.
- Re-saving an already-published announcement does not send duplicate alerts unless its audience or publication timestamp changes.
- Notification content contains the announcement title. The notification references the announcement ID so the app can open the corresponding item in My Church.

### Leave requests

- A pending request created directly, or a saved draft moved to pending, notifies the church administrators and worship leaders.
- A pending request withdrawn by its owner notifies those leaders so they can re-evaluate coverage.
- Approval, decline or cancellation notifies only the requesting member.
- Notification text does not include the leave reason, private notes, handoff details or reviewer note.
- Notification taps open My Availability and select the request's start date.

## Authorization and delivery

- Trigger handlers live in the non-exposed `private` schema, are `SECURITY DEFINER`, and set an empty `search_path`.
- Direct function execution is revoked from `PUBLIC`, `anon` and `authenticated`. The handlers run only through table triggers.
- Notification inserts are performed by the database triggers. Authenticated clients do not receive INSERT privileges on `public.notifications`.
- Existing notification RLS remains recipient-scoped for reads. Updates remain restricted by the recipient policy and the existing column-level `read_at` grant.
- The existing signed database webhook continues to authenticate the notification ID before invoking `send-notification-push`.
- Edge Function v10 selects and forwards `announcement_id` and `leave_request_id` in the data-only FCM payload. Existing device preference filtering and token cleanup remain in place.

## Automated verification

The PR workflow's disposable PostgreSQL job passed the existing Community schema/RLS checks, multi-identity behavioral tests, workflow completion tests, and 26 notification-delivery assertions. The assertions cover audience scoping, excluding the announcement author, no draft alerts, duplicate suppression, leader-only alerts, leave submission/withdrawal, requester-only decisions, private reason redaction and recipient-only reads.

Android unit tests, debug APK assembly, workspace navigation emulator UI tests, and isolated test-channel publisher validation also passed in the same run. The stable publisher step was skipped, as intended.

## Production verification

- Migration `20261203011007` is recorded in the UnityHub Supabase project.
- `announcement_id` and `leave_request_id` exist on `public.notifications`.
- Announcement publish and leave insert/status triggers are present.
- The expanded notification type constraint is present.
- `public.notifications` retains RLS. Authenticated can select notifications and update only `read_at`; authenticated cannot insert. Anon cannot read or update.
- The trigger handlers are not executable by authenticated or anon.
- Edge Function `send-notification-push` is active at version 10 and contains both new FCM data fields.
- The latest security scan returned the same 10 pre-existing authenticated-callable SECURITY DEFINER warnings and the existing leaked-password-protection warning; the new private trigger handlers did not add findings.

## Physical-device follow-up — still required

- [ ] Install the latest signed main APK and verify a published organization announcement reaches a team member.
- [ ] Verify a leaders-only announcement reaches administrators/worship leaders but not ordinary team members.
- [ ] Verify a submitted or withdrawn leave request alerts leaders without disclosing the private reason.
- [ ] Verify an approved/declined/cancelled request alerts only its requester.
- [ ] Tap announcement and leave alerts from a cold and warm app state; confirm My Church highlights the announcement and My Availability selects the request date.
- [ ] Verify Android 13+ notification permission behavior and per-category notification preferences.
- [ ] Repeat with notification permission disabled and confirm in-app notification records remain visible.
- [ ] Verify account switching never opens another organization's notification target.
- [ ] Verify expired or no-longer-visible announcements show a safe unavailable state.

**Release status:** This milestone does not publish a stable update. Stable release QA remains held by the product owner.
