-- Make the existing group member RPCs honor the delegated moderator role.
-- The row-level policies remain the final authorization boundary.

create or replace function public.add_group_chat_member(
    p_conversation_id uuid,
    p_user_id uuid
)
returns void
language plpgsql
security invoker
set search_path = ''
as $function$
declare
    v_organization_id uuid;
begin
    select conversation.organization_id
      into v_organization_id
      from public.chat_conversations as conversation
     where conversation.id = p_conversation_id
       and conversation.conversation_type = 'group';

    if v_organization_id is null
       or not private.can_manage_group_chat_members(p_conversation_id) then
        raise exception 'Only this group owner or a moderator can add members.'
            using errcode = '42501';
    end if;

    if not private.is_org_member_of(v_organization_id, p_user_id) then
        raise exception 'The selected person is not a member of this organization.'
            using errcode = '42501';
    end if;

    if (select count(*) from public.chat_conversation_members
         where conversation_id = p_conversation_id) >= 50 then
        raise exception 'Groups can contain up to 50 members.'
            using errcode = '22023';
    end if;

    insert into public.chat_conversation_members (
        organization_id, conversation_id, user_id, member_role
    ) values (v_organization_id, p_conversation_id, p_user_id, 'member')
    on conflict (organization_id, conversation_id, user_id) do nothing;

    update public.chat_conversations
       set updated_at = now()
     where id = p_conversation_id;
end;
$function$;

create or replace function public.remove_group_chat_member(
    p_conversation_id uuid,
    p_user_id uuid
)
returns void
language plpgsql
security invoker
set search_path = ''
as $function$
begin
    if auth.uid() is null
       or not private.can_remove_group_chat_member(p_conversation_id, p_user_id) then
        raise exception 'You do not have permission to remove this group member.'
            using errcode = '42501';
    end if;

    delete from public.chat_conversation_members
     where conversation_id = p_conversation_id
       and user_id = p_user_id
       and member_role <> 'owner';

    if not found then
        raise exception 'The selected group member could not be removed.'
            using errcode = '22023';
    end if;

    update public.chat_conversations
       set updated_at = now()
     where id = p_conversation_id;
end;
$function$;

revoke all on function public.add_group_chat_member(uuid, uuid)
    from public, anon;
revoke all on function public.remove_group_chat_member(uuid, uuid)
    from public, anon;
grant execute on function public.add_group_chat_member(uuid, uuid)
    to authenticated;
grant execute on function public.remove_group_chat_member(uuid, uuid)
    to authenticated;
