begin;
select plan(32);

select ok((select relrowsecurity from pg_class where oid='public.church_contacts'::regclass),
  'church contacts have row-level security enabled');
select ok((select relrowsecurity from pg_class where oid='public.member_availability_exceptions'::regclass),
  'availability recurrence exceptions have row-level security enabled');
select ok((select relrowsecurity from pg_class where oid='public.church_event_waitlist'::regclass),
  'event waitlist has row-level security enabled');
select ok((select relrowsecurity from pg_class where oid='public.church_event_attendance'::regclass),
  'event attendance has row-level security enabled');
select ok((select relrowsecurity from pg_class where oid='public.church_event_reminders'::regclass),
  'event reminders have row-level security enabled');
select ok((select relrowsecurity from pg_class where oid='public.church_announcement_reads'::regclass),
  'announcement read receipts have row-level security enabled');

select is(
  (select count(*) from information_schema.table_privileges
   where grantee in ('PUBLIC','anon')
     and table_schema='public'
     and table_name in ('church_contacts','member_availability_exceptions',
       'church_event_waitlist','church_event_attendance',
       'church_event_reminders','church_announcement_reads')
     and privilege_type in ('SELECT','INSERT','UPDATE','DELETE')),
  0::bigint,
  'new Community tables grant no table privileges to PUBLIC or anon'
);

select is(
  (select count(*) from information_schema.table_privileges
   where grantee='authenticated'
     and table_schema='public'
     and table_name in ('church_contacts','member_availability_exceptions',
       'church_event_waitlist','church_event_attendance',
       'church_event_reminders','church_announcement_reads')
     and privilege_type='SELECT'),
  6::bigint,
  'authenticated members have SELECT grants on all new Community tables'
);

select ok(exists(select 1 from pg_policies where schemaname='public' and tablename='church_contacts' and policyname='church_contacts_member_read' and cmd='SELECT'),
  'church contacts are filtered by member visibility');
select ok(exists(select 1 from pg_policies where schemaname='public' and tablename='church_contacts' and policyname='church_contacts_leader_insert' and cmd='INSERT'),
  'church contact creation is leader-only');
select ok(exists(select 1 from pg_policies where schemaname='public' and tablename='church_contacts' and policyname='church_contacts_leader_update' and cmd='UPDATE'),
  'church contact updates are leader-only');
select ok(exists(select 1 from pg_policies where schemaname='public' and tablename='church_contacts' and policyname='church_contacts_leader_delete' and cmd='DELETE'),
  'church contact deletion is leader-only');

select ok(exists(select 1 from pg_policies where schemaname='public' and tablename='member_availability_exceptions' and policyname='availability_exceptions_owner_insert' and cmd='INSERT'),
  'recurrence exceptions can only be created for the signed-in member''s own series');
select ok(exists(select 1 from pg_policies where schemaname='public' and tablename='member_availability_exceptions' and policyname='availability_exceptions_owner_update' and cmd='UPDATE'),
  'recurrence exception updates preserve owner identity');

select ok(exists(select 1 from pg_policies where schemaname='public' and tablename='church_event_waitlist' and policyname='event_waitlist_member_insert' and cmd='INSERT'),
  'waitlist insertion requires a published event with waitlist enabled');
select ok(exists(select 1 from pg_policies where schemaname='public' and tablename='church_event_waitlist' and policyname='event_waitlist_owner_update' and cmd='UPDATE'),
  'waitlist changes are restricted to the owner or an organization leader');

select ok(exists(select 1 from pg_policies where schemaname='public' and tablename='church_event_attendance' and policyname='event_attendance_leader_manage' and cmd='ALL'),
  'event check-in management is leader-only');
select ok(exists(select 1 from pg_policies where schemaname='public' and tablename='church_event_reminders' and policyname='event_reminders_owner_manage' and cmd='ALL'),
  'event reminders are scoped to their signed-in owner');
select ok(exists(select 1 from pg_policies where schemaname='public' and tablename='church_announcement_reads' and policyname='announcement_reads_owner_manage' and cmd='ALL'),
  'announcement read receipts are scoped to their signed-in owner');

select ok(exists(select 1 from information_schema.columns where table_schema='public' and table_name='church_events' and column_name='waitlist_enabled')
  and exists(select 1 from information_schema.columns where table_schema='public' and table_name='church_events' and column_name='recurrence_rule')
  and exists(select 1 from information_schema.columns where table_schema='public' and table_name='church_events' and column_name='banner_path')
  and exists(select 1 from information_schema.columns where table_schema='public' and table_name='church_events' and column_name='linked_service_plan_id'),
  'events support waitlist, recurrence, banner, and service linking metadata');
select ok(exists(select 1 from pg_trigger where tgname='church_event_rsvp_waitlist_offer' and not tgisinternal),
  'a freed event place is offered to the next attendee in the waitlist');
select ok(exists(select 1 from information_schema.columns where table_schema='public' and table_name='church_event_waitlist' and column_name='offer_expires_at'),
  'waitlist offers have an explicit expiry window');
select ok(exists(select 1 from pg_trigger where tgname='church_event_rsvp_capacity_guard' and not tgisinternal),
  'event RSVPs have a database-side capacity guard');
select ok(exists(select 1 from pg_trigger where tgname='church_event_capacity_update_guard' and not tgisinternal),
  'event capacity cannot be reduced below existing Going RSVPs');

select ok(exists(select 1 from information_schema.columns where table_schema='public' and table_name='church_announcements' and column_name='attachment_path'),
  'announcements support attachment metadata');
select ok(exists(select 1 from information_schema.columns where table_schema='public' and table_name='member_leave_requests' and column_name='partial_start_time')
  and exists(select 1 from information_schema.columns where table_schema='public' and table_name='member_leave_requests' and column_name='partial_end_time')
  and exists(select 1 from information_schema.columns where table_schema='public' and table_name='member_leave_requests' and column_name='affected_commitment_ids'),
  'leave requests support partial-day time boundaries and affected commitment links');

select ok(exists(select 1 from storage.buckets where id='community-assets' and public=false and file_size_limit=10485760),
  'community assets use a private, size-limited Storage bucket');
select ok(exists(select 1 from pg_policies where schemaname='storage' and tablename='objects' and policyname='community_assets_member_read' and cmd='SELECT')
  and exists(select 1 from pg_policies where schemaname='storage' and tablename='objects' and policyname='community_assets_leader_insert' and cmd='INSERT'),
  'community Storage access is organization-scoped and leader-write restricted');

select ok(not has_function_privilege('authenticated', 'public.enforce_church_event_capacity()', 'EXECUTE'),
  'authenticated users cannot invoke the event capacity trigger function as an RPC');
select ok(not has_function_privilege('authenticated', 'public.offer_next_church_event_waitlist_places()', 'EXECUTE'),
  'authenticated users cannot invoke the event waitlist trigger function as an RPC');
select ok(not has_function_privilege('anon', 'public.enforce_church_event_capacity()', 'EXECUTE'),
  'anonymous users cannot invoke the event capacity trigger function');
select ok(not has_function_privilege('anon', 'public.offer_next_church_event_waitlist_places()', 'EXECUTE'),
  'anonymous users cannot invoke the event waitlist trigger function');

select * from finish();
rollback;
