-- Qualify the outer Storage object path explicitly: "name" is also a
-- column on song_setlists, so an unqualified reference inside EXISTS can bind
-- to the inner table instead of storage.objects.
DROP POLICY IF EXISTS song_artwork_read_members ON storage.objects;
CREATE POLICY song_artwork_read_members
ON storage.objects
FOR SELECT
TO authenticated
USING (
    bucket_id = 'song-artwork'
    AND private.is_org_member((storage.foldername(objects.name))[1]::uuid)
    AND (
        (
            (storage.foldername(objects.name))[2] = 'songs'
            AND EXISTS (
                SELECT 1
                FROM public.songs s
                WHERE s.id = (storage.foldername(objects.name))[3]::uuid
                  AND s.organization_id = (storage.foldername(objects.name))[1]::uuid
            )
        )
        OR
        (
            (storage.foldername(objects.name))[2] = 'setlists'
            AND EXISTS (
                SELECT 1
                FROM public.song_setlists sl
                WHERE sl.id = (storage.foldername(objects.name))[3]::uuid
                  AND sl.organization_id = (storage.foldername(objects.name))[1]::uuid
            )
        )
    )
);

DROP POLICY IF EXISTS song_artwork_insert_editors ON storage.objects;
CREATE POLICY song_artwork_insert_editors
ON storage.objects
FOR INSERT
TO authenticated
WITH CHECK (
    bucket_id = 'song-artwork'
    AND private.has_org_role(
        (storage.foldername(objects.name))[1]::uuid,
        ARRAY['admin', 'worship_leader', 'song_editor']
    )
    AND (
        (
            (storage.foldername(objects.name))[2] = 'songs'
            AND EXISTS (
                SELECT 1
                FROM public.songs s
                WHERE s.id = (storage.foldername(objects.name))[3]::uuid
                  AND s.organization_id = (storage.foldername(objects.name))[1]::uuid
            )
        )
        OR
        (
            (storage.foldername(objects.name))[2] = 'setlists'
            AND EXISTS (
                SELECT 1
                FROM public.song_setlists sl
                WHERE sl.id = (storage.foldername(objects.name))[3]::uuid
                  AND sl.organization_id = (storage.foldername(objects.name))[1]::uuid
            )
        )
    )
);

DROP POLICY IF EXISTS song_artwork_delete_editors ON storage.objects;
CREATE POLICY song_artwork_delete_editors
ON storage.objects
FOR DELETE
TO authenticated
USING (
    bucket_id = 'song-artwork'
    AND private.has_org_role(
        (storage.foldername(objects.name))[1]::uuid,
        ARRAY['admin', 'worship_leader', 'song_editor']
    )
    AND (
        (
            (storage.foldername(objects.name))[2] = 'songs'
            AND EXISTS (
                SELECT 1
                FROM public.songs s
                WHERE s.id = (storage.foldername(objects.name))[3]::uuid
                  AND s.organization_id = (storage.foldername(objects.name))[1]::uuid
            )
        )
        OR
        (
            (storage.foldername(objects.name))[2] = 'setlists'
            AND EXISTS (
                SELECT 1
                FROM public.song_setlists sl
                WHERE sl.id = (storage.foldername(objects.name))[3]::uuid
                  AND sl.organization_id = (storage.foldername(objects.name))[1]::uuid
            )
        )
    )
);
