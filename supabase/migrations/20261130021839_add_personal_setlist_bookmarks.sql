-- Personal setlist bookmarks are private to each signed-in organization member.
create table public.setlist_bookmarks (
    user_id uuid not null references auth.users(id) on delete cascade,
    organization_id uuid not null references public.organizations(id) on delete cascade,
    setlist_id uuid not null,
    created_at timestamptz not null default now(),
    constraint setlist_bookmarks_pkey primary key (user_id, setlist_id),
    constraint setlist_bookmarks_setlist_org_fkey
        foreign key (setlist_id, organization_id)
        references public.song_setlists(id, organization_id)
        on delete cascade
);

create index setlist_bookmarks_setlist_id_idx
    on public.setlist_bookmarks (setlist_id);

alter table public.setlist_bookmarks enable row level security;

create policy setlist_bookmarks_select_own_team_setlists
    on public.setlist_bookmarks
    for select
    to authenticated
    using (
        user_id = (select auth.uid())
        and private.is_org_member(organization_id)
    );

create policy setlist_bookmarks_insert_own_team_setlists
    on public.setlist_bookmarks
    for insert
    to authenticated
    with check (
        user_id = (select auth.uid())
        and private.is_org_member(organization_id)
        and exists (
            select 1
            from public.song_setlists as setlist
            where setlist.id = setlist_bookmarks.setlist_id
              and setlist.organization_id = setlist_bookmarks.organization_id
        )
    );

create policy setlist_bookmarks_delete_own_team_setlists
    on public.setlist_bookmarks
    for delete
    to authenticated
    using (
        user_id = (select auth.uid())
        and private.is_org_member(organization_id)
    );

revoke all on table public.setlist_bookmarks from anon, public, authenticated;
grant select, insert, delete on table public.setlist_bookmarks to authenticated;
