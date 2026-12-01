ALTER TABLE public.songs
    ADD COLUMN IF NOT EXISTS artwork_path text;

ALTER TABLE public.song_setlists
    ADD COLUMN IF NOT EXISTS artwork_path text;

INSERT INTO storage.buckets (
    id,
    name,
    public,
    file_size_limit,
    allowed_mime_types
)
VALUES (
    'song-artwork',
    'song-artwork',
    false,
    5242880,
    ARRAY['image/jpeg', 'image/png', 'image/webp']
)
ON CONFLICT (id) DO UPDATE
SET public = false,
    file_size_limit = 5242880,
    allowed_mime_types = ARRAY['image/jpeg', 'image/png', 'image/webp'];

DROP POLICY IF EXISTS song_artwork_read_members ON storage.objects;
CREATE POLICY song_artwork_read_members
ON storage.objects
FOR SELECT
TO authenticated
USING (
    bucket_id = 'song-artwork'
    AND private.is_org_member((storage.foldername(name))[1]::uuid)
    AND (
        (
            (storage.foldername(name))[2] = 'songs'
            AND EXISTS (
                SELECT 1
                FROM public.songs s
                WHERE s.id = (storage.foldername(name))[3]::uuid
                  AND s.organization_id = (storage.foldername(name))[1]::uuid
            )
        )
        OR
        (
            (storage.foldername(name))[2] = 'setlists'
            AND EXISTS (
                SELECT 1
                FROM public.song_setlists sl
                WHERE sl.id = (storage.foldername(name))[3]::uuid
                  AND sl.organization_id = (storage.foldername(name))[1]::uuid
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
        (storage.foldername(name))[1]::uuid,
        ARRAY['admin', 'worship_leader', 'song_editor']
    )
    AND (
        (
            (storage.foldername(name))[2] = 'songs'
            AND EXISTS (
                SELECT 1
                FROM public.songs s
                WHERE s.id = (storage.foldername(name))[3]::uuid
                  AND s.organization_id = (storage.foldername(name))[1]::uuid
            )
        )
        OR
        (
            (storage.foldername(name))[2] = 'setlists'
            AND EXISTS (
                SELECT 1
                FROM public.song_setlists sl
                WHERE sl.id = (storage.foldername(name))[3]::uuid
                  AND sl.organization_id = (storage.foldername(name))[1]::uuid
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
        (storage.foldername(name))[1]::uuid,
        ARRAY['admin', 'worship_leader', 'song_editor']
    )
    AND (
        (
            (storage.foldername(name))[2] = 'songs'
            AND EXISTS (
                SELECT 1
                FROM public.songs s
                WHERE s.id = (storage.foldername(name))[3]::uuid
                  AND s.organization_id = (storage.foldername(name))[1]::uuid
            )
        )
        OR
        (
            (storage.foldername(name))[2] = 'setlists'
            AND EXISTS (
                SELECT 1
                FROM public.song_setlists sl
                WHERE sl.id = (storage.foldername(name))[3]::uuid
                  AND sl.organization_id = (storage.foldername(name))[1]::uuid
            )
        )
    )
);
