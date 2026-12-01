# UnityHub — Release QA Notes

**Snapshot date:** 2026-12-01  
**Repository:** `vcatindig06/UnityHub`  
**Roadmap PR:** [#74](https://github.com/vcatindig06/UnityHub/pull/74)  
**Scope:** Release validation only. No production migration or data changes were made.

## 1. Android build evidence

The combined roadmap commit `f29e9c74ac2fd2f3963edc71c7789e21528bf3c6` passed GitHub Actions run [46631580812](https://github.com/vcatindig06/UnityHub/actions/runs/46631580812).

| Check | Result |
|---|---|
| Java / Android SDK / Gradle setup | Passed |
| Supabase mobile build configuration check | Passed |
| Gradle wrapper validation | Passed |
| App version vs update manifest | Passed |
| `testDebugUnitTest` | Passed |
| `assembleDebug` | Passed |
| Workspace navigation Compose UI emulator tests | Passed |
| Debug APK artifact upload | Passed |

Artifact: `unityhub-debug-apk` (GitHub Actions artifact; archive size about 28.3 MB). The artifact is a debug test build, not a signed production release. The workflow's signed in-app publication step was skipped for this pull-request run, as expected for PR events.

## 2. Supabase production snapshot

The connected Supabase project is healthy and runs PostgreSQL 17.11.0.011 in `eu-central-1`.

| Check | Observed state |
|---|---|
| Supabase project | ACTIVE_HEALTHY |
| Public-schema tables | 29 |
| Existing development branches | None |
| Community tables present | None |
| Latest production migration version | `20261201045237` |
| Community migration `20261201090000_add_community_church_availability_events` | Not applied |
| Later chat-reaction migration `20261201123000_limit_chat_reactions_to_one_per_user` | Not applied |

The production schema currently has no `church_profiles`, `church_service_schedules`, `church_announcements`, `member_availability_blocks`, `member_leave_requests`, `church_events`, or `church_event_rsvps` tables. That is expected because the PR migration has not been deployed.

**Do not enable the new Community screens against production until the corresponding migration and RLS policies have been tested in an isolated staging database.**

## 3. Supabase advisor findings

A read-only advisor snapshot returned the following existing findings:

| Finding | Count / severity | QA interpretation |
|---|---|---|
| Leaked-password protection disabled | 1 warning | Enable in Auth security settings before release. |
| Authenticated users can execute public `SECURITY DEFINER` functions | 10 warnings | Reviewed the available definitions: each includes an `auth.uid()` check and a membership/role/ownership guard. Keep behavioral authorization tests; do not blindly revoke or convert these RPCs because they implement existing app workflows. |
| Multiple permissive policies | 3 warnings | Performance lint on member/ministry position SELECT and rehearsal assignment UPDATE; inspect only if changing those policies. |
| Unindexed foreign keys | 21 info | Review with query plans/workload before adding indexes. |
| Unused indexes | 22 info | Do not remove based on a low-traffic snapshot alone. |

The RLS/SECURITY DEFINER review is not a penetration test and does not replace multi-user behavioral tests. The new Community SQL migration has its own pgTAP structure/grants/policy-presence test, but the test currently checks catalog structure rather than exercising every user role against representative rows.

## 4. Staging database approval gate

No Supabase development branch exists yet. The Supabase management quote for one branch is **US$0.01344 per hour** while it is running (about **US$0.32 per day** or **US$9.68 per 30 days** if left running continuously).

Creating the branch incurs that ongoing compute charge. Do not create it until the project owner explicitly approves the cost. After approval:

1. Create an isolated Supabase development branch from the current project.
2. Apply the Community migration and any other PR migrations to that branch only.
3. Run pgTAP and multi-user RLS behavior tests for admin, worship leader, team member, viewer, and non-member identities.
4. Run Supabase security/performance advisors against the staging branch.
5. Record results and stop/delete the development branch when validation is complete to avoid ongoing compute charges.

Production migration deployment is a separate release action and is not authorized by this QA milestone.

## 5. Physical-device verification still required

- Splash transition, startup restoration, and reduced-motion behavior.
- My Church profile, schedules, announcements, and concise Home summary.
- Availability privacy: private, leaders-only, and organization visibility.
- Leave submission, owner withdrawal, and leader review.
- Event visibility, RSVP, status transitions, and timezone display.
- Setlist whole-row navigation, long-press reorder, and trailing actions.
- Chord spacing and chart rendering on narrow phones.
- Practice Mode chart parity, metronome tick timing/accent, and background stop.
- YouTube player behavior for embeddable and restricted videos, including the reported 152-4 case.
- Native printer chooser and preview, with Save as PDF and a physical printer where available.
- Android system back, larger font scale, TalkBack, and offline/error states.

## 6. Legal and supply-chain follow-up

- Terms of Service remain a draft pending jurisdiction-specific legal review.
- The direct-dependency open-source notices exist; complete and verify the resolved transitive dependency inventory before release.
- Confirm first-party Apache-2.0 coverage and trademark/brand notice against the final distribution model.

## 7. Release decision

**Current decision: NOT READY FOR PRODUCTION RELEASE.**

Android CI and the debug artifact are green. The Community schema is intentionally not deployed, staging behavioral tests require explicit approval for the hourly branch cost, and physical-device/legal checks remain open.


## 8. Community authorization regression guardrails (M13)

The PR adds 17 pgTAP assertions to `supabase/tests/community_rls.test.sql` (44 total assertions). In addition to table existence, RLS enablement, grants, and policy presence, the new checks inspect policy expressions for critical guardrails: authenticated organization membership, creator/organizer identity, audience and publication state, availability ownership/visibility, leave requester/reviewer separation, RSVP self-ownership, and organization scoping.

**Validation limitation:** these assertions inspect the installed policy definitions in PostgreSQL's policy catalog. They do not simulate multiple real authenticated users or prove that every row operation behaves correctly under RLS. The pgTAP suite has not yet been executed against the Community migration in an isolated staging database. Do not treat M13 as security sign-off. Staging branch creation still requires explicit approval because of its hourly compute cost. Production remains untouched.


## 9. PR test-build provenance (M14)

Debug builds now embed the GitHub Actions source branch/ref, source commit (12 characters), build event/channel, and workflow run number in BuildConfig. The Account → About screen displays these values only when `BuildConfig.DEBUG` is true. This makes tester reports traceable to the exact PR artifact without adding secrets or changing the production package identity.

Pull-request workflows upload `unityhub-debug-apk` but intentionally skip the signed Supabase update publisher. PR artifacts therefore do not appear in the installed app's normal update check. Download and install the workflow artifact directly; inspect the TEST BUILD section to confirm its provenance. Signing mismatch remains a possible first-install/reinstall boundary, so sync user data before uninstalling an existing installation.


## 10. Isolated in-app test channel (M15)

The Android updater now selects its manifest bucket from the build channel: stable builds use `unityhub-updates`; PR builds use `unityhub-updates-test`. The PR workflow creates/configures only the test bucket, uploads the persistent-key-signed APK under a monotonically increasing run-number version, writes the test manifest last, and reads it back to verify publication. The production bucket and production manifest are untouched.

A stable-channel installation cannot discover the test channel without first installing one signed PR artifact manually. Once that bootstrap APK is installed, later PR builds can be discovered and installed through Account → About's update checker. The PR workflow must confirm the Supabase secret API key is present and can publish the test bucket; this remains pending until the M15 CI run completes. No database migration or production release is involved.
