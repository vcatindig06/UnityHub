-- Enforce the product rule: one selected emoji per member per message.
-- Keep the most recently selected reaction if legacy data contains duplicates.
delete from public.team_message_reactions older
using public.team_message_reactions newer
where older.message_id = newer.message_id
  and older.user_id = newer.user_id
  and older.created_at < newer.created_at;

create unique index if not exists team_message_reactions_one_per_user_message
    on public.team_message_reactions (message_id, user_id);
