begin;

select plan(27);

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

select * from finish();
rollback;
