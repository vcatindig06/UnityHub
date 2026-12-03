-- Community workflow completion: church contacts, media attachments, recurring
-- availability exceptions, event waitlists/attendance/reminders and linked records.
-- This migration is additive; existing organization identities and records remain intact.

alter table public.church_profiles
  add column if not exists cover_path text;

alter table public.church_announcements
  add column if not exists attachment_path text;

alter table public.member_leave_requests
  add column if not exists partial_start_time time,
  add column if not exists partial_end_time time,
  add column if not exists affected_commitment_ids uuid[] not null default '{}';

alter table public.church_events
  add column if not exists recurrence_rule text,
  add column if not exists banner_path text,
  add column if not exists waitlist_enabled boolean not null default false,
  add column if not exists linked_service_plan_id uuid,
  add column if not exists linked_rehearsal_id uuid,
  add column if not exists ministry_position_id uuid,
  add column if not exists linked_shared_file_id uuid;

create table if not exists public.church_contacts (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  full_name varchar(120) not null,
  role_label varchar(100) not null default '',
  contact_type text not null check (contact_type in ('email','phone','website')),
  contact_value varchar(320) not null,
  visibility text not null default 'members' check (visibility in ('members','leaders')),
  sort_order integer not null default 0,
  is_active boolean not null default true,
  created_by uuid not null references auth.users(id) default auth.uid(),
  updated_at timestamptz not null default now(),
  check (length(trim(full_name)) > 0 and length(trim(contact_value)) > 0)
);

create index if not exists church_contacts_org_sort_idx
  on public.church_contacts(organization_id, sort_order, full_name)
  where is_active;

create table if not exists public.member_availability_exceptions (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  availability_block_id uuid not null references public.member_availability_blocks(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  exception_date date not null,
  exception_type text not null default 'skip' check (exception_type in ('skip','replace')),
  replacement_starts_at timestamptz,
  replacement_ends_at timestamptz,
  note varchar(240) not null default '',
  created_at timestamptz not null default now(),
  unique (availability_block_id, exception_date),
  check (
    (exception_type = 'skip' and replacement_starts_at is null and replacement_ends_at is null)
    or
    (exception_type = 'replace' and replacement_starts_at is not null
      and replacement_ends_at is not null and replacement_ends_at > replacement_starts_at)
  )
);

create index if not exists member_availability_exceptions_owner_idx
  on public.member_availability_exceptions(organization_id, user_id, exception_date);

create table if not exists public.church_event_waitlist (
  id uuid primary key default gen_random_uuid(),
  event_id uuid not null references public.church_events(id) on delete cascade,
  organization_id uuid not null references public.organizations(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  status text not null default 'waiting' check (status in ('waiting','offered','accepted','cancelled')),
  offered_at timestamptz,
  offer_expires_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (event_id, user_id)
);

create index if not exists church_event_waitlist_order_idx
  on public.church_event_waitlist(event_id, created_at)
  where status = 'waiting';

create table if not exists public.church_event_attendance (
  id uuid primary key default gen_random_uuid(),
  event_id uuid not null references public.church_events(id) on delete cascade,
  organization_id uuid not null references public.organizations(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  checked_in_by uuid not null references auth.users(id) default auth.uid(),
  checked_in_at timestamptz not null default now(),
  note varchar(300) not null default '',
  unique (event_id, user_id)
);

create index if not exists church_event_attendance_event_idx
  on public.church_event_attendance(organization_id, event_id, checked_in_at);

create table if not exists public.church_event_reminders (
  id uuid primary key default gen_random_uuid(),
  event_id uuid not null references public.church_events(id) on delete cascade,
  organization_id uuid not null references public.organizations(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  minutes_before integer not null check (minutes_before in (5,10,15,30,60,120,1440)),
  created_at timestamptz not null default now(),
  unique (event_id, user_id, minutes_before)
);

create table if not exists public.church_announcement_reads (
  announcement_id uuid not null references public.church_announcements(id) on delete cascade,
  organization_id uuid not null references public.organizations(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  read_at timestamptz not null default now(),
  primary key (announcement_id, user_id)
);

-- Organization member and leader access is enforced in Postgres, never Compose-only.
alter table public.church_contacts enable row level security;
alter table public.member_availability_exceptions enable row level security;
alter table public.church_event_waitlist enable row level security;
alter table public.church_event_attendance enable row level security;
alter table public.church_event_reminders enable row level security;
alter table public.church_announcement_reads enable row level security;

drop policy if exists church_contacts_member_read on public.church_contacts;
create policy church_contacts_member_read on public.church_contacts
for select to authenticated
using (
  is_active and exists (
    select 1 from public.organization_members m
    where m.organization_id = church_contacts.organization_id
      and m.user_id = (select auth.uid())
      and (church_contacts.visibility = 'members' or m.role in ('admin','worship_leader'))
  )
);

drop policy if exists church_contacts_leader_insert on public.church_contacts;
create policy church_contacts_leader_insert on public.church_contacts
for insert to authenticated
with check (
  created_by = (select auth.uid())
  and exists (
    select 1 from public.organization_members m
    where m.organization_id = church_contacts.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin','worship_leader')
  )
);

drop policy if exists church_contacts_leader_update on public.church_contacts;
create policy church_contacts_leader_update on public.church_contacts
for update to authenticated
using (exists (
  select 1 from public.organization_members m
  where m.organization_id = church_contacts.organization_id
    and m.user_id = (select auth.uid())
    and m.role in ('admin','worship_leader')
))
with check (exists (
  select 1 from public.organization_members m
  where m.organization_id = church_contacts.organization_id
    and m.user_id = (select auth.uid())
    and m.role in ('admin','worship_leader')
));

drop policy if exists church_contacts_leader_delete on public.church_contacts;
create policy church_contacts_leader_delete on public.church_contacts
for delete to authenticated
using (exists (
  select 1 from public.organization_members m
  where m.organization_id = church_contacts.organization_id
    and m.user_id = (select auth.uid())
    and m.role in ('admin','worship_leader')
));

drop policy if exists availability_exceptions_owner_read on public.member_availability_exceptions;
create policy availability_exceptions_owner_read on public.member_availability_exceptions
for select to authenticated
using (
  user_id = (select auth.uid())
  or exists (
    select 1 from public.organization_members m
    where m.organization_id = member_availability_exceptions.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin','worship_leader')
  )
);

drop policy if exists availability_exceptions_shared_read on public.member_availability_exceptions;
create policy availability_exceptions_shared_read on public.member_availability_exceptions
for select to authenticated
using (
  exists (
    select 1 from public.member_availability_blocks b
    join public.organization_members viewer
      on viewer.organization_id = b.organization_id
    where b.id = member_availability_exceptions.availability_block_id
      and b.organization_id = member_availability_exceptions.organization_id
      and viewer.user_id = (select auth.uid())
      and b.visibility = 'organization'
  )
);

drop policy if exists availability_exceptions_owner_insert on public.member_availability_exceptions;
create policy availability_exceptions_owner_insert on public.member_availability_exceptions
for insert to authenticated
with check (
  user_id = (select auth.uid())
  and exists (
    select 1 from public.member_availability_blocks b
    where b.id = member_availability_exceptions.availability_block_id
      and b.organization_id = member_availability_exceptions.organization_id
      and b.user_id = (select auth.uid())
  )
);

drop policy if exists availability_exceptions_owner_update on public.member_availability_exceptions;
create policy availability_exceptions_owner_update on public.member_availability_exceptions
for update to authenticated
using (user_id = (select auth.uid()))
with check (
  user_id = (select auth.uid())
  and exists (
    select 1 from public.member_availability_blocks b
    where b.id = member_availability_exceptions.availability_block_id
      and b.organization_id = member_availability_exceptions.organization_id
      and b.user_id = (select auth.uid())
  )
);

drop policy if exists availability_exceptions_owner_delete on public.member_availability_exceptions;
create policy availability_exceptions_owner_delete on public.member_availability_exceptions
for delete to authenticated
using (user_id = (select auth.uid()));

drop policy if exists event_waitlist_member_read on public.church_event_waitlist;
create policy event_waitlist_member_read on public.church_event_waitlist
for select to authenticated
using (
  user_id = (select auth.uid())
  or exists (
    select 1 from public.organization_members m
    where m.organization_id = church_event_waitlist.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin','worship_leader')
  )
);

drop policy if exists event_waitlist_member_insert on public.church_event_waitlist;
create policy event_waitlist_member_insert on public.church_event_waitlist
for insert to authenticated
with check (
  user_id = (select auth.uid())
  and status = 'waiting'
  and exists (
    select 1 from public.organization_members m
    join public.church_events e on e.id = church_event_waitlist.event_id
    where m.organization_id = church_event_waitlist.organization_id
      and m.user_id = (select auth.uid())
      and e.organization_id = church_event_waitlist.organization_id
      and e.status = 'published'
      and e.waitlist_enabled
  )
);

drop policy if exists event_waitlist_owner_update on public.church_event_waitlist;
create policy event_waitlist_owner_update on public.church_event_waitlist
for update to authenticated
using (
  (user_id = (select auth.uid()) and status in ('waiting','offered'))
  or exists (
    select 1 from public.organization_members m
    where m.organization_id = church_event_waitlist.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin','worship_leader')
  )
)
with check (
  exists (
    select 1 from public.organization_members m
    where m.organization_id = church_event_waitlist.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin','worship_leader')
  )
  or (user_id = (select auth.uid()) and status in ('waiting','cancelled','accepted'))
);

drop policy if exists event_waitlist_owner_delete on public.church_event_waitlist;
create policy event_waitlist_owner_delete on public.church_event_waitlist
for delete to authenticated
using (
  user_id = (select auth.uid())
  or exists (
    select 1 from public.organization_members m
    where m.organization_id = church_event_waitlist.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin','worship_leader')
  )
);

drop policy if exists event_attendance_member_read on public.church_event_attendance;
create policy event_attendance_member_read on public.church_event_attendance
for select to authenticated
using (
  user_id = (select auth.uid())
  or exists (
    select 1 from public.organization_members m
    where m.organization_id = church_event_attendance.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin','worship_leader')
  )
);

drop policy if exists event_attendance_leader_manage on public.church_event_attendance;
create policy event_attendance_leader_manage on public.church_event_attendance
for all to authenticated
using (exists (
  select 1 from public.organization_members m
  where m.organization_id = church_event_attendance.organization_id
    and m.user_id = (select auth.uid())
    and m.role in ('admin','worship_leader')
))
with check (exists (
  select 1 from public.organization_members m
  where m.organization_id = church_event_attendance.organization_id
    and m.user_id = (select auth.uid())
    and m.role in ('admin','worship_leader')
));

drop policy if exists event_reminders_owner_manage on public.church_event_reminders;
create policy event_reminders_owner_manage on public.church_event_reminders
for all to authenticated
using (
  user_id = (select auth.uid())
  and exists (
    select 1 from public.organization_members m
    join public.church_events e on e.id = church_event_reminders.event_id
    where m.organization_id = church_event_reminders.organization_id
      and m.user_id = (select auth.uid())
      and e.organization_id = church_event_reminders.organization_id
      and e.status = 'published'
  )
)
with check (
  user_id = (select auth.uid())
  and exists (
    select 1 from public.organization_members m
    join public.church_events e on e.id = church_event_reminders.event_id
    where m.organization_id = church_event_reminders.organization_id
      and m.user_id = (select auth.uid())
      and e.organization_id = church_event_reminders.organization_id
      and e.status = 'published'
  )
);

drop policy if exists announcement_reads_owner_manage on public.church_announcement_reads;
create policy announcement_reads_owner_manage on public.church_announcement_reads
for all to authenticated
using (
  user_id = (select auth.uid())
  and exists (
    select 1 from public.organization_members m
    join public.church_announcements a on a.id = church_announcement_reads.announcement_id
    where m.organization_id = church_announcement_reads.organization_id
      and m.user_id = (select auth.uid())
      and a.organization_id = church_announcement_reads.organization_id
      and a.status = 'published'
  )
)
with check (
  user_id = (select auth.uid())
  and exists (
    select 1 from public.organization_members m
    join public.church_announcements a on a.id = church_announcement_reads.announcement_id
    where m.organization_id = church_announcement_reads.organization_id
      and m.user_id = (select auth.uid())
      and a.organization_id = church_announcement_reads.organization_id
      and a.status = 'published'
  )
);

grant select, insert, update, delete on public.church_contacts to authenticated;
grant select, insert, update, delete on public.member_availability_exceptions to authenticated;
grant select, insert, update, delete on public.church_event_waitlist to authenticated;
grant select, insert, update, delete on public.church_event_attendance to authenticated;
grant select, insert, update, delete on public.church_event_reminders to authenticated;
grant select, insert, update, delete on public.church_announcement_reads to authenticated;

revoke all on public.church_contacts, public.member_availability_exceptions,
  public.church_event_waitlist, public.church_event_attendance,
  public.church_event_reminders, public.church_announcement_reads from public, anon;

-- Private member-only media bucket. Paths begin with <organization UUID>/...
insert into storage.buckets(id, name, public, file_size_limit, allowed_mime_types)
values (
  'community-assets',
  'community-assets',
  false,
  10485760,
  array['image/jpeg','image/png','image/webp','application/pdf']
)
on conflict (id) do update set
  public = false,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists community_assets_member_read on storage.objects;
create policy community_assets_member_read on storage.objects
for select to authenticated
using (
  bucket_id = 'community-assets'
  and exists (
    select 1 from public.organization_members m
    where m.organization_id::text = (storage.foldername(name))[1]
      and m.user_id = (select auth.uid())
      and (
        name like (m.organization_id::text || '/church/%')
        or exists (
          select 1 from public.church_announcements a
          where a.organization_id = m.organization_id
            and a.attachment_path = storage.objects.name
            and a.status = 'published'
            and (a.expires_at is null or a.expires_at > now())
            and (a.audience = 'organization' or m.role in ('admin','worship_leader'))
        )
        or exists (
          select 1 from public.church_events e
          where e.organization_id = m.organization_id
            and e.banner_path = storage.objects.name
            and e.status = 'published'
            and (e.audience = 'organization' or m.role in ('admin','worship_leader'))
        )
      )
  )
);

drop policy if exists community_assets_leader_insert on storage.objects;
create policy community_assets_leader_insert on storage.objects
for insert to authenticated
with check (
  bucket_id = 'community-assets'
  and exists (
    select 1 from public.organization_members m
    where m.organization_id::text = (storage.foldername(name))[1]
      and m.user_id = (select auth.uid())
      and m.role in ('admin','worship_leader')
  )
);

drop policy if exists community_assets_leader_update on storage.objects;
create policy community_assets_leader_update on storage.objects
for update to authenticated
using (
  bucket_id = 'community-assets'
  and exists (
    select 1 from public.organization_members m
    where m.organization_id::text = (storage.foldername(name))[1]
      and m.user_id = (select auth.uid())
      and m.role in ('admin','worship_leader')
  )
)
with check (
  bucket_id = 'community-assets'
  and exists (
    select 1 from public.organization_members m
    where m.organization_id::text = (storage.foldername(name))[1]
      and m.user_id = (select auth.uid())
      and m.role in ('admin','worship_leader')
  )
);

drop policy if exists community_assets_leader_delete on storage.objects;
create policy community_assets_leader_delete on storage.objects
for delete to authenticated
using (
  bucket_id = 'community-assets'
  and exists (
    select 1 from public.organization_members m
    where m.organization_id::text = (storage.foldername(name))[1]
      and m.user_id = (select auth.uid())
      and m.role in ('admin','worship_leader')
  )
);

comment on column public.church_events.recurrence_rule is
  'Optional RFC 5545-style recurrence rule. Expansion/editing is client-managed until series semantics are enabled.';
comment on column public.member_availability_blocks.recurrence_rule is
  'Optional weekly recurrence rule; exceptions are stored in member_availability_exceptions.';

-- Leave requests may be drafted privately before submission. Only the owner may
-- maintain drafts; reviewers still see and decide only submitted requests.
alter table public.member_leave_requests
  drop constraint if exists member_leave_requests_status_check;
alter table public.member_leave_requests
  add constraint member_leave_requests_status_check
  check (status in ('draft','pending','approved','declined','withdrawn','cancelled'));

drop policy if exists member_leave_requests_owner_or_leader_read on public.member_leave_requests;
create policy member_leave_requests_owner_or_leader_read on public.member_leave_requests
for select to authenticated
using (
  user_id = (select auth.uid())
  or (
    status <> 'draft'
    and exists (
      select 1 from public.organization_members m
      where m.organization_id = member_leave_requests.organization_id
        and m.user_id = (select auth.uid())
        and m.role in ('admin','worship_leader')
    )
  )
);

drop policy if exists member_leave_requests_owner_insert on public.member_leave_requests;
create policy member_leave_requests_owner_insert on public.member_leave_requests
for insert to authenticated
with check (
  user_id = (select auth.uid())
  and status in ('draft','pending')
  and reviewer_id is null
  and reviewed_at is null
  and exists (
    select 1 from public.organization_members m
    where m.organization_id = member_leave_requests.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin','song_editor','team_member','worship_leader')
  )
);

drop policy if exists member_leave_requests_owner_withdraw on public.member_leave_requests;
create policy member_leave_requests_owner_withdraw on public.member_leave_requests
for update to authenticated
using (
  user_id = (select auth.uid())
  and status in ('draft','pending')
  and exists (
    select 1 from public.organization_members m
    where m.organization_id = member_leave_requests.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin','song_editor','team_member','worship_leader')
  )
)
with check (
  user_id = (select auth.uid())
  and status in ('draft','pending','withdrawn')
  and exists (
    select 1 from public.organization_members m
    where m.organization_id = member_leave_requests.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin','song_editor','team_member','worship_leader')
  )
  and reviewer_id is null
  and reviewer_note = ''
  and reviewed_at is null
);

comment on column public.church_events.linked_shared_file_id is
  'Optional reference to a shared file shown with the event. Access is still enforced by the shared-file repository and organization membership.';


-- Serialize RSVP capacity decisions on the event row so concurrent members
-- cannot both claim the final seat after seeing a stale attendee count.
create or replace function public.enforce_church_event_capacity()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
  event_capacity integer;
  going_count integer;
begin
  if tg_table_name = 'church_events' then
    if new.capacity is not null then
      select count(*)::integer into going_count
      from public.church_event_rsvps r
      where r.event_id = new.id
        and r.response = 'going';
      if going_count > new.capacity then
        raise exception 'Event capacity cannot be lower than the current Going RSVP count.'
          using errcode = '23514';
      end if;
    end if;
    return new;
  end if;

  select e.capacity into event_capacity
  from public.church_events e
  where e.id = new.event_id
  for update;

  if event_capacity is not null and new.response = 'going' then
    select
      (select count(*)::integer
       from public.church_event_rsvps r
       where r.event_id = new.event_id
         and r.response = 'going'
         and r.user_id <> new.user_id)
      +
      (select count(*)::integer
       from public.church_event_waitlist w
       where w.event_id = new.event_id
         and w.status = 'offered'
         and w.offer_expires_at > now()
         and w.user_id <> new.user_id)
    into going_count;
    if going_count >= event_capacity then
      raise exception 'Event is full. Join the waitlist to be notified if a place becomes available.'
        using errcode = '23514';
    end if;
  end if;
  return new;
end;
$$;

drop trigger if exists church_event_rsvp_capacity_guard on public.church_event_rsvps;
create trigger church_event_rsvp_capacity_guard
before insert or update of response, event_id, user_id
on public.church_event_rsvps
for each row execute function public.enforce_church_event_capacity();

drop trigger if exists church_event_capacity_update_guard on public.church_events;
create trigger church_event_capacity_update_guard
before update of capacity
on public.church_events
for each row execute function public.enforce_church_event_capacity();

revoke all on function public.enforce_church_event_capacity() from public, anon;

-- Offer newly available places to the oldest waiting attendees. Offered seats
-- count against capacity until accepted or their 24-hour offer expires.
create or replace function public.offer_next_church_event_waitlist_places()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
  target_event_id uuid;
  event_capacity integer;
  going_count integer;
  offered_count integer;
  next_waitlist_id uuid;
begin
  if tg_op = 'DELETE' then
    if old.response <> 'going' then return old; end if;
    target_event_id := old.event_id;
  else
    if old.response <> 'going' or new.response = 'going' or new.event_id <> old.event_id then
      return new;
    end if;
    target_event_id := old.event_id;
  end if;

  select capacity into event_capacity
  from public.church_events
  where id = target_event_id
  for update;

  if event_capacity is null then
    if tg_op = 'DELETE' then return old; else return new; end if;
  end if;

  loop
    select count(*)::integer into going_count
    from public.church_event_rsvps r
    where r.event_id = target_event_id and r.response = 'going';

    select count(*)::integer into offered_count
    from public.church_event_waitlist w
    where w.event_id = target_event_id
      and w.status = 'offered'
      and w.offer_expires_at > now();

    exit when going_count + offered_count >= event_capacity;

    select id into next_waitlist_id
    from public.church_event_waitlist
    where event_id = target_event_id and status = 'waiting'
    order by created_at
    limit 1
    for update skip locked;

    exit when next_waitlist_id is null;

    update public.church_event_waitlist
    set status = 'offered',
        offered_at = now(),
        offer_expires_at = now() + interval '24 hours',
        updated_at = now()
    where id = next_waitlist_id;

    next_waitlist_id := null;
  end loop;

  if tg_op = 'DELETE' then return old; else return new; end if;
end;
$$;

drop trigger if exists church_event_rsvp_waitlist_offer on public.church_event_rsvps;
create trigger church_event_rsvp_waitlist_offer
after update of response or delete
on public.church_event_rsvps
for each row execute function public.offer_next_church_event_waitlist_places();

revoke all on function public.offer_next_church_event_waitlist_places() from public, anon;
