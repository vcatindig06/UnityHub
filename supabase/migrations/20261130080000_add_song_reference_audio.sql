ALTER TABLE public.songs
    ADD COLUMN IF NOT EXISTS reference_audio_path text,
    ADD COLUMN IF NOT EXISTS reference_youtube_url text;

INSERT INTO storage.buckets (
    id,
    name,
    public,
    file_size_limit,
    allowed_mime_types
)
VALUES (
    'song-reference-audio',
    'song-reference-audio',
    false,
    20971520,
    ARRAY['audio/mpeg', 'audio/mp3']
)
ON CONFLICT (id) DO UPDATE
SET public = false,
    file_size_limit = 20971520,
    allowed_mime_types = ARRAY['audio/mpeg', 'audio/mp3'];

DROP POLICY IF EXISTS song_reference_audio_read_members ON storage.objects;
CREATE POLICY song_reference_audio_read_members
ON storage.objects
FOR SELECT
TO authenticated
USING (
    bucket_id = 'song-reference-audio'
    AND private.is_org_member((storage.foldername(name))[1]::uuid)
    AND EXISTS (
        SELECT 1
        FROM public.songs s
        WHERE s.id = (storage.foldername(name))[2]::uuid
          AND s.organization_id = (storage.foldername(name))[1]::uuid
    )
);

DROP POLICY IF EXISTS song_reference_audio_insert_editors ON storage.objects;
CREATE POLICY song_reference_audio_insert_editors
ON storage.objects
FOR INSERT
TO authenticated
WITH CHECK (
    bucket_id = 'song-reference-audio'
    AND private.has_org_role(
        (storage.foldername(name))[1]::uuid,
        ARRAY['admin', 'worship_leader', 'song_editor']
    )
    AND EXISTS (
        SELECT 1
        FROM public.songs s
        WHERE s.id = (storage.foldername(name))[2]::uuid
          AND s.organization_id = (storage.foldername(name))[1]::uuid
    )
);

DROP POLICY IF EXISTS song_reference_audio_update_editors ON storage.objects;
CREATE POLICY song_reference_audio_update_editors
ON storage.objects
FOR UPDATE
TO authenticated
USING (
    bucket_id = 'song-reference-audio'
    AND private.has_org_role(
        (storage.foldername(name))[1]::uuid,
        ARRAY['admin', 'worship_leader', 'song_editor']
    )
)
WITH CHECK (
    bucket_id = 'song-reference-audio'
    AND private.has_org_role(
        (storage.foldername(name))[1]::uuid,
        ARRAY['admin', 'worship_leader', 'song_editor']
    )
);

DROP POLICY IF EXISTS song_reference_audio_delete_editors ON storage.objects;
CREATE POLICY song_reference_audio_delete_editors
ON storage.objects
FOR DELETE
TO authenticated
USING (
    bucket_id = 'song-reference-audio'
    AND private.has_org_role(
        (storage.foldername(name))[1]::uuid,
        ARRAY['admin', 'worship_leader', 'song_editor']
    )
);
