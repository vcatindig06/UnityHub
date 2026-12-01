-- Allow editors to change the existing setlist artwork pointer.
-- The existing song_setlists_update_editors RLS policy continues to enforce editor roles.
grant update (artwork_path) on public.song_setlists to authenticated;
