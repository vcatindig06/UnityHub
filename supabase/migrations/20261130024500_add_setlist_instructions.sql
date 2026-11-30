alter table public.song_setlists
    add column instructions text not null default '',
    add constraint song_setlists_instructions_length_check
        check (char_length(instructions) <= 1000);

-- Preserve the existing organization membership and editor-role RLS policies.
-- Expose only the new column permissions needed by the authenticated app client.
grant select (instructions), insert (instructions), update (instructions)
    on table public.song_setlists to authenticated;
