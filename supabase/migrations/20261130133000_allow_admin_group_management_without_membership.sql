-- Let organization Administrators administer a group without first joining it.
-- Non-admin owners/moderators still need to be members of the specific group.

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
                              from public.chat_conversation_members as actor
                             where actor.organization_id = conversation.organization_id
                               and actor.conversation_id = conversation.id
                               and actor.user_id = (select auth.uid())
                               and actor.member_role in ('owner', 'moderator')
                        )
                    )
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
              join public.chat_conversation_members as target
                on target.organization_id = conversation.organization_id
               and target.conversation_id = conversation.id
             where conversation.id = p_conversation_id
               and conversation.conversation_type = 'group'
               and target.user_id = p_target_user_id
               and target.member_role <> 'owner'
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
                              from public.chat_conversation_members as actor
                             where actor.organization_id = conversation.organization_id
                               and actor.conversation_id = conversation.id
                               and actor.user_id = (select auth.uid())
                               and (
                                    actor.member_role = 'owner'
                                    or (
                                        actor.member_role = 'moderator'
                                        and target.member_role = 'member'
                                    )
                               )
                        )
                    )
               )
       );
$function$;

revoke all on function private.can_manage_group_chat_members(uuid) from public, anon;
revoke all on function private.can_remove_group_chat_member(uuid, uuid) from public, anon;
grant execute on function private.can_manage_group_chat_members(uuid) to authenticated;
grant execute on function private.can_remove_group_chat_member(uuid, uuid) to authenticated;
