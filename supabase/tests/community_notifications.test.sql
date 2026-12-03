begin;
select plan(26);


select ok((select relrowsecurity from pg_class where oid='public.notifications'::regclass),
  'in-app notifications retain row-level security');
select ok(
  has_table_privilege('authenticated','public.notifications','SELECT')
  and has_table_privilege('authenticated','public.notifications','UPDATE')
  and not has_table_privilege('authenticated','public.notifications','INSERT')
  and not has_table_privilege('anon','public.notifications','SELECT'),
  'recipients can read/update their notification rows but API users cannot insert or anonymously read notifications'
);
select ok(
  exists(select 1 from information_schema.columns where table_schema='public' and table_name='notifications' and column_name='announcement_id')
  and exists(select 1 from information_schema.columns where table_schema='public' and table_name='notifications' and column_name='leave_request_id'),
  'notifications carry Community announcement and leave request references'
);
select ok(
  exists(select 1 from pg_constraint where conrelid='public.notifications'::regclass
    and conname='notifications_type_check'
    and pg_get_constraintdef(oid) like '%church_announcement%'
    and pg_get_constraintdef(oid) like '%leave_request_decision%'),
  'notification type constraints include Community workflow notifications'
);
select ok(
  exists(select 1 from pg_trigger where tgrelid='public.church_announcements'::regclass
    and tgname='church_announcement_notification_published' and not tgisinternal)
  and exists(select 1 from pg_trigger where tgrelid='public.member_leave_requests'::regclass
    and tgname='member_leave_request_notification_insert' and not tgisinternal)
  and exists(select 1 from pg_trigger where tgrelid='public.member_leave_requests'::regclass
    and tgname='member_leave_request_notification_status' and not tgisinternal),
  'announcement publish and leave lifecycle triggers create in-app notifications'
);
select ok(
  not has_function_privilege('authenticated','private.notify_church_announcement_published()','EXECUTE')
  and not has_function_privilege('anon','private.notify_church_announcement_published()','EXECUTE')
  and not has_function_privilege('authenticated','private.notify_leave_request_status()','EXECUTE')
  and not has_function_privilege('anon','private.notify_leave_request_status()','EXECUTE'),
  'Community notification trigger handlers are not exposed as callable API functions'
);

insert into auth.users(id) values
 ('00000000-0000-0000-0000-000000000001'),
 ('00000000-0000-0000-0000-000000000002'),
 ('00000000-0000-0000-0000-000000000003'),
 ('00000000-0000-0000-0000-000000000004')
on conflict do nothing;

insert into public.organizations(id) values
 ('10000000-0000-0000-0000-000000000001'),
 ('10000000-0000-0000-0000-000000000002')
on conflict do nothing;

insert into public.organization_members(organization_id,user_id,role) values
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','admin'),
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002','team_member'),
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000003','worship_leader'),
 ('10000000-0000-0000-0000-000000000002','00000000-0000-0000-0000-000000000004','team_member')
on conflict do nothing;

-- A draft is silent. Publishing it notifies the selected organization audience.
insert into public.church_announcements
 (id,organization_id,title,body,audience,status,publish_at,created_by)
values
 ('30000000-0000-0000-0000-000000000001',
  '10000000-0000-0000-0000-000000000001',
  'Sunday rehearsal change','Rehearsal now starts at 8:30 AM.',
  'organization','draft',now(),'00000000-0000-0000-0000-000000000001');

select is(
 (select count(*) from public.notifications where announcement_id='30000000-0000-0000-0000-000000000001'),
 0::bigint,
 'draft announcements do not notify members'
);

update public.church_announcements
set status='published',updated_by='00000000-0000-0000-0000-000000000001'
where id='30000000-0000-0000-0000-000000000001';

select is(
 (select count(*) from public.notifications where announcement_id='30000000-0000-0000-0000-000000000001'),
 2::bigint,
 'publishing an organization announcement notifies active church members except its author'
);
select is(
 (select count(*) from public.notifications
  where announcement_id='30000000-0000-0000-0000-000000000001'
    and recipient_user_id='00000000-0000-0000-0000-000000000002'),
 1::bigint,
 'organization announcement reaches a team member'
);
select is(
 (select count(*) from public.notifications
  where announcement_id='30000000-0000-0000-0000-000000000001'
    and recipient_user_id='00000000-0000-0000-0000-000000000003'),
 1::bigint,
 'organization announcement reaches a church leader'
);
select is(
 (select count(*) from public.notifications
  where announcement_id='30000000-0000-0000-0000-000000000001'
    and recipient_user_id in ('00000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000004')),
 0::bigint,
 'announcement notifications exclude the author and other organizations'
);

update public.church_announcements
set title='Sunday rehearsal change — updated',
    updated_by='00000000-0000-0000-0000-000000000003'
where id='30000000-0000-0000-0000-000000000001';
select is(
 (select count(*) from public.notifications where announcement_id='30000000-0000-0000-0000-000000000001'),
 2::bigint,
 'editing an already-published announcement does not send duplicate alerts'
);

-- Leaders-only announcements go only to leaders, not ordinary members.
insert into public.church_announcements
 (id,organization_id,title,body,audience,status,publish_at,created_by,updated_by)
values
 ('30000000-0000-0000-0000-000000000002',
  '10000000-0000-0000-0000-000000000001',
  'Leadership meeting','Please review the agenda.',
  'leaders','published',now(),
  '00000000-0000-0000-0000-000000000002',
  '00000000-0000-0000-0000-000000000002');

select is(
 (select count(*) from public.notifications where announcement_id='30000000-0000-0000-0000-000000000002'),
 2::bigint,
 'leaders-only announcement notifies only church leaders other than its author'
);
select is(
 (select count(*) from public.notifications
  where announcement_id='30000000-0000-0000-0000-000000000002'
    and recipient_user_id='00000000-0000-0000-0000-000000000002'),
 0::bigint,
 'ordinary members do not receive leaders-only announcement notifications'
);
select is(
 (select count(*) from public.notifications
  where announcement_id='30000000-0000-0000-0000-000000000002'
    and recipient_user_id='00000000-0000-0000-0000-000000000003'),
 1::bigint,
 'leaders-only announcement reaches a worship leader'
);

-- A submitted leave request notifies leaders, but never exposes its private reason.
insert into public.member_leave_requests
 (id,organization_id,user_id,starts_at,ends_at,time_zone,reason,status)
values
 ('40000000-0000-0000-0000-000000000001',
  '10000000-0000-0000-0000-000000000001',
  '00000000-0000-0000-0000-000000000002',
  now(),now()+interval '1 day','UTC',
  'PRIVATE MEDICAL INFORMATION MUST NOT APPEAR IN ALERTS','pending');

select is(
 (select count(*) from public.notifications
  where leave_request_id='40000000-0000-0000-0000-000000000001'
    and notification_type='leave_request_submitted'),
 2::bigint,
 'a submitted leave request notifies the organization leaders'
);
select is(
 (select count(*) from public.notifications
  where leave_request_id='40000000-0000-0000-0000-000000000001'
    and message ilike '%PRIVATE MEDICAL INFORMATION%'),
 0::bigint,
 'leave request notification text never includes the private reason'
);
select is(
 (select count(*) from public.notifications
  where leave_request_id='40000000-0000-0000-0000-000000000001'
    and recipient_user_id='00000000-0000-0000-0000-000000000002'),
 0::bigint,
 'the requester is not sent their own submission alert'
);

-- An authorized leader decision notifies the requester only.
set local role authenticated;
select set_config('request.jwt.claim.sub','00000000-0000-0000-0000-000000000001',true);
select lives_ok(
 $$update public.member_leave_requests
   set status='approved',reviewer_id='00000000-0000-0000-0000-000000000001',
       reviewed_at=now(),reviewer_note='Approved'
   where id='40000000-0000-0000-0000-000000000001'$$,
 'leader can approve a leave request and activate the notification trigger'
);

reset role;
select is(
 (select count(*) from public.notifications
  where leave_request_id='40000000-0000-0000-0000-000000000001'
    and notification_type='leave_request_decision'
    and recipient_user_id='00000000-0000-0000-0000-000000000002'),
 1::bigint,
 'leave decision notification is delivered to the requesting member'
);
select is(
 (select count(*) from public.notifications
  where leave_request_id='40000000-0000-0000-0000-000000000001'
    and notification_type='leave_request_decision'
    and recipient_user_id <> '00000000-0000-0000-0000-000000000002'),
 0::bigint,
 'leave decision is not broadcast to the rest of the church'
);

-- Drafts remain private and silent until the owner submits them.
insert into public.member_leave_requests
 (id,organization_id,user_id,starts_at,ends_at,time_zone,reason,status)
values
 ('40000000-0000-0000-0000-000000000002',
  '10000000-0000-0000-0000-000000000001',
  '00000000-0000-0000-0000-000000000002',
  now()+interval '2 days',now()+interval '3 days','UTC','Personal matter','draft');

set local role authenticated;
select set_config('request.jwt.claim.sub','00000000-0000-0000-0000-000000000002',true);
select lives_ok(
 $$update public.member_leave_requests set status='pending'
   where id='40000000-0000-0000-0000-000000000002'$$,
 'member can submit their own leave draft'
);
reset role;

select is(
 (select count(*) from public.notifications
  where leave_request_id='40000000-0000-0000-0000-000000000002'
    and notification_type='leave_request_submitted'),
 2::bigint,
 'submitting a saved draft notifies leaders once'
);

-- Withdrawals notify leaders so coverage can be reconsidered.
insert into public.member_leave_requests
 (id,organization_id,user_id,starts_at,ends_at,time_zone,reason,status)
values
 ('40000000-0000-0000-0000-000000000003',
  '10000000-0000-0000-0000-000000000001',
  '00000000-0000-0000-0000-000000000002',
  now()+interval '4 days',now()+interval '5 days','UTC','Personal matter','pending');

set local role authenticated;
select set_config('request.jwt.claim.sub','00000000-0000-0000-0000-000000000002',true);
select lives_ok(
 $$update public.member_leave_requests set status='withdrawn'
   where id='40000000-0000-0000-0000-000000000003'$$,
 'member can withdraw a pending leave request'
);
reset role;

select is(
 (select count(*) from public.notifications
  where leave_request_id='40000000-0000-0000-0000-000000000003'
    and notification_type='leave_request_withdrawn'),
 2::bigint,
 'leave withdrawal notifies leaders to refresh coverage'
);

-- Recipient RLS keeps all generated rows private to their recipient.
set local role authenticated;
select set_config('request.jwt.claim.sub','00000000-0000-0000-0000-000000000002',true);
select is(
 (select count(*) from public.notifications),
 2::bigint,
 'member can read only their own Community notifications'
);
reset role;

select * from finish();
rollback;
