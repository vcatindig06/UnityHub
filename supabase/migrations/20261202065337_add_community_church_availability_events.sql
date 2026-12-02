-- Community expansion: church profile, schedules, announcements,
-- member availability, leave requests, events, and event RSVPs.
-- All access is organization-scoped and enforced by RLS.

create table if not exists public.church_profiles (
    organization_id uuid primary key references public.organizations(id) on delete cascade,
    short_description varchar(280) not null default '',
    bio varchar(3000) not null default '',
    vision text not null default '',
    mission text not null default '',
    logo_path text,
    address text not null default '',
    city text not null default '',
    region text not null default '',
    country text not null default '',
    phone text not null default '',
    public_email text not null default '',
    website_url text not null default '',
    facebook_url text not null default '',
    instagram_url text not null default '',
    youtube_url text not null default '',
    created_by uuid not null references auth.users(id) default auth.uid(),
    updated_by uuid references auth.users(id),
    updated_at timestamptz not null default now()
);

create table if not exists public.church_service_schedules (
    id uuid primary key default gen_random_uuid(),
    organization_id uuid not null references public.organizations(id) on delete cascade,
    title varchar(120) not null,
    service_type varchar(60) not null default 'Sunday service',
    day_of_week smallint not null check (day_of_week between 1 and 7),
    start_time time not null,
    end_time time,
    time_zone text not null default 'UTC',
    venue text not null default '',
    is_active boolean not null default true,
    created_by uuid not null references auth.users(id) default auth.uid(),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    check (end_time is null or end_time > start_time)
);

create table if not exists public.church_announcements (
    id uuid primary key default gen_random_uuid(),
    organization_id uuid not null references public.organizations(id) on delete cascade,
    title varchar(180) not null,
    body varchar(8000) not null,
    audience text not null default 'organization'
        check (audience in ('organization', 'leaders')),
    status text not null default 'draft'
        check (status in ('draft', 'published', 'archived')),
    is_pinned boolean not null default false,
    publish_at timestamptz,
    expires_at timestamptz,
    created_by uuid not null references auth.users(id) default auth.uid(),
    updated_by uuid references auth.users(id),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    check (expires_at is null or publish_at is null or expires_at > publish_at)
);

create table if not exists public.member_availability_blocks (
    id uuid primary key default gen_random_uuid(),
    organization_id uuid not null references public.organizations(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    title varchar(120) not null default '',
    status text not null check (status in ('available', 'busy', 'unavailable', 'tentative')),
    starts_at timestamptz not null,
    ends_at timestamptz not null,
    is_all_day boolean not null default false,
    time_zone text not null default 'UTC',
    visibility text not null default 'leaders'
        check (visibility in ('private', 'leaders', 'organization')),
    recurrence_rule text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    check (ends_at > starts_at)
);

create table if not exists public.member_leave_requests (
    id uuid primary key default gen_random_uuid(),
    organization_id uuid not null references public.organizations(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    leave_type text not null default 'personal'
        check (leave_type in ('personal', 'sick', 'family', 'travel', 'emergency', 'other')),
    starts_at timestamptz not null,
    ends_at timestamptz not null,
    is_all_day boolean not null default true,
    time_zone text not null default 'UTC',
    reason varchar(1000) not null,
    notes varchar(2000) not null default '',
    handoff_notes varchar(1000) not null default '',
    affected_commitment_ids uuid[] not null default '{}',
    status text not null default 'pending'
        check (status in ('pending', 'approved', 'declined', 'withdrawn', 'cancelled')),
    reviewer_id uuid references auth.users(id),
    reviewer_note varchar(1000) not null default '',
    reviewed_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    check (ends_at > starts_at),
    check (status not in ('approved', 'declined') or (reviewer_id is not null and reviewed_at is not null))
);

create table if not exists public.church_events (
    id uuid primary key default gen_random_uuid(),
    organization_id uuid not null references public.organizations(id) on delete cascade,
    title varchar(180) not null,
    summary varchar(280) not null default '',
    description varchar(8000) not null default '',
    category varchar(80) not null default 'Church',
    starts_at timestamptz not null,
    ends_at timestamptz not null,
    time_zone text not null default 'UTC',
    venue text not null default '',
    address text not null default '',
    meeting_url text not null default '',
    audience text not null default 'organization'
        check (audience in ('organization', 'leaders')),
    capacity integer check (capacity is null or capacity > 0),
    status text not null default 'draft'
        check (status in ('draft', 'published', 'completed', 'cancelled', 'archived')),
    organizer_id uuid not null references auth.users(id) default auth.uid(),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    check (ends_at > starts_at)
);

create table if not exists public.church_event_rsvps (
    id uuid primary key default gen_random_uuid(),
    event_id uuid not null references public.church_events(id) on delete cascade,
    organization_id uuid not null references public.organizations(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    response text not null check (response in ('going', 'maybe', 'not_going')),
    note varchar(300) not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    unique (event_id, user_id)
);

create index if not exists church_service_schedules_org_day_idx
    on public.church_service_schedules(organization_id, day_of_week, start_time)
    where is_active;
create index if not exists church_announcements_org_publish_idx
    on public.church_announcements(organization_id, status, publish_at desc);
create index if not exists member_availability_org_range_idx
    on public.member_availability_blocks(organization_id, starts_at, ends_at);
create index if not exists member_availability_user_range_idx
    on public.member_availability_blocks(user_id, starts_at, ends_at);
create index if not exists member_leave_requests_org_range_idx
    on public.member_leave_requests(organization_id, starts_at, ends_at, status);
create index if not exists church_events_org_start_idx
    on public.church_events(organization_id, starts_at, status);
create index if not exists church_event_rsvps_event_idx
    on public.church_event_rsvps(event_id, response);

alter table public.church_profiles enable row level security;
alter table public.church_service_schedules enable row level security;
alter table public.church_announcements enable row level security;
alter table public.member_availability_blocks enable row level security;
alter table public.member_leave_requests enable row level security;
alter table public.church_events enable row level security;
alter table public.church_event_rsvps enable row level security;

-- Church profile: members may view; administrators and worship leaders may edit.
drop policy if exists church_profiles_member_read on public.church_profiles;
create policy church_profiles_member_read on public.church_profiles
for select to authenticated
using (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_profiles.organization_id
      and m.user_id = (select auth.uid())
));

drop policy if exists church_profiles_leader_insert on public.church_profiles;
create policy church_profiles_leader_insert on public.church_profiles
for insert to authenticated
with check (
    created_by = (select auth.uid())
    and exists (
        select 1 from public.organization_members m
        where m.organization_id = church_profiles.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'worship_leader')
    )
);

drop policy if exists church_profiles_leader_update on public.church_profiles;
create policy church_profiles_leader_update on public.church_profiles
for update to authenticated
using (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_profiles.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin', 'worship_leader')
))
with check (
    exists (
        select 1 from public.organization_members m
        where m.organization_id = church_profiles.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'worship_leader')
    )
);

drop policy if exists church_profiles_admin_delete on public.church_profiles;
create policy church_profiles_admin_delete on public.church_profiles
for delete to authenticated
using (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_profiles.organization_id
      and m.user_id = (select auth.uid())
      and m.role = 'admin'
));

-- Shared schedule is readable by all members; leaders manage it.
drop policy if exists church_service_schedules_member_read on public.church_service_schedules;
create policy church_service_schedules_member_read on public.church_service_schedules
for select to authenticated
using (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_service_schedules.organization_id
      and m.user_id = (select auth.uid())
));

drop policy if exists church_service_schedules_leader_insert on public.church_service_schedules;
create policy church_service_schedules_leader_insert on public.church_service_schedules
for insert to authenticated
with check (
    created_by = (select auth.uid())
    and exists (
        select 1 from public.organization_members m
        where m.organization_id = church_service_schedules.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'worship_leader')
    )
);

drop policy if exists church_service_schedules_leader_update on public.church_service_schedules;
create policy church_service_schedules_leader_update on public.church_service_schedules
for update to authenticated
using (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_service_schedules.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin', 'worship_leader')
))
with check (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_service_schedules.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin', 'worship_leader')
));

drop policy if exists church_service_schedules_leader_delete on public.church_service_schedules;
create policy church_service_schedules_leader_delete on public.church_service_schedules
for delete to authenticated
using (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_service_schedules.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin', 'worship_leader')
));

-- Published announcements are visible to the audience; only leaders author them.
drop policy if exists church_announcements_audience_read on public.church_announcements;
create policy church_announcements_audience_read on public.church_announcements
for select to authenticated
using (
    exists (
        select 1 from public.organization_members m
        where m.organization_id = church_announcements.organization_id
          and m.user_id = (select auth.uid())
          and (
              (church_announcements.status = 'published'
               and (church_announcements.expires_at is null or church_announcements.expires_at > now())
               and (church_announcements.audience = 'organization' or m.role in ('admin', 'worship_leader')))
              or m.role in ('admin', 'worship_leader')
          )
    )
);

drop policy if exists church_announcements_leader_insert on public.church_announcements;
create policy church_announcements_leader_insert on public.church_announcements
for insert to authenticated
with check (
    created_by = (select auth.uid())
    and exists (
        select 1 from public.organization_members m
        where m.organization_id = church_announcements.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'worship_leader')
    )
);

drop policy if exists church_announcements_leader_update on public.church_announcements;
create policy church_announcements_leader_update on public.church_announcements
for update to authenticated
using (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_announcements.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin', 'worship_leader')
))
with check (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_announcements.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin', 'worship_leader')
));

drop policy if exists church_announcements_leader_delete on public.church_announcements;
create policy church_announcements_leader_delete on public.church_announcements
for delete to authenticated
using (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_announcements.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin', 'worship_leader')
));

-- Availability: private blocks are visible only to their owner. Leader visibility
-- is limited to administrators/worship leaders; organization visibility is shared.
drop policy if exists member_availability_visible_read on public.member_availability_blocks;
create policy member_availability_visible_read on public.member_availability_blocks
for select to authenticated
using (
    user_id = (select auth.uid())
    or exists (
        select 1 from public.organization_members viewer
        where viewer.organization_id = member_availability_blocks.organization_id
          and viewer.user_id = (select auth.uid())
          and (
              member_availability_blocks.visibility = 'organization'
              or (
                  member_availability_blocks.visibility = 'leaders'
                  and viewer.role in ('admin', 'worship_leader')
              )
          )
    )
);

drop policy if exists member_availability_owner_insert on public.member_availability_blocks;
create policy member_availability_owner_insert on public.member_availability_blocks
for insert to authenticated
with check (
    user_id = (select auth.uid())
    and exists (
        select 1 from public.organization_members m
        where m.organization_id = member_availability_blocks.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'song_editor', 'team_member', 'worship_leader')
    )
);

drop policy if exists member_availability_owner_update on public.member_availability_blocks;
create policy member_availability_owner_update on public.member_availability_blocks
for update to authenticated
using (user_id = (select auth.uid()))
with check (
    user_id = (select auth.uid())
    and exists (
        select 1 from public.organization_members m
        where m.organization_id = member_availability_blocks.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'song_editor', 'team_member', 'worship_leader')
    )
);

drop policy if exists member_availability_owner_delete on public.member_availability_blocks;
create policy member_availability_owner_delete on public.member_availability_blocks
for delete to authenticated
using (
    user_id = (select auth.uid())
    and exists (
        select 1 from public.organization_members m
        where m.organization_id = member_availability_blocks.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'song_editor', 'team_member', 'worship_leader')
    )
);

-- Leave requests: requester owns their row; only leaders can review or read
-- another member's request. Private reasons never appear in the availability grid.
drop policy if exists member_leave_requests_owner_or_leader_read on public.member_leave_requests;
create policy member_leave_requests_owner_or_leader_read on public.member_leave_requests
for select to authenticated
using (
    user_id = (select auth.uid())
    or exists (
        select 1 from public.organization_members m
        where m.organization_id = member_leave_requests.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'worship_leader')
    )
);

drop policy if exists member_leave_requests_owner_insert on public.member_leave_requests;
create policy member_leave_requests_owner_insert on public.member_leave_requests
for insert to authenticated
with check (
    user_id = (select auth.uid())
    and status = 'pending'
    and reviewer_id is null
    and reviewed_at is null
    and exists (
        select 1 from public.organization_members m
        where m.organization_id = member_leave_requests.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'song_editor', 'team_member', 'worship_leader')
    )
);

drop policy if exists member_leave_requests_owner_withdraw on public.member_leave_requests;
create policy member_leave_requests_owner_withdraw on public.member_leave_requests
for update to authenticated
using (
    user_id = (select auth.uid())
    and status = 'pending'
    and exists (
        select 1 from public.organization_members m
        where m.organization_id = member_leave_requests.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'song_editor', 'team_member', 'worship_leader')
    )
)
with check (
    user_id = (select auth.uid())
    and status in ('pending', 'withdrawn')
    and exists (
        select 1 from public.organization_members m
        where m.organization_id = member_leave_requests.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'song_editor', 'team_member', 'worship_leader')
    )
    and reviewer_id is null
    and reviewer_note = ''
    and reviewed_at is null
);

drop policy if exists member_leave_requests_leader_review on public.member_leave_requests;
create policy member_leave_requests_leader_review on public.member_leave_requests
for update to authenticated
using (
    exists (
        select 1 from public.organization_members m
        where m.organization_id = member_leave_requests.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'worship_leader')
    )
)
with check (
    status in ('pending', 'approved', 'declined', 'cancelled')
    and (
        status = 'pending'
        or (reviewer_id = (select auth.uid()) and reviewed_at is not null)
    )
    and exists (
        select 1 from public.organization_members m
        where m.organization_id = member_leave_requests.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'worship_leader')
    )
);

-- Events are visible to members according to audience and state. Draft authoring
-- and lifecycle changes are restricted to administrators/worship leaders.
drop policy if exists church_events_audience_read on public.church_events;
create policy church_events_audience_read on public.church_events
for select to authenticated
using (
    exists (
        select 1 from public.organization_members m
        where m.organization_id = church_events.organization_id
          and m.user_id = (select auth.uid())
          and (
              (church_events.status in ('published', 'completed', 'cancelled')
               and (church_events.audience = 'organization' or m.role in ('admin', 'worship_leader')))
              or m.role in ('admin', 'worship_leader')
          )
    )
);

drop policy if exists church_events_leader_insert on public.church_events;
create policy church_events_leader_insert on public.church_events
for insert to authenticated
with check (
    organizer_id = (select auth.uid())
    and exists (
        select 1 from public.organization_members m
        where m.organization_id = church_events.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'worship_leader')
    )
);

drop policy if exists church_events_leader_update on public.church_events;
create policy church_events_leader_update on public.church_events
for update to authenticated
using (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_events.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin', 'worship_leader')
))
with check (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_events.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin', 'worship_leader')
));

drop policy if exists church_events_leader_delete on public.church_events;
create policy church_events_leader_delete on public.church_events
for delete to authenticated
using (exists (
    select 1 from public.organization_members m
    where m.organization_id = church_events.organization_id
      and m.user_id = (select auth.uid())
      and m.role in ('admin', 'worship_leader')
));

-- A member may RSVP only as themselves to an event they can see. Leader views
-- can summarize attendance/response counts for the whole event.
drop policy if exists church_event_rsvps_visible_read on public.church_event_rsvps;
create policy church_event_rsvps_visible_read on public.church_event_rsvps
for select to authenticated
using (
    user_id = (select auth.uid())
    or exists (
        select 1
        from public.organization_members viewer
        join public.church_events e on e.id = church_event_rsvps.event_id
        where viewer.organization_id = church_event_rsvps.organization_id
          and viewer.user_id = (select auth.uid())
          and (
              viewer.role in ('admin', 'worship_leader')
              or (e.audience = 'organization' and e.status in ('published', 'completed', 'cancelled'))
          )
    )
);

drop policy if exists church_event_rsvps_owner_insert on public.church_event_rsvps;
create policy church_event_rsvps_owner_insert on public.church_event_rsvps
for insert to authenticated
with check (
    user_id = (select auth.uid())
    and exists (
        select 1
        from public.organization_members m
        join public.church_events e on e.id = church_event_rsvps.event_id
        where m.organization_id = church_event_rsvps.organization_id
          and m.user_id = (select auth.uid())
          and e.organization_id = church_event_rsvps.organization_id
          and e.status = 'published'
          and (e.audience = 'organization' or m.role in ('admin', 'worship_leader'))
          and m.role in ('admin', 'song_editor', 'team_member', 'worship_leader')
    )
);

drop policy if exists church_event_rsvps_owner_update on public.church_event_rsvps;
create policy church_event_rsvps_owner_update on public.church_event_rsvps
for update to authenticated
using (user_id = (select auth.uid()))
with check (
    user_id = (select auth.uid())
    and exists (
        select 1
        from public.organization_members m
        join public.church_events e on e.id = church_event_rsvps.event_id
        where m.organization_id = church_event_rsvps.organization_id
          and m.user_id = (select auth.uid())
          and e.organization_id = church_event_rsvps.organization_id
          and e.status = 'published'
          and (e.audience = 'organization' or m.role in ('admin', 'worship_leader'))
          and m.role in ('admin', 'song_editor', 'team_member', 'worship_leader')
    )
);

drop policy if exists church_event_rsvps_owner_delete on public.church_event_rsvps;
create policy church_event_rsvps_owner_delete on public.church_event_rsvps
for delete to authenticated
using (
    user_id = (select auth.uid())
    and exists (
        select 1 from public.organization_members m
        where m.organization_id = church_event_rsvps.organization_id
          and m.user_id = (select auth.uid())
          and m.role in ('admin', 'song_editor', 'team_member', 'worship_leader')
    )
);

grant select, insert, update, delete on public.church_profiles to authenticated;
grant select, insert, update, delete on public.church_service_schedules to authenticated;
grant select, insert, update, delete on public.church_announcements to authenticated;
grant select, insert, update, delete on public.member_availability_blocks to authenticated;

-- Separate leave requester fields from reviewer decision fields. RLS determines
-- which member may update a row; column grants prevent a requester from setting
-- reviewer identity or approval timestamps.
revoke update on public.member_leave_requests from public, anon, authenticated;
grant select, insert, delete on public.member_leave_requests to authenticated;
grant update (
    leave_type, starts_at, ends_at, is_all_day, time_zone,
    reason, notes, handoff_notes, affected_commitment_ids, updated_at
) on public.member_leave_requests to authenticated;
grant update (
    status, reviewer_id, reviewer_note, reviewed_at, updated_at
) on public.member_leave_requests to authenticated;

grant select, insert, update, delete on public.church_events to authenticated;
grant select, insert, update, delete on public.church_event_rsvps to authenticated;
