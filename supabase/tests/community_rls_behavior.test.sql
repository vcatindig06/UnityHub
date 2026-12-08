begin;
select plan(53);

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
 (id,organization_id,user_id,title,status,starts_at,ends_at,visibility)
values
 ('30000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','Admin private','busy',now(),now()+interval '1 hour','private'),
 ('30000000-0000-0000-0000-000000000002','10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','Admin leaders','busy',now(),now()+interval '1 hour','leaders'),
 ('30000000-0000-0000-0000-000000000003','10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','Admin shared','available',now(),now()+interval '1 hour','organization'),
 ('30000000-0000-0000-0000-000000000004','10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002','Member private','busy',now(),now()+interval '1 hour','private');

insert into public.member_availability_exceptions
 (organization_id,availability_block_id,user_id,exception_date,exception_type)
select organization_id,id,user_id,current_date + 10,'skip'
from public.member_availability_blocks
where title='Admin private';

insert into public.member_leave_requests
 (organization_id,user_id,starts_at,ends_at,reason,status)
values
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001',now(),now()+interval '1 day','Admin private reason','pending'),
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002',now(),now()+interval '1 day','Member own reason','pending');

insert into public.member_leave_requests
 (organization_id,user_id,starts_at,ends_at,reason,status)
values
 ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002',now()+interval '2 days',now()+interval '3 days','','draft');

insert into public.church_announcements(organization_id,title,body,audience,status,created_by,expires_at)
values
 ('10000000-0000-0000-0000-000000000001','Public','Published','organization','published','00000000-0000-0000-0000-000000000001',null),
 ('10000000-0000-0000-0000-000000000001','Draft','Not yet visible','organization','draft','00000000-0000-0000-0000-000000000001',null),
 ('10000000-0000-0000-0000-000000000001','Leaders','Leaders only','leaders','published','00000000-0000-0000-0000-000000000001',null),
 ('10000000-0000-0000-0000-000000000001','Expired','Past announcement','organization','published','00000000-0000-0000-0000-000000000001',now()-interval '1 second');

insert into public.church_announcement_reads (announcement_id, organization_id, user_id)
select id, organization_id, '00000000-0000-0000-0000-000000000001'
from public.church_announcements
where title = 'Public'
on conflict do nothing;

insert into public.church_contacts
 (organization_id,full_name,role_label,contact_type,contact_value,visibility,created_by,is_active)
values
 ('10000000-0000-0000-0000-000000000001','Main Office','Church office','email',
  'office@example.test','members','00000000-0000-0000-0000-000000000001',true);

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
select is(
 (select count(*) from public.church_announcement_reads),
 0::bigint,
 'members cannot read other accounts announcement read receipts'
);
select lives_ok(
 $m71$insert into public.church_announcement_reads (announcement_id,organization_id,user_id)
   select id,organization_id,'00000000-0000-0000-0000-000000000002'
   from public.church_announcements where title='Public'$m71$,
 'members can mark an audience-visible published announcement as read for themselves'
);
select is(
 (select count(*) from public.church_announcement_reads),
 1::bigint,
 'members can read back their own announcement read receipt'
);
select throws_ok(
 $m71$insert into public.church_announcement_reads (announcement_id,organization_id,user_id)
   select id,organization_id,'00000000-0000-0000-0000-000000000001'
   from public.church_announcements where title='Public'$m71$,
 '42501', null,
 'members cannot create read receipts for another account'
);
select throws_ok(
 $m71$insert into public.church_announcement_reads (announcement_id,organization_id,user_id)
   select id,'10000000-0000-0000-0000-000000000002','00000000-0000-0000-0000-000000000002'
   from public.church_announcements where title='Public'$m71$,
 '42501', null,
 'members cannot attach a read receipt to another organization'
);
select throws_ok(
 $m71$insert into public.church_announcements
   (organization_id,title,body,audience,status,created_by)
   values('10000000-0000-0000-0000-000000000001','Member post','Not allowed',
          'organization','draft','00000000-0000-0000-0000-000000000002')$m71$,
 '42501', null,
 'regular members cannot create or moderate church announcements'
);
select lives_ok(
 $m71$update public.church_announcements set status='archived' where title='Public'$m71$,
 'a regular member update attempt is safely filtered by announcement RLS'
);
select is(
 (select status from public.church_announcements where title='Public'),
 'published',
 'a regular member cannot archive a published church announcement'
);
select is(
 (select count(*) from public.church_announcements where title='Expired'),
 0::bigint,
 'members cannot read announcements after their expiry instant'
);
select is((select count(*) from public.church_events),1::bigint,'member sees published organization events only');
select is((select count(*) from public.church_event_rsvps),2::bigint,'published organization event RSVP summaries are visible to members');

select is((select count(*) from public.member_availability_exceptions),0::bigint,
 'member cannot read another member''s private recurrence exceptions');

select lives_ok(
 $q$insert into public.member_availability_exceptions
   (organization_id,availability_block_id,user_id,exception_date,exception_type)
   select organization_id,id,'00000000-0000-0000-0000-000000000002',current_date + 11,'skip'
   from public.member_availability_blocks where title='Member private'$q$,
 'member can create a recurrence exception for their own availability series'
);
select is((select count(*) from public.member_availability_exceptions),1::bigint,
 'member can read their own recurrence exception');

select throws_ok(
 $q$insert into public.member_availability_exceptions
   (organization_id,availability_block_id,user_id,exception_date,exception_type)
   values('10000000-0000-0000-0000-000000000001',
          '30000000-0000-0000-0000-000000000001',
          '00000000-0000-0000-0000-000000000002',current_date + 12,'skip')$q$,
 '42501', null, 'member cannot attach an exception to another member''s series'
);
select throws_ok(
 $q$insert into public.member_availability_exceptions
   (organization_id,availability_block_id,user_id,exception_date,exception_type)
   select organization_id,id,'00000000-0000-0000-0000-000000000001',current_date + 13,'skip'
   from public.member_availability_blocks where title='Member private'$q$,
 '42501', null, 'member cannot spoof another owner on their own availability series'
);
select throws_ok(
 $q$insert into public.member_availability_exceptions
   (organization_id,availability_block_id,user_id,exception_date,exception_type,
    replacement_starts_at,replacement_ends_at)
   select organization_id,id,'00000000-0000-0000-0000-000000000002',current_date + 14,'replace',
          now()+interval '2 hours',now()+interval '1 hour'
   from public.member_availability_blocks where title='Member private'$q$,
 '23514', null, 'database rejects recurrence replacement ranges whose end is not after start'
);
select throws_ok(
 $q$insert into public.member_availability_exceptions
   (organization_id,availability_block_id,user_id,exception_date,exception_type)
   select organization_id,id,'00000000-0000-0000-0000-000000000002',current_date + 11,'skip'
   from public.member_availability_blocks where title='Member private'$q$,
 '23505', null, 'a recurring availability series accepts only one exception per local date'
);

select lives_ok(
 $q$update public.member_leave_requests set status='pending'
   where user_id='00000000-0000-0000-0000-000000000002' and status='draft'$q$,
 'member can submit their own saved leave draft'
);
select lives_ok(
 $q$update public.member_leave_requests set status='withdrawn'
   where user_id='00000000-0000-0000-0000-000000000002'
     and reason='' and status='pending'$q$,
 'member can withdraw their own submitted leave request'
);
update public.member_leave_requests set notes='should not change'
where user_id='00000000-0000-0000-0000-000000000002' and reason='' and status='withdrawn';
select is(
 (select count(*) from public.member_leave_requests
  where user_id='00000000-0000-0000-0000-000000000002'
    and reason='' and status='withdrawn' and notes='should not change'),
 0::bigint,
 'withdrawn leave requests cannot be edited by their owner'
);

select lives_ok(
 $q$insert into public.member_availability_blocks(organization_id,user_id,status,starts_at,ends_at,visibility)
   values('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002','available',now(),now()+interval '1 hour','private')$q$,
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
select is(
 (select count(*) from public.church_announcements where title='Expired'),
 1::bigint,
 'church leaders can still read expired announcements for moderation'
);

with changed as (
 update public.church_contacts
    set is_active=false
  where organization_id='10000000-0000-0000-0000-000000000001'
    and contact_value='office@example.test'
  returning id
)
select is(
 (select count(*) from changed),
 1::bigint,
 'leader can acknowledge a returned row when deactivating an organization contact'
);
select lives_ok(
 $$insert into public.church_service_schedules(organization_id,title,day_of_week,start_time,created_by)
   values('10000000-0000-0000-0000-000000000001','Sunday Worship',7,'10:00','00000000-0000-0000-0000-000000000001')$$,
 'administrator can create a church service schedule'
);
select lives_ok(
 $m54$update public.member_leave_requests
   set status='approved',reviewer_id='00000000-0000-0000-0000-000000000001',reviewed_at=now(),reviewer_note='Approved'
   where user_id='00000000-0000-0000-0000-000000000002' and status='pending'$m54$,
 'administrator can review a member leave request'
);

select lives_ok(
 $m54$insert into public.church_event_attendance
   (event_id,organization_id,user_id,checked_in_by,note)
   values('20000000-0000-0000-0000-000000000001',
          '10000000-0000-0000-0000-000000000001',
          '00000000-0000-0000-0000-000000000002',
          '00000000-0000-0000-0000-000000000001','Verified at entrance')$m54$,
 'church administrator can check in an event attendee'
);
select lives_ok(
 $m54$delete from public.church_event_attendance
   where event_id='20000000-0000-0000-0000-000000000001'
     and organization_id='10000000-0000-0000-0000-000000000001'
     and user_id='00000000-0000-0000-0000-000000000002'$m54$,
 'church administrator can undo an attendee check-in'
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

select is(
 (select count(*) from public.church_contacts
   where contact_value='office@example.test' and not is_active),
 0::bigint,
 'regular members cannot read inactive church contacts'
);
select lives_ok(
 $$update public.church_event_rsvps set response='going'
   where event_id='20000000-0000-0000-0000-000000000001'
     and user_id='00000000-0000-0000-0000-000000000002'$$,
 'the member can accept the reserved waitlist place'
);
select lives_ok(
 $m54$update public.church_event_waitlist set status='accepted'
   where event_id='20000000-0000-0000-0000-000000000001'
     and user_id='00000000-0000-0000-0000-000000000002'
     and status='offered'$m54$,
 'the member can mark their waitlist offer accepted'
);

select lives_ok(
 $m54$insert into public.church_event_reminders
   (event_id,organization_id,user_id,minutes_before)
   values('20000000-0000-0000-0000-000000000001',
          '10000000-0000-0000-0000-000000000001',
          '00000000-0000-0000-0000-000000000002',15)$m54$,
 'member can create a reminder for their own published organization event'
);
select throws_ok(
 $m54$insert into public.church_event_reminders
   (event_id,organization_id,user_id,minutes_before)
   values('20000000-0000-0000-0000-000000000001',
          '10000000-0000-0000-0000-000000000001',
          '00000000-0000-0000-0000-000000000001',15)$m54$,
 '42501', null, 'member cannot create an event reminder for another account'
);
select throws_ok(
 $m54$insert into public.church_event_attendance
   (event_id,organization_id,user_id,checked_in_by,note)
   values('20000000-0000-0000-0000-000000000001',
          '10000000-0000-0000-0000-000000000001',
          '00000000-0000-0000-0000-000000000002',
          '00000000-0000-0000-0000-000000000002','')$m54$,
 '42501', null, 'regular members cannot check themselves in to an event'
);
select lives_ok(
 $m54$delete from public.church_event_reminders
   where event_id='20000000-0000-0000-0000-000000000001'
     and organization_id='10000000-0000-0000-0000-000000000001'
     and user_id='00000000-0000-0000-0000-000000000002'
     and minutes_before=15$m54$,
 'member can remove their own event reminder'
);

reset role;
set local role authenticated;
select set_config('request.jwt.claim.sub','00000000-0000-0000-0000-000000000003',true);
select is((select count(*) from public.church_profiles),0::bigint,'non-member cannot read any church profile');

select * from finish();
rollback;
