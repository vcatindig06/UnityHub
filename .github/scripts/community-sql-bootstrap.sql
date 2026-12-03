-- Disposable baseline schema for Community migration validation.
-- This is deliberately isolated from the production Supabase project.
create schema if not exists auth;
create schema if not exists storage;
do $$ begin
  if not exists (select 1 from pg_roles where rolname = 'anon') then create role anon nologin; end if;
  if not exists (select 1 from pg_roles where rolname = 'authenticated') then create role authenticated nologin; end if;
end $$;
create table if not exists auth.users (
  id uuid primary key
);
create or replace function auth.uid()
returns uuid
language sql stable
as $$
  select nullif(current_setting('request.jwt.claim.sub', true), '')::uuid
$$;
create table if not exists public.organizations (
  id uuid primary key default gen_random_uuid()
);
create table if not exists public.organization_members (
  organization_id uuid not null references public.organizations(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  role text not null,
  primary key (organization_id, user_id)
);

create schema if not exists private;

-- Small baseline for the existing in-app notification contract. Community
-- migration tests extend this table with announcement/leave relationship IDs.
create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  recipient_user_id uuid not null references auth.users(id) on delete cascade,
  notification_type text not null check (notification_type in (
    'assignment_created','assignment_reminder','assignment_response',
    'rehearsal_assigned','rehearsal_response','team_message'
  )),
  title text not null check (char_length(trim(title)) between 1 and 100),
  message text not null check (char_length(trim(message)) between 1 and 500),
  service_plan_id uuid,
  assignment_id uuid,
  dedupe_key text not null unique,
  created_at timestamptz not null default now(),
  read_at timestamptz,
  rehearsal_id uuid,
  rehearsal_assignment_id uuid,
  team_message_id uuid,
  conversation_id uuid
);
alter table public.notifications enable row level security;
drop policy if exists notifications_read_own on public.notifications;
create policy notifications_read_own on public.notifications
  for select to authenticated
  using (recipient_user_id = (select auth.uid()));
drop policy if exists notifications_mark_own_read on public.notifications;
create policy notifications_mark_own_read on public.notifications
  for update to authenticated
  using (recipient_user_id = (select auth.uid()))
  with check (recipient_user_id = (select auth.uid()));
grant select, update on public.notifications to authenticated;
revoke all on public.notifications from public, anon;
create table if not exists storage.buckets (
  id text primary key,
  name text not null,
  public boolean not null default false,
  file_size_limit bigint,
  allowed_mime_types text[]
);
-- The Supabase image creates storage.buckets before this lightweight
-- compatibility bootstrap. Ensure the columns used by the migration exist
-- even when CREATE TABLE IF NOT EXISTS reused the image's original table.
alter table storage.buckets add column if not exists public boolean not null default false;
alter table storage.buckets add column if not exists file_size_limit bigint;
alter table storage.buckets add column if not exists allowed_mime_types text[];
create table if not exists storage.objects (
  id uuid primary key default gen_random_uuid(),
  bucket_id text not null references storage.buckets(id) on delete cascade,
  name text not null,
  owner_id text,
  unique (bucket_id, name)
);
alter table storage.objects enable row level security;
create or replace function storage.foldername(name text)
returns text[]
language sql immutable
as $$
  select case
    when position('/' in name) > 0 then ARRAY[split_part(name, '/', 1)]
    else ARRAY[]::text[]
  end
$$;
grant usage on schema auth, storage to anon, authenticated;
grant execute on function auth.uid() to anon, authenticated;
grant execute on function storage.foldername(text) to authenticated;
grant select, insert, update, delete on storage.objects to authenticated;
create extension if not exists pgtap;
