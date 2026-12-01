# Community Authorization QA

The Community migration must be tested as real authenticated roles, not only by inspecting policy names and expressions. This suite runs inside the disposable PostgreSQL container in the existing PR workflow.

## Automated coverage

- [x] Migration creates all seven Community tables with RLS enabled.
- [x] Structural pgTAP suite verifies grants and key policy predicates.
- [x] Community migration follow-up explicitly revokes `PUBLIC` and `anon` table privileges for all seven Community tables; authenticated access remains RLS-governed.
- [x] Multi-identity behavioral suite switches to the PostgreSQL `authenticated` role and sets distinct JWT subject claims.
- [x] Regular team member can read their own church profile but cannot read another organization's profile.
- [x] Private availability is owner-only; organization-shared availability is visible to members; leaders-only availability is hidden from ordinary members.
- [x] Leave request reasons are owner/leader scoped; a regular member cannot self-approve or set reviewer identity.
- [x] Draft and leaders-only announcements/events are not exposed to regular members.
- [x] Regular members cannot create church profiles, schedules, or events, or RSVP to unpublished events.
- [x] Regular members can create their own availability block and update their own RSVP for a published event.
- [x] Administrators can update the church profile, create service schedules, and review a member's leave request.
- [x] Non-members cannot read church profile data.
- [ ] Confirm the latest PR workflow passes both the structural and behavioral pgTAP suites after the anonymous-privilege hardening migration.

## Scope and limitations

The disposable PostgreSQL job is an inexpensive compatibility and authorization regression check. It does not run Supabase-hosted security/performance advisors, test Supabase Storage object policies, or guarantee identical behavior across every production extension/configuration. Production deployment remains a separate, explicitly approved release action.

## Manual checks still required

- [ ] Verify Community workflows with real admin, worship leader, team member, viewer, and non-member accounts on a physical device.
- [ ] Verify Storage upload/download policies for church logos and event media, if those paths are enabled.
- [ ] Verify offline cached church/member information does not expose private leave reasons or private availability.
- [ ] Verify account switching and session expiry clear cached Community data.
- [ ] Review database advisor output and resolved/transitive dependency licenses before release.
