alter table public.song_setlist_items
    add column if not exists notes text not null default '';

do $$
begin
    if not exists (
        select 1
        from pg_constraint
        where conname = 'song_setlist_items_notes_length_check'
          and conrelid = 'public.song_setlist_items'::regclass
    ) then
        alter table public.song_setlist_items
            add constraint song_setlist_items_notes_length_check
            check (char_length(notes) <= 1000);
    end if;
end;
$$;

-- Preserve the existing editor-only RLS policy while granting only the
-- additional column that the arrangement-notes editor needs to change.
grant update (notes) on table public.song_setlist_items to authenticated;
