begin;
select plan(25);

-- Deterministic fixtures are created by the migration owner before switching
-- to the authenticated role, so the assertions exercise actual RLS policies.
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

insert into public.organization_members(organization_id, user_id, role) values
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','admin'),
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002','team_member'),
 ('10000000-0000-0000-0000-000000000002','00000000-0000-0000-0000-000000000004','team_member')
on conflict do nothing;

insert into public.church_profiles(organization_id, short_description, created_by)
values
 ('10000000-0000-0000-0000-000000000001','Church A','00000000-0000-0000-0000-000000000001'),
 ('10000000-0000-0000-0000-000000000002','Church B','00000000-0000-0000-0000-000000000004');

insert into public.member_availability_blocks
 (organization_id,user_id,title,status,starts_at,ends_at,visibility)
values
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','Admin private','busy',now(),now()+interval '1 hour','private'),
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','Admin leaders','busy',now(),now()+interval '1 hour','leaders'),
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','Admin shared','available',now(),now()+interval '1 hour','organization'),
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002','Member private','busy',now(),now()+interval '1 hour','private');

insert into public.member_leave_requests
 (organization_id,user_id,starts_at,ends_at,reason,status)
values
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001',now(),now()+interval '1 day','Admin private reason','pending'),
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002',now(),now()+interval '1 day','Member own reason','pending');

insert into public.member_leave_requests
 (organization_id,user_id,starts_at,ends_at,reason,status)
values
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002',now()+interval '2 days',now()+interval '3 days','','draft');

insert into public.church_announcements(organization_id,title,body,audience,status,created_by)
values
 ('10000000-0000-0000-0000-000000000001','Public','Published','organization','published','00000000-0000-0000-0000-000000000001'),
 ('10000000-0000-0000-0000-000000000001','Draft','Not yet visible','organization','draft','00000000-0000-0000-0000-000000000001'),
 ('10000000-0000-0000-0000-000000000001','Leaders','Leaders only','leaders','published','00000000-0000-0000-0000-000000000001');

insert into public.church_events(id,organization_id,title,starts_at,ends_at,audience,status,organizer_id,capacity)
values
 ('20000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000001','Public event',now(),now()+interval '2 hours','organization','published','00000000-0000-0000-0000-000000000001',1),
 ('20000000-0000-0000-0000-000000000002','10000000-0000-0000-0000-000000000001','Draft event',now(),now()+interval '2 hours','organization','draft','00000000-0000-0000-0000-000000000001',null),
 ('20000000-0000-0000-0000-000000000003','10000000-0000-0000-0000-000000000001','Leaders event',now(),now()+interval '2 hours','leaders','published','00000000-0000-0000-0000-000000000001',null);

insert into public.church_event_rsvps(event_id,organization_id,user_id,response)
select id,organization_id,'00000000-0000-0000-0000-000000000001','going'
from public.church_events where title='Public event';
insert into public.church_event_rsvps(event_id,organization_id,user_id,response)
select id,organization_id,'00000000-0000-0000-0000-000000000002','maybe'
from public.church_events where title='Public event';

insert into public.church_event_waitlist(event_id,organization_id,user_id,status)
select id,organization_id,'00000000-0000-0000-0000-000000000002','waiting'
from public.church_events where title='Public event';

set local role authenticated;
select set_config('request.jwt.claim.sub','00000000-0000-0000-0000-000000000002',true);

select is((select count(*) from public.church_profiles),1::bigint,'member reads only their own organization profile');
select is((select count(*) from public.member_availability_blocks),2::bigint,'member sees own private block and organization-shared blocks, not leaders/private others');
select is((select count(*) from public.member_leave_requests),2::bigint,'member sees their own pending request and draft, not another member reason');
select is((select count(*) from public.church_announcements),1::bigint,'member sees published organization announcements only');
select is((select count(*) from public.church_events),1::bigint,'member sees published organization events only');
select is((select count(*) from public.church_event_rsvps),2::bigint,'published organization event RSVP summaries are visible to members');

select lives_ok(
 $$insert into public.member_availability_blocks(organization_id,user_id,status,starts_at,ends_at,visibility)
   values('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002','available',now(),now()+interval '1 hour','private')$$,
 'member can create their own availability block'
);
select throws_ok(
 $$insert into public.member_availability_blocks(organization_id,user_id,status,starts_at,ends_at)
   values('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','available',now(),now()+interval '1 hour')$$,
 '42501', null, 'member cannot create availability for another user'
);
select throws_ok(
 $$insert into public.member_leave_requests(organization_id,user_id,starts_at,ends_at,reason,status)
   values('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002',now(),now()+interval '1 day','self approved','approved')$$,
 '42501', null, 'member cannot submit an already-approved leave request'
);
select throws_ok(
 $$update public.member_leave_requests set status='approved',reviewer_id='00000000-0000-0000-0000-000000000002',reviewed_at=now()
   where reason='Member own reason'$$,
 '42501', null, 'member cannot approve their own leave request or set reviewer fields'
);
select throws_ok(
 $$insert into public.church_events(organization_id,title,starts_at,ends_at,organizer_id,status)
   values('10000000-0000-0000-0000-000000000001','Unauthorized',now(),now()+interval '1 hour','00000000-0000-0000-0000-000000000002','published')$$,
 '42501', null, 'regular member cannot create church events'
);
select throws_ok(
 $$insert into public.church_event_rsvps(event_id,organization_id,user_id,response)
   values('20000000-0000-0000-0000-000000000002','10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002','going')$$,
 '42501', null, 'member cannot RSVP to an unpublished event'
);
select throws_ok(
 $$insert into public.church_profiles(organization_id,short_description,created_by)
   values('10000000-0000-0000-0000-000000000001','Unauthorized','00000000-0000-0000-0000-000000000002')$$,
 '42501', null, 'regular member cannot create or edit church profile'
);
select is((select count(*) from public.church_profiles where organization_id='10000000-0000-0000-0000-000000000002'),0::bigint,'member cannot read a different organization profile');
select lives_ok(
 $$update public.church_event_rsvps set response='maybe',note='Updated by owner'
   where event_id='20000000-0000-0000-0000-000000000001'
     and user_id='00000000-0000-0000-0000-000000000002'$$,
 'member can update their own RSVP for a published event'
);
select throws_ok(
 $$update public.church_event_rsvps set response='going'
   where event_id='20000000-0000-0000-0000-000000000001'
     and user_id='00000000-0000-0000-0000-000000000002'$$,
 '23514', null, 'database prevents a Going RSVP beyond event capacity'
);

reset role;
set local role authenticated;
select set_config('request.jwt.claim.sub','00000000-0000-0000-0000-000000000001',true);
select lives_ok(
 $$update public.church_profiles set short_description='Updated by admin'
   where organization_id='10000000-0000-0000-0000-000000000001'$$,
 'administrator can update their church profile'
);
select lives_ok(
 $$insert into public.church_service_schedules(organization_id,title,day_of_week,start_time,created_by)
   values('10000000-0000-0000-0000-000000000001','Sunday Worship',7,'10:00','00000000-0000-0000-0000-000000000001')$$,
 'administrator can create a church service schedule'
);
select lives_ok(
 $$update public.member_leave_requests
   set status='approved',reviewer_id='00000000-0000-0000-0000-000000000001',reviewed_at=now(),reviewer_note='Approved'
   where user_id='00000000-0000-0000-0000-000000000002' and status='pending'$$,
 'administrator can review a member leave request'
);
select is((select count(*) from public.member_leave_requests where status='draft'),0::bigint,
 'leaders do not see another member''s private leave drafts');

select lives_ok(
 $$update public.church_event_rsvps set response='maybe'
   where event_id='20000000-0000-0000-0000-000000000001'
     and user_id='00000000-0000-0000-0000-000000000001'$$,
 'releasing a Going RSVP succeeds and triggers waitlist promotion'
);
select is(
 (select status from public.church_event_waitlist
  where event_id='20000000-0000-0000-0000-000000000001'
    and user_id='00000000-0000-0000-0000-000000000002'),
 'offered',
 'the oldest waiting member receives the freed place'
);

reset role;
set local role authenticated;
select set_config('request.jwt.claim.sub','00000000-0000-0000-0000-000000000002',true);
select lives_ok(
 $$update public.church_event_rsvps set response='going'
   where event_id='20000000-0000-0000-0000-000000000001'
     and user_id='00000000-0000-0000-0000-000000000002'$$,
 'the member can accept the reserved waitlist place'
);
select lives_ok(
 $$update public.church_event_waitlist set status='accepted'
   where event_id='20000000-0000-0000-0000-000000000001'
     and user_id='00000000-0000-0000-0000-000000000002'
     and status='offered'$$,
 'the member can mark their waitlist offer accepted'
);

reset role;
set local role authenticated;
select set_config('request.jwt.claim.sub','00000000-0000-0000-0000-000000000003',true);
select is((select count(*) from public.church_profiles),0::bigint,'non-member cannot read any church profile');

select * from finish();
rollback;
