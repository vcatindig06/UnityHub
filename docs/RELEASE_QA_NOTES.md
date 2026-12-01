# UnityHub — Release QA Notes

**Snapshot date:** 2026-12-01 · refreshed after PR #74 head `907d64e`  
**Repository:** `vcatindig06/UnityHub`  
**Roadmap PR:** [#74](https://github.com/vcatindig06/UnityHub/pull/74)  
**Scope:** Release validation only. No production migration or data changes were made.

## 1. Android build evidence

The latest combined PR head `907d64ebe14d67f6a2a1d20e2c7c41331eaecd58` passed GitHub Actions run [46648387519](https://github.com/vcatindig06/UnityHub/actions/runs/46648387519). This supersedes the earlier run references below for Android CI status.

| Check | Result |
|---|---|
| Java / Android SDK / Gradle setup | Passed |
| Supabase mobile build configuration check | Passed |
| Gradle wrapper validation | Passed |
| App version vs update manifest | Skipped for PR build; test-channel publisher generated the monotonic PR version |
| `testDebugUnitTest` | Passed |
| `assembleDebug` | Passed |
| Workspace navigation Compose UI emulator tests | Passed |
| Debug APK artifact upload | Passed |

Artifact: `unityhub-debug-apk` (GitHub Actions artifact; archive size about 28.3 MB). The artifact is a debug test build, not a signed production release. The stable signed in-app publication step was skipped for this pull-request run, as expected. The separate PR-only test publisher succeeded and published `0.71.0-test.777` to `unityhub-updates-test`.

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

## 4. Zero-cost database validation

The paid Supabase development-branch route was declined in favor of a zero-cost disposable PostgreSQL service inside GitHub Actions. The existing Android PR workflow now starts a temporary Supabase-compatible PostgreSQL container, bootstraps the minimum auth/organization schema, applies only the Community migration, and runs `supabase/tests/community_rls.test.sql`. The container is destroyed when the job ends.

The Community SQL job passed in Android workflow run [46655436654](https://github.com/vcatindig06/UnityHub/actions/runs/46655436654): baseline bootstrap, Community migration, all 44 pgTAP assertions, and container cleanup succeeded. No Supabase development branch was created and production was not touched.

**Scope limitation:** this validates PostgreSQL migration compatibility and the committed catalog/schema/policy-expression assertions. It does not run Supabase hosted security/performance advisors or simulate a complete set of authenticated users against production-equivalent RLS. Add behavioral multi-identity tests to the disposable environment before treating Community authorization as signed off.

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

A stable-channel installation cannot discover the test channel without first installing one signed PR artifact manually. Once that bootstrap APK is installed, later PR builds can be discovered and installed through Account → About's update checker. The PR workflow verified the Supabase secret API key, uploaded the signed test APK and manifest, then fetched the public manifest back and verified its latest version. Run [46648387519](https://github.com/vcatindig06/UnityHub/actions/runs/46648387519) confirms successful publication of `0.71.0-test.777`. Physical-device discovery/installation is still pending. No database migration or stable production release is involved.


## 11. Latest combined PR validation — 2026-12-01

| Evidence | Result |
|---|---|
| PR head | `907d64ebe14d67f6a2a1d20e2c7c41331eaecd58` |
| Base relationship | 115 commits ahead of `main`; 0 commits behind at validation time |
| GitHub Actions run | [46648387519](https://github.com/vcatindig06/UnityHub/actions/runs/46648387519) — success |
| Unit tests | Passed (`testDebugUnitTest`) |
| Debug APK | Passed (`assembleDebug`) |
| Workspace navigation Compose emulator tests | Passed |
| Debug APK artifact | Uploaded: `unityhub-debug-apk`, 28,341,850 bytes |
| Artifact SHA-256 | `7c2e491ad3b08ce2eedcc92bc308f18ec89965b9d142466e4f86982419e690d5` |
| PR test update | Published and manifest read-back verified: `0.71.0-test.777` in `unityhub-updates-test` |
| Stable update channel | Not modified; stable publisher skipped |
| Production database | Unchanged; Community migration not applied |

The job completed successfully. Non-blocking runner/toolchain warnings remain: deprecated `actions/setup-java@v4`, Node 20 compatibility warnings for several Actions, Android `sdkmanager` deprecation, and a deprecated Android `versionCode` API use in `AppUpdateManager.kt`. The emulator emitted transient ADB/network warnings, but the Compose UI test step completed successfully. These warnings should be cleaned up in a maintenance pass; they did not fail this workflow.

## 12. Remaining approval and release gates

1. **Staging database:** no development branches exist. The Supabase branch quote is US$0.01344/hour (approximately US$0.32/day or US$9.68 per 30 days if left running). Do not create it until the project owner explicitly approves the compute cost. After approval, create the isolated branch, apply the PR migration there, run pgTAP plus multi-identity behavioral RLS tests, run staging advisors, and delete the branch immediately after validation.
2. **Physical Android QA:** CI emulator tests are not a substitute for device testing of real audio, YouTube WebView/Referer, native PrintManager, reduced motion, long-press gestures, accessibility, and network transitions.
3. **Legal/supply chain:** Terms remain draft copy pending qualified jurisdiction-specific review. Generate and verify the resolved/transitive dependency license report before release.
4. **In-app test updates:** install the signed PR bootstrap artifact, then verify update discovery and installation from Account → About on a physical device. PR test publication success alone does not prove the device-side update flow.

**Decision remains: NOT READY FOR PRODUCTION RELEASE.** PR #74 remains open/draft. No production migration, stable update publication, or release was performed.


## 13. Zero-cost Community SQL and Practice Mode follow-up — 2026-12-01

| Evidence | Result |
|---|---|
| Integrated Android workflow | [46655436654](https://github.com/vcatindig06/UnityHub/actions/runs/46655436654) |
| Disposable Community SQL job | **Passed** |
| Community migration apply | Passed |
| pgTAP suite | Passed — 44 assertions |
| Temporary PostgreSQL cleanup | Passed |
| Supabase branch / production database | None created; production unchanged |
| Android unit-test + debug APK job | In progress at last check |
| Android emulator navigation tests | Pending behind the build/test step |
| Latest Practice Mode source | Visible metronome Start/Stop + beat counter; playback state is transient |
| Practice Mode expanded tests | Added; execution depends on the active Android workflow |

The first disposable SQL attempt failed because the harness replayed an unrelated historical FCM migration that requires `public.notifications`. The corrected workflow applies only the Community migration and passed. The duplicate standalone SQL workflow was removed; future runs use the SQL job integrated into the existing Android workflow to reduce duplicated Actions usage.

Practice Mode review found that the metronome timing engine existed without a user-facing Start/Stop control. That gap is fixed in the PR. The UI now reports beat count and a clear unavailable-audio state, keeps Stop enabled if tempo state changes, and does not persist the running flag across process recreation. Unit tests were expanded for tempo boundaries, BPM clamping, and YouTube URL host/format validation. Physical-device audio timing, YouTube, and PrintManager verification remains open.

**Release decision remains: NOT READY FOR PRODUCTION RELEASE.** PR #74 remains open/draft. No Community migration was deployed to production, no stable update was published, and no release was created.


## 14. Setlist & Services follow-up — 2026-12-01

Code review found and corrected two consistency/reliability issues:

- Setlist drag reorder was optimistic. If the repository write failed, the reordered list remained visible even though the server had not accepted it. The failure path now restores the original server-confirmed order before showing the error.
- Completed service plans used the Success semantic in list cards but Warning in calendar cards/markers. Completed now consistently uses Success in both locations; Cancelled remains Error and Draft remains Neutral.

A dedicated [Setlist & Services QA checklist](SETLIST_SERVICES_QA.md) covers physical-device checks for drag/drop, reorder failure recovery, setlist management, service calendar navigation, status semantics, offline safety, rehearsal roles, Back navigation, and accessibility. (The checklist is stored at `docs/SETLIST_SERVICES_QA.md`.)

These are code-level fixes only. Latest Android CI must pass after the changes, and physical-device verification remains outstanding. No production migration, merge, stable update publication, or release was performed.


## 15. Community behavioral authorization — 2026-12-01

The zero-cost SQL validation now includes a second pgTAP suite that executes queries as the PostgreSQL `authenticated` role with separate JWT subject claims. It seeds multiple organizations and identities and asserts that ordinary members cannot read another church, private availability, another member's leave reason, draft announcements/events, or leaders-only content. It also verifies member write restrictions (including self-approval and RSVP to draft events), member-owned availability/RSVP updates, administrator church-profile and schedule management, administrator leave review, and non-member denial.

The behavioral suite contains 19 assertions and is invoked after the existing structural Community suite by the disposable PostgreSQL job in `.github/workflows/android-build.yml`. This is stronger than checking policy names/expressions alone. **The 19 new assertions are not yet confirmed passing in a completed CI run**; treat Community authorization as pending until that run succeeds. Hosted Supabase advisors, Storage authorization, session/account-switching behavior, and physical-device tests remain separate gates.

No paid Supabase branch was created, no production migration was deployed, and no stable release was published.


## 16. Community authorization CI remediation — 2026-12-01

The first combined Community SQL run exposed a malformed pgTAP dollar-quoted statement in the new behavioral suite. It also reported three structural checks failing because the disposable Supabase-compatible bootstrap grants anonymous table privileges unless explicitly revoked. The PR now fixes the test quoting and adds `20261201150000_revoke_community_anon_table_privileges.sql`, revoking `PUBLIC` and `anon` from all seven Community tables while retaining authenticated access through the existing RLS policies. The workflow applies this follow-up migration before both suites. A new passing CI run is required; the previous run is failed and is not evidence of authorization sign-off.
