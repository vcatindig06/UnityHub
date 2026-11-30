-- Preserve the conversation owner/moderator model while honoring app roles.
-- An organization Administrator has full group administration access.
-- A Guest remains read-only even if they were previously made a group owner.

create or replace function private.is_group_chat_owner(p_conversation_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $function$
    select auth.uid() is not null
       and exists (
            select 1
              from public.chat_conversations as conversation
             where conversation.id = p_conversation_id
               and conversation.conversation_type = 'group'
               and (
                    private.has_org_role(
                        conversation.organization_id,
                        array['admin']::text[]
                    )
                    or (
                        private.has_org_role(
                            conversation.organization_id,
                            array['song_editor', 'team_member', 'worship_leader']::text[]
                        )
                        and exists (
                            select 1
                              from public.chat_conversation_members as member
                             where member.organization_id = conversation.organization_id
                               and member.conversation_id = conversation.id
                               and member.user_id = (select auth.uid())
                               and member.member_role = 'owner'
                        )
                    )
               )
       );
$function$;

create or replace function private.can_manage_group_chat_members(p_conversation_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $function$
    select auth.uid() is not null
       and exists (
            select 1
              from public.chat_conversations as conversation
              join public.chat_conversation_members as member
                on member.organization_id = conversation.organization_id
               and member.conversation_id = conversation.id
             where conversation.id = p_conversation_id
               and conversation.conversation_type = 'group'
               and member.user_id = (select auth.uid())
               and (
                    member.member_role in ('owner', 'moderator')
                    or private.has_org_role(
                        conversation.organization_id,
                        array['admin']::text[]
                    )
               )
               and private.has_org_role(
                    conversation.organization_id,
                    array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
               )
       );
$function$;

create or replace function private.can_remove_group_chat_member(
    p_conversation_id uuid,
    p_target_user_id uuid
)
returns boolean
language sql
stable
security definer
set search_path = ''
as $function$
    select auth.uid() is not null
       and exists (
            select 1
              from public.chat_conversations as conversation
              join public.chat_conversation_members as actor
                on actor.organization_id = conversation.organization_id
               and actor.conversation_id = conversation.id
              join public.chat_conversation_members as target
                on target.organization_id = conversation.organization_id
               and target.conversation_id = conversation.id
             where conversation.id = p_conversation_id
               and conversation.conversation_type = 'group'
               and actor.user_id = (select auth.uid())
               and target.user_id = p_target_user_id
               and target.member_role <> 'owner'
               and private.has_org_role(
                    conversation.organization_id,
                    array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
               )
               and (
                    actor.member_role = 'owner'
                    or (actor.member_role = 'moderator' and target.member_role = 'member')
                    or private.has_org_role(
                        conversation.organization_id,
                        array['admin']::text[]
                    )
               )
       );
$function$;

revoke all on function private.is_group_chat_owner(uuid) from public, anon;
revoke all on function private.can_manage_group_chat_members(uuid) from public, anon;
revoke all on function private.can_remove_group_chat_member(uuid, uuid) from public, anon;
grant execute on function private.is_group_chat_owner(uuid) to authenticated;
grant execute on function private.can_manage_group_chat_members(uuid) to authenticated;
grant execute on function private.can_remove_group_chat_member(uuid, uuid) to authenticated;

drop policy if exists chat_conversations_update_group_owner on public.chat_conversations;
create policy chat_conversations_update_group_owner
on public.chat_conversations
for update to authenticated
using (
    conversation_type = 'group'
    and private.is_group_chat_owner(id)
)
with check (
    conversation_type = 'group'
    and private.is_group_chat_owner(id)
);

create or replace function public.rename_group_chat(
    p_conversation_id uuid,
    p_title text
)
returns void
language plpgsql
security invoker
set search_path = ''
as $function$
begin
    if auth.uid() is null
       or char_length(btrim(coalesce(p_title, ''))) not between 2 and 80
       or not private.is_group_chat_owner(p_conversation_id) then
        raise exception 'Only this group owner or an organization administrator can rename the group. Use a name between 2 and 80 characters.'
            using errcode = '42501';
    end if;

    update public.chat_conversations
       set title = btrim(p_title), updated_at = now()
     where id = p_conversation_id
       and conversation_type = 'group';
end;
$function$;

revoke all on function public.rename_group_chat(uuid, text) from public, anon;
grant execute on function public.rename_group_chat(uuid, text) to authenticated;
