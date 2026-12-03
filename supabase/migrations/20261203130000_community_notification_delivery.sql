-- Community notification delivery for published announcements and leave workflows.
-- Notification rows are inserted by SECURITY DEFINER trigger handlers only; API users
-- retain recipient-scoped SELECT/UPDATE and cannot insert notifications directly.

alter table public.notifications
  add column if not exists announcement_id uuid,
  add column if not exists leave_request_id uuid;

do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conrelid = 'public.notifications'::regclass
      and conname = 'notifications_announcement_id_fkey'
  ) then
    alter table public.notifications
      add constraint notifications_announcement_id_fkey
      foreign key (announcement_id)
      references public.church_announcements(id)
      on delete cascade;
  end if;

  if not exists (
    select 1 from pg_constraint
    where conrelid = 'public.notifications'::regclass
      and conname = 'notifications_leave_request_id_fkey'
  ) then
    alter table public.notifications
      add constraint notifications_leave_request_id_fkey
      foreign key (leave_request_id)
      references public.member_leave_requests(id)
      on delete cascade;
  end if;
end $$;

alter table public.notifications
  drop constraint if exists notifications_type_check;

-- PostgreSQL derives the legacy constraint name from the column when no
-- explicit name was supplied; the disposable CI baseline has that name.
alter table public.notifications
  drop constraint if exists notifications_notification_type_check;

alter table public.notifications
  add constraint notifications_type_check
  check (notification_type = any (array[
    'assignment_created',
    'assignment_reminder',
    'assignment_response',
    'rehearsal_assigned',
    'rehearsal_response',
    'team_message',
    'church_announcement',
    'leave_request_submitted',
    'leave_request_decision',
    'leave_request_withdrawn'
  ]::text[]));

create index if not exists notifications_announcement_recipient_idx
  on public.notifications(announcement_id, recipient_user_id)
  where announcement_id is not null;

create index if not exists notifications_leave_request_recipient_idx
  on public.notifications(leave_request_id, recipient_user_id)
  where leave_request_id is not null;

create schema if not exists private;

create or replace function private.notify_church_announcement_published()
returns trigger
language plpgsql
security definer
set search_path = ''
as $function$
declare
  publish_actor uuid;
  publish_stamp text;
begin
  if new.status <> 'published'
     or (new.publish_at is not null and new.publish_at > now())
     or (new.expires_at is not null and new.expires_at <= now()) then
    return new;
  end if;

  if tg_op = 'UPDATE' then
    if old.status = 'published'
       and old.audience = new.audience
       and old.publish_at is not distinct from new.publish_at then
      return new;
    end if;
  end if;

  publish_actor := coalesce(new.updated_by, new.created_by);
  publish_stamp := coalesce(new.publish_at, new.updated_at, new.created_at)::text;

  insert into public.notifications (
    organization_id,
    recipient_user_id,
    notification_type,
    title,
    message,
    announcement_id,
    dedupe_key
  )
  select
    new.organization_id,
    member.user_id,
    'church_announcement',
    'New church announcement',
    new.title,
    new.id,
    'announcement:' || new.id::text || ':published:' ||
      publish_stamp || ':' || member.user_id::text
  from public.organization_members as member
  where member.organization_id = new.organization_id
    and member.user_id <> publish_actor
    and (
      new.audience = 'organization'
      or (
        new.audience = 'leaders'
        and member.role in ('admin', 'worship_leader')
      )
    )
  on conflict (dedupe_key) do nothing;

  return new;
end;
$function$;

drop trigger if exists church_announcement_notification_published
  on public.church_announcements;

create trigger church_announcement_notification_published
after insert or update of status, audience, publish_at
on public.church_announcements
for each row
execute function private.notify_church_announcement_published();

create or replace function private.notify_leave_request_status()
returns trigger
language plpgsql
security definer
set search_path = ''
as $function$
declare
  transition text;
  notification_kind text;
  notification_title text;
  notification_message text;
  recipient_user_id uuid;
  recipient record;
begin
  if tg_op = 'INSERT' then
    if new.status <> 'pending' then
      return new;
    end if;
    transition := 'submitted';
  else
    if old.status is not distinct from new.status then
      return new;
    end if;

    if new.status = 'pending' and old.status = 'draft' then
      transition := 'submitted';
    elsif new.status = 'withdrawn' and old.status = 'pending' then
      transition := 'withdrawn';
    elsif new.status in ('approved', 'declined', 'cancelled')
       and old.status = 'pending' then
      transition := 'decision';
    else
      return new;
    end if;
  end if;

  if transition = 'submitted' then
    notification_kind := 'leave_request_submitted';
    notification_title := 'Leave request submitted';
    notification_message := 'A team member submitted a leave request. Open My Availability to review it.';
  elsif transition = 'withdrawn' then
    notification_kind := 'leave_request_withdrawn';
    notification_title := 'Leave request withdrawn';
    notification_message := 'A team member withdrew a leave request. Open My Availability to review the updated coverage.';
  else
    notification_kind := 'leave_request_decision';
    notification_title := case new.status
      when 'approved' then 'Leave request approved'
      when 'declined' then 'Leave request declined'
      else 'Leave request cancelled'
    end;
    notification_message := 'Your leave request has been ' || new.status || '.';
  end if;

  if transition = 'decision' then
    recipient_user_id := new.user_id;
    insert into public.notifications (
      organization_id,
      recipient_user_id,
      notification_type,
      title,
      message,
      leave_request_id,
      dedupe_key
    )
    values (
      new.organization_id,
      recipient_user_id,
      notification_kind,
      notification_title,
      notification_message,
      new.id,
      'leave-request:' || new.id::text || ':' || transition || ':' ||
        new.status || ':' || recipient_user_id::text
    )
    on conflict (dedupe_key) do nothing;
  else
    for recipient in
      select member.user_id
      from public.organization_members as member
      where member.organization_id = new.organization_id
        and member.user_id <> new.user_id
        and member.role in ('admin', 'worship_leader')
      order by member.user_id
    loop
      insert into public.notifications (
        organization_id,
        recipient_user_id,
        notification_type,
        title,
        message,
        leave_request_id,
        dedupe_key
      )
      values (
        new.organization_id,
        recipient.user_id,
        notification_kind,
        notification_title,
        notification_message,
        new.id,
        'leave-request:' || new.id::text || ':' || transition || ':' ||
          recipient.user_id::text
      )
      on conflict (dedupe_key) do nothing;
    end loop;
  end if;

  return new;
end;
$function$;

drop trigger if exists member_leave_request_notification_insert
  on public.member_leave_requests;
drop trigger if exists member_leave_request_notification_status
  on public.member_leave_requests;

create trigger member_leave_request_notification_insert
after insert
on public.member_leave_requests
for each row
execute function private.notify_leave_request_status();

create trigger member_leave_request_notification_status
after update of status
on public.member_leave_requests
for each row
when (old.status is distinct from new.status)
execute function private.notify_leave_request_status();

revoke all on function private.notify_church_announcement_published()
  from public, anon, authenticated;
revoke all on function private.notify_leave_request_status()
  from public, anon, authenticated;
