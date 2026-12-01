-- Song practice media metadata and private storage.
-- Audio objects are organization/song scoped and remain private; clients receive short-lived signed URLs.

alter table public.songs
    add column if not exists reference_audio_path text,
    add column if not exists reference_youtube_url text,
    add column if not exists cover_image_path text;

alter table public.songs
    add constraint songs_reference_youtube_url_length_check
    check (reference_youtube_url is null or char_length(reference_youtube_url) <= 512);

revoke update on table public.songs from public, anon, authenticated;
grant update (title, artist, key_signature, tempo, time_signature, chordpro, notes, updated_by)
    on public.songs to authenticated;
grant update (reference_audio_path, reference_youtube_url, cover_image_path)
    on public.songs to authenticated;

create policy songs_update_practice_media
    on public.songs
    for update
    to authenticated
    using (
        private.has_org_role(organization_id, array['admin', 'worship_leader', 'song_editor']::text[])
    )
    with check (
        private.has_org_role(organization_id, array['admin', 'worship_leader', 'song_editor']::text[])
    );

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
    'song-media',
    'song-media',
    false,
    31457280,
    array['audio/mpeg', 'audio/mp3', 'audio/mp4', 'audio/aac', 'audio/wav', 'audio/x-wav', 'audio/ogg']
)
on conflict (id) do update
set public = false,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

create policy song_media_read_organization_members
    on storage.objects
    for select
    to authenticated
    using (
        bucket_id = 'song-media'
        and split_part(name, '/', 1) ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        and private.is_org_member(split_part(name, '/', 1)::uuid)
    );

create policy song_media_insert_song_editors
    on storage.objects
    for insert
    to authenticated
    with check (
        bucket_id = 'song-media'
        and split_part(name, '/', 1) ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        and split_part(name, '/', 2) ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        and private.has_org_role(split_part(name, '/', 1)::uuid, array['admin', 'worship_leader', 'song_editor']::text[])
        and exists (
            select 1 from public.songs song
            where song.id = split_part(name, '/', 2)::uuid
              and song.organization_id = split_part(name, '/', 1)::uuid
        )
    );

create policy song_media_delete_song_editors
    on storage.objects
    for delete
    to authenticated
    using (
        bucket_id = 'song-media'
        and split_part(name, '/', 1) ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        and split_part(name, '/', 2) ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        and private.has_org_role(split_part(name, '/', 1)::uuid, array['admin', 'worship_leader', 'song_editor']::text[])
        and exists (
            select 1 from public.songs song
            where song.id = split_part(name, '/', 2)::uuid
              and song.organization_id = split_part(name, '/', 1)::uuid
        )
    );
