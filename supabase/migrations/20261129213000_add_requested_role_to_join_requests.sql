ALTER TABLE public.organization_join_requests
    ADD COLUMN requested_role text NOT NULL DEFAULT 'team_member';

ALTER TABLE public.organization_join_requests
    ADD CONSTRAINT organization_join_requests_requested_role_check
    CHECK (requested_role IN ('song_editor', 'team_member', 'viewer'));

CREATE OR REPLACE FUNCTION public.request_to_join(
    p_organization_id uuid,
    p_message text,
    p_requested_role text
)
RETURNS uuid
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $function$
DECLARE
    v_user_id uuid := auth.uid();
    v_request_id uuid;
    v_display_name text;
BEGIN
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Authentication required';
    END IF;

    IF p_requested_role IS NULL
       OR p_requested_role NOT IN ('song_editor', 'team_member', 'viewer') THEN
        RAISE EXCEPTION 'Invalid requested role';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM public.organization_members
        WHERE user_id = v_user_id
    ) THEN
        RAISE EXCEPTION 'This account already belongs to an organization';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.organizations
        WHERE id = p_organization_id
    ) THEN
        RAISE EXCEPTION 'Organization not found';
    END IF;

    SELECT COALESCE(NULLIF(TRIM(display_name), ''), 'UnityHub member')
    INTO v_display_name
    FROM public.profiles
    WHERE id = v_user_id;

    INSERT INTO public.organization_join_requests (
        organization_id,
        user_id,
        message,
        requester_display_name,
        requested_role
    )
    VALUES (
        p_organization_id,
        v_user_id,
        COALESCE(p_message, ''),
        COALESCE(v_display_name, 'UnityHub member'),
        p_requested_role
    )
    ON CONFLICT (organization_id, user_id) DO UPDATE
    SET message = EXCLUDED.message,
        requester_display_name = EXCLUDED.requester_display_name,
        requested_role = EXCLUDED.requested_role,
        status = 'pending',
        reviewed_by = NULL,
        reviewed_at = NULL
    RETURNING id INTO v_request_id;

    RETURN v_request_id;
END;
$function$;

REVOKE EXECUTE ON FUNCTION public.request_to_join(uuid, text, text) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.request_to_join(uuid, text, text) TO authenticated;
