begin;

select plan(45);

select has_table('public', 'church_profiles', 'church profile table exists');
select has_table('public', 'church_service_schedules', 'church schedules table exists');
select has_table('public', 'church_announcements', 'church announcements table exists');
select has_table('public', 'member_availability_blocks', 'member availability table exists');
select has_table('public', 'member_leave_requests', 'member leave requests table exists');
select has_table('public', 'church_events', 'church events table exists');
select has_table('public', 'church_event_rsvps', 'event RSVP table exists');

select ok(
    (select relrowsecurity from pg_class where oid = 'public.church_profiles'::regclass),
    'church profiles enforce row-level security'
);
select ok(
    (select relrowsecurity from pg_class where oid = 'public.church_service_schedules'::regclass),
    'church service schedules enforce row-level security'
);
select ok(
    (select relrowsecurity from pg_class where oid = 'public.church_announcements'::regclass),
    'church announcements enforce row-level security'
);
select ok(
    (select relrowsecurity from pg_class where oid = 'public.member_availability_blocks'::regclass),
    'member availability enforces row-level security'
);
select ok(
    (select relrowsecurity from pg_class where oid = 'public.member_leave_requests'::regclass),
    'member leave requests enforce row-level security'
);
select ok(
    (select relrowsecurity from pg_class where oid = 'public.church_events'::regclass),
    'church events enforce row-level security'
);
select ok(
    (select relrowsecurity from pg_class where oid = 'public.church_event_rsvps'::regclass),
    'event RSVPs enforce row-level security'
);

select ok(
    has_table_privilege('authenticated', 'public.church_profiles', 'SELECT'),
    'authenticated members have profile read privilege (RLS still scopes rows)'
);
select ok(
    has_table_privilege('authenticated', 'public.member_availability_blocks', 'SELECT'),
    'authenticated members have availability read privilege (RLS still scopes rows)'
);
select ok(
    has_table_privilege('authenticated', 'public.church_events', 'SELECT'),
    'authenticated members have event read privilege (RLS still scopes rows)'
);
select ok(
    not has_table_privilege('anon', 'public.church_profiles', 'SELECT'),
    'anonymous users cannot read church profiles'
);
select ok(
    not has_table_privilege('anon', 'public.member_availability_blocks', 'SELECT'),
    'anonymous users cannot read member availability'
);
select ok(
    not has_table_privilege('anon', 'public.member_leave_requests', 'SELECT'),
    'anonymous users cannot read leave requests'
);

select ok(
    has_column_privilege('authenticated', 'public.member_leave_requests', 'reason', 'UPDATE'),
    'authenticated request owners may update their own leave reason while pending'
);
select ok(
    has_column_privilege('authenticated', 'public.member_leave_requests', 'reviewer_id', 'UPDATE'),
    'reviewer decision columns are available to authenticated leaders and remain protected by UPDATE RLS'
);
select ok(
    not has_column_privilege('anon', 'public.member_leave_requests', 'reviewer_id', 'UPDATE'),
    'anonymous users cannot change leave decision columns'
);

select ok(
    exists (
        select 1 from pg_policies
        where schemaname = 'public'
          and tablename = 'member_availability_blocks'
          and policyname = 'member_availability_visible_read'
          and cmd = 'SELECT'
    ),
    'availability has an explicit privacy-aware SELECT policy'
);
select ok(
    exists (
        select 1 from pg_policies
        where schemaname = 'public'
          and tablename = 'member_leave_requests'
          and policyname = 'member_leave_requests_leader_review'
          and cmd = 'UPDATE'
    ),
    'leave requests have a separate leader-review UPDATE policy'
);
select ok(
    exists (
        select 1 from pg_policies
        where schemaname = 'public'
          and tablename = 'church_events'
          and policyname = 'church_events_audience_read'
          and cmd = 'SELECT'
    ),
    'events have audience-aware SELECT policy'
);
select ok(
    exists (
        select 1 from pg_policies
        where schemaname = 'public'
          and tablename = 'church_event_rsvps'
          and policyname = 'church_event_rsvps_owner_insert'
          and cmd = 'INSERT'
    ),
    'event RSVPs have a self-only insert policy'
);


-- Authorization-expression regression guards. These assertions inspect the
-- actual policy predicates, not merely the existence of a policy name.
select ok(
    position('auth.uid()' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_profiles' and policyname='church_profiles_member_read'), '')) > 0
    and position('organization_members' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_profiles' and policyname='church_profiles_member_read'), '')) > 0,
    'church profile reads are bound to authenticated organization membership'
);
select ok(
    position('created_by' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_profiles' and policyname='church_profiles_leader_insert'), '')) > 0
    and position('worship_leader' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_profiles' and policyname='church_profiles_leader_insert'), '')) > 0,
    'church profile creation checks creator identity and leader role'
);
select ok(
    position('auth.uid()' in coalesce((select qual from pg_policies where schemaname='public' and tablename='member_availability_blocks' and policyname='member_availability_visible_read'), '')) > 0
    and position('visibility' in coalesce((select qual from pg_policies where schemaname='public' and tablename='member_availability_blocks' and policyname='member_availability_visible_read'), '')) > 0,
    'availability reads retain owner and visibility checks'
);
select ok(
    position('auth.uid()' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='member_availability_blocks' and policyname='member_availability_owner_update'), '')) > 0
    and position('organization_members' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='member_availability_blocks' and policyname='member_availability_owner_update'), '')) > 0,
    'availability updates preserve ownership and active organization membership'
);
select ok(
    position('pending' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='member_leave_requests' and policyname='member_leave_requests_owner_insert'), '')) > 0
    and position('reviewer_id' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='member_leave_requests' and policyname='member_leave_requests_owner_insert'), '')) > 0
    and position('auth.uid()' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='member_leave_requests' and policyname='member_leave_requests_owner_insert'), '')) > 0,
    'leave request creation is self-owned, pending, and has no reviewer'
);
select ok(
    position('pending' in coalesce((select qual from pg_policies where schemaname='public' and tablename='member_leave_requests' and policyname='member_leave_requests_owner_withdraw'), '')) > 0
    and position('withdrawn' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='member_leave_requests' and policyname='member_leave_requests_owner_withdraw'), '')) > 0
    and position('reviewer_id' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='member_leave_requests' and policyname='member_leave_requests_owner_withdraw'), '')) > 0,
    'request owners can only withdraw pending requests without writing reviewer fields'
);
select ok(
    position('reviewer_id' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='member_leave_requests' and policyname='member_leave_requests_leader_review'), '')) > 0
    and position('auth.uid()' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='member_leave_requests' and policyname='member_leave_requests_leader_review'), '')) > 0,
    'leave review binds reviewer identity to the authenticated leader'
);
select ok(
    position('organization_members' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_events' and policyname='church_events_audience_read'), '')) > 0
    and position('audience' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_events' and policyname='church_events_audience_read'), '')) > 0
    and position('published' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_events' and policyname='church_events_audience_read'), '')) > 0,
    'event reads enforce membership, lifecycle, and audience rules'
);
select ok(
    position('organizer_id' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_events' and policyname='church_events_leader_insert'), '')) > 0
    and position('worship_leader' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_events' and policyname='church_events_leader_insert'), '')) > 0,
    'event creation binds organizer identity and leader role'
);
select ok(
    position('organization_members' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_events' and policyname='church_events_leader_update'), '')) > 0
    and position('auth.uid()' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_events' and policyname='church_events_leader_update'), '')) > 0,
    'event updates cannot move a row outside an organization the actor leads'
);
select ok(
    position('auth.uid()' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_event_rsvps' and policyname='church_event_rsvps_visible_read'), '')) > 0
    and position('church_events' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_event_rsvps' and policyname='church_event_rsvps_visible_read'), '')) > 0,
    'RSVP reads are self-only or limited by event visibility and leader access'
);
select ok(
    position('auth.uid()' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_event_rsvps' and policyname='church_event_rsvps_owner_insert'), '')) > 0
    and position('published' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_event_rsvps' and policyname='church_event_rsvps_owner_insert'), '')) > 0
    and position('event_id' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_event_rsvps' and policyname='church_event_rsvps_owner_insert'), '')) > 0,
    'RSVP insertion is self-owned and limited to a published event in the same organization'
);
select ok(
    position('auth.uid()' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_event_rsvps' and policyname='church_event_rsvps_owner_update'), '')) > 0
    and position('auth.uid()' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_event_rsvps' and policyname='church_event_rsvps_owner_update'), '')) > 0,
    'RSVP updates cannot reassign the RSVP to another user'
);
select ok(
    position('auth.uid()' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_event_rsvps' and policyname='church_event_rsvps_owner_delete'), '')) > 0
    and position('organization_members' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_event_rsvps' and policyname='church_event_rsvps_owner_delete'), '')) > 0,
    'RSVP deletion requires the RSVP owner to remain an eligible organization member'
);
select ok(
    position('published' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_announcements' and policyname='church_announcements_audience_read'), '')) > 0
    and position('expires_at' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_announcements' and policyname='church_announcements_audience_read'), '')) > 0
    and position('audience' in coalesce((select qual from pg_policies where schemaname='public' and tablename='church_announcements' and policyname='church_announcements_audience_read'), '')) > 0,
    'announcement reads enforce publication, expiry, and audience rules'
);
select ok(
    position('created_by' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_service_schedules' and policyname='church_service_schedules_leader_insert'), '')) > 0
    and position('worship_leader' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_service_schedules' and policyname='church_service_schedules_leader_insert'), '')) > 0,
    'service schedule creation is restricted to authenticated leaders'
);
select ok(
    position('organization_members' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_service_schedules' and policyname='church_service_schedules_leader_update'), '')) > 0
    and position('auth.uid()' in coalesce((select with_check from pg_policies where schemaname='public' and tablename='church_service_schedules' and policyname='church_service_schedules_leader_update'), '')) > 0,
    'service schedule updates retain organization membership and leader checks'
);

select * from finish();
rollback;
