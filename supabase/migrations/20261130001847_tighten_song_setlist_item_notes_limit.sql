alter table public.song_setlist_items
    drop constraint if exists song_setlist_items_notes_length_check;

alter table public.song_setlist_items
    add constraint song_setlist_items_notes_length_check
    check (char_length(notes) <= 500);
