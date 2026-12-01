-- Enforce one selected emoji per member per message.
-- Keep the most recently selected reaction when repairing legacy duplicates.
with ranked as (
    select ctid,
           row_number() over (
               partition by message_id, user_id
               order by created_at desc, id desc
           ) as reaction_rank
    from public.team_message_reactions
)
delete from public.team_message_reactions target
using ranked
where target.ctid = ranked.ctid
  and ranked.reaction_rank > 1;

create unique index if not exists team_message_reactions_one_per_user_message
    on public.team_message_reactions (message_id, user_id);
