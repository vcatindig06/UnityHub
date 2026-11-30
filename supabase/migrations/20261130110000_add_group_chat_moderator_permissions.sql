-- Add delegated moderation to private group conversations.
-- Owners retain full control; moderators can add members and remove regular members.
-- Only the owner can promote/demote moderators or rename the group.

alter table public.chat_conversation_members
    drop constraint if exists chat_conversation_members_member_role_check;

alter table public.chat_conversation_members
    add constraint chat_conversation_members_member_role_check
    check (member_role in ('owner', 'moderator', 'member'));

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
              join public.chat_conversation_members as member
                on member.organization_id = conversation.organization_id
               and member.conversation_id = conversation.id
             where conversation.id = p_conversation_id
               and conversation.conversation_type = 'group'
               and member.user_id = (select auth.uid())
               and member.member_role = 'owner'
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
               and member.member_role in ('owner', 'moderator')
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
               and (
                    actor.member_role = 'owner'
                    or (actor.member_role = 'moderator' and target.member_role = 'member')
               )
       );
$function$;

revoke all on function private.is_group_chat_owner(uuid)
    from public, anon;
revoke all on function private.can_manage_group_chat_members(uuid)
    from public, anon;
revoke all on function private.can_remove_group_chat_member(uuid, uuid)
    from public, anon;
grant execute on function private.is_group_chat_owner(uuid)
    to authenticated;
grant execute on function private.can_manage_group_chat_members(uuid)
    to authenticated;
grant execute on function private.can_remove_group_chat_member(uuid, uuid)
    to authenticated;

drop policy if exists chat_conversation_members_insert_group_owner
    on public.chat_conversation_members;
create policy chat_conversation_members_insert_group_owner
    on public.chat_conversation_members
    for insert to authenticated
    with check (
        member_role = 'member'
        and private.is_org_member_of(organization_id, user_id)
        and private.can_manage_group_chat_members(conversation_id)
        and exists (
            select 1
              from public.chat_conversations as conversation
             where conversation.id = conversation_id
               and conversation.organization_id = chat_conversation_members.organization_id
               and conversation.conversation_type = 'group'
        )
    );

drop policy if exists chat_conversation_members_delete_group_owner
    on public.chat_conversation_members;
create policy chat_conversation_members_delete_group_owner
    on public.chat_conversation_members
    for delete to authenticated
    using (private.can_remove_group_chat_member(conversation_id, user_id));

drop policy if exists chat_conversation_members_update_group_owner
    on public.chat_conversation_members;
create policy chat_conversation_members_update_group_owner
    on public.chat_conversation_members
    for update to authenticated
    using (
        member_role <> 'owner'
        and private.is_group_chat_owner(conversation_id)
    )
    with check (
        member_role in ('member', 'moderator')
        and private.is_group_chat_owner(conversation_id)
    );

grant update (member_role) on public.chat_conversation_members to authenticated;

create or replace function public.set_group_chat_member_role(
    p_conversation_id uuid,
    p_user_id uuid,
    p_member_role text
)
returns void
language plpgsql
security invoker
set search_path = ''
as $function$
begin
    if p_member_role is null or p_member_role not in ('member', 'moderator')
       or not private.is_group_chat_owner(p_conversation_id) then
        raise exception 'Only this group owner can assign member or moderator permissions.'
            using errcode = '42501';
    end if;

    update public.chat_conversation_members
       set member_role = p_member_role
     where conversation_id = p_conversation_id
       and user_id = p_user_id
       and member_role <> 'owner';

    if not found then
        raise exception 'The selected group member could not be updated.'
            using errcode = '22023';
    end if;

    update public.chat_conversations
       set updated_at = now()
     where id = p_conversation_id
       and conversation_type = 'group';
end;
$function$;

revoke all on function public.set_group_chat_member_role(uuid, uuid, text)
    from public, anon;
grant execute on function public.set_group_chat_member_role(uuid, uuid, text)
    to authenticated;
