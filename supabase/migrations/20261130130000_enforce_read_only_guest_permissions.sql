-- Enforce the requested four-role access model at the database boundary.
-- "viewer" is the legacy database value displayed as Guest and is read-only.
-- Keep "worship_leader" writable for existing workspaces during the transition.

-- Team messages: organization members may read, but only collaborative roles may write.
drop policy if exists team_messages_insert_conversation_members on public.team_messages;
create policy team_messages_insert_conversation_members
on public.team_messages
for insert to authenticated
with check (
    sender_id = (select auth.uid())
    and private.is_chat_conversation_member(conversation_id)
    and private.has_org_role(
        organization_id,
        array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
    )
);

drop policy if exists team_messages_update_conversation_members on public.team_messages;
create policy team_messages_update_conversation_members
on public.team_messages
for update to authenticated
using (
    private.is_chat_conversation_member(conversation_id)
    and private.has_org_role(
        organization_id,
        array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
    )
)
with check (
    private.is_chat_conversation_member(conversation_id)
    and private.has_org_role(
        organization_id,
        array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
    )
);

-- Reactions are collaborative actions, not read-only guest actions.
drop policy if exists team_message_reactions_insert_conversation_members on public.team_message_reactions;
create policy team_message_reactions_insert_conversation_members
on public.team_message_reactions
for insert to authenticated
with check (
    user_id = (select auth.uid())
    and exists (
        select 1
        from public.team_messages as message
        where message.id = team_message_reactions.message_id
          and message.organization_id = team_message_reactions.organization_id
          and private.is_chat_conversation_member(message.conversation_id)
          and private.has_org_role(
              message.organization_id,
              array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
          )
    )
);

drop policy if exists team_message_reactions_delete_conversation_members on public.team_message_reactions;
create policy team_message_reactions_delete_conversation_members
on public.team_message_reactions
for delete to authenticated
using (
    user_id = (select auth.uid())
    and exists (
        select 1
        from public.team_messages as message
        where message.id = team_message_reactions.message_id
          and message.organization_id = team_message_reactions.organization_id
          and private.is_chat_conversation_member(message.conversation_id)
          and private.has_org_role(
              message.organization_id,
              array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
          )
    )
);

-- Shared library uploads and uploader-owned management require a writable role.
drop policy if exists chat_shared_files_insert_member on public.chat_shared_files;
create policy chat_shared_files_insert_member
on public.chat_shared_files
for insert to authenticated
with check (
    uploader_id = (select auth.uid())
    and private.has_org_role(
        organization_id,
        array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
    )
    and (
        (conversation_id is null and shared_to_team)
        or (
            conversation_id is not null
            and exists (
                select 1
                from public.chat_conversations as conversation
                where conversation.id = chat_shared_files.conversation_id
                  and conversation.organization_id = chat_shared_files.organization_id
            )
            and private.is_chat_conversation_member(conversation_id)
        )
    )
);

drop policy if exists chat_shared_files_delete_own on public.chat_shared_files;
create policy chat_shared_files_delete_own
on public.chat_shared_files
for delete to authenticated
using (
    uploader_id = (select auth.uid())
    and private.has_org_role(
        organization_id,
        array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
    )
);

drop policy if exists chat_shared_files_update_own_library on public.chat_shared_files;
create policy chat_shared_files_update_own_library
on public.chat_shared_files
for update to authenticated
using (
    uploader_id = (select auth.uid())
    and conversation_id is null
    and shared_to_team
    and private.has_org_role(
        organization_id,
        array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
    )
)
with check (
    uploader_id = (select auth.uid())
    and conversation_id is null
    and shared_to_team
    and private.has_org_role(
        organization_id,
        array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
    )
);

-- Storage object policies mirror the chat/shared-file row policies.
drop policy if exists chat_attachments_insert_member on storage.objects;
create policy chat_attachments_insert_member
on storage.objects
for insert to authenticated
with check (
    bucket_id = 'chat-attachments'
    and (storage.foldername(name))[3] = (select auth.uid())::text
    and (
        (
            (storage.foldername(name))[2] = 'library'
            and exists (
                select 1
                from public.organization_members as membership
                where membership.organization_id::text = (storage.foldername(objects.name))[1]
                  and membership.user_id = (select auth.uid())
                  and private.has_org_role(
                      membership.organization_id,
                      array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
                  )
            )
        )
        or exists (
            select 1
            from public.chat_conversations as conversation
            join public.chat_conversation_members as member
              on member.conversation_id = conversation.id
             and member.organization_id = conversation.organization_id
            where conversation.id::text = (storage.foldername(objects.name))[2]
              and conversation.organization_id::text = (storage.foldername(objects.name))[1]
              and member.user_id = (select auth.uid())
              and private.has_org_role(
                  conversation.organization_id,
                  array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
              )
        )
    )
);

drop policy if exists chat_attachments_delete_own on storage.objects;
create policy chat_attachments_delete_own
on storage.objects
for delete to authenticated
using (
    bucket_id = 'chat-attachments'
    and exists (
        select 1
        from public.chat_shared_files as file
        where file.storage_path = objects.name
          and file.uploader_id = (select auth.uid())
          and private.has_org_role(
              file.organization_id,
              array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
          )
    )
);

drop policy if exists chat_attachments_delete_own_library on storage.objects;
create policy chat_attachments_delete_own_library
on storage.objects
for delete to authenticated
using (
    bucket_id = 'chat-attachments'
    and (storage.foldername(name))[2] = 'library'
    and (storage.foldername(name))[3] = (select auth.uid())::text
    and exists (
        select 1
        from public.organization_members as membership
        where membership.organization_id::text = (storage.foldername(objects.name))[1]
          and membership.user_id = (select auth.uid())
          and private.has_org_role(
              membership.organization_id,
              array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
          )
    )
);

-- Guests can view assignments but cannot submit availability/attendance responses.
drop policy if exists service_plan_assignments_respond_self on public.service_plan_assignments;
create policy service_plan_assignments_respond_self
on public.service_plan_assignments
for update to authenticated
using (
    exists (
        select 1
        from public.organization_members as om
        join public.service_plans as sp
          on sp.id = service_plan_assignments.service_plan_id
         and sp.organization_id = service_plan_assignments.organization_id
        where om.id = service_plan_assignments.member_id
          and om.organization_id = service_plan_assignments.organization_id
          and om.user_id = (select auth.uid())
          and sp.status in ('draft', 'published')
          and private.has_org_role(
              service_plan_assignments.organization_id,
              array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
          )
    )
)
with check (
    exists (
        select 1
        from public.organization_members as om
        join public.service_plans as sp
          on sp.id = service_plan_assignments.service_plan_id
         and sp.organization_id = service_plan_assignments.organization_id
        where om.id = service_plan_assignments.member_id
          and om.organization_id = service_plan_assignments.organization_id
          and om.user_id = (select auth.uid())
          and sp.status in ('draft', 'published')
          and private.has_org_role(
              service_plan_assignments.organization_id,
              array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
          )
    )
    and response_status in ('confirmed', 'declined')
    and responded_at is not null
);

drop policy if exists rehearsal_assignments_respond_self on public.rehearsal_assignments;
create policy rehearsal_assignments_respond_self
on public.rehearsal_assignments
for update to authenticated
using (
    exists (
        select 1
        from public.organization_members as om
        join public.rehearsals as r
          on r.id = rehearsal_assignments.rehearsal_id
         and r.organization_id = rehearsal_assignments.organization_id
        where om.id = rehearsal_assignments.member_id
          and om.organization_id = rehearsal_assignments.organization_id
          and om.user_id = (select auth.uid())
          and r.status = 'scheduled'
          and private.has_org_role(
              rehearsal_assignments.organization_id,
              array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
          )
    )
)
with check (
    exists (
        select 1
        from public.organization_members as om
        join public.rehearsals as r
          on r.id = rehearsal_assignments.rehearsal_id
         and r.organization_id = rehearsal_assignments.organization_id
        where om.id = rehearsal_assignments.member_id
          and om.organization_id = rehearsal_assignments.organization_id
          and om.user_id = (select auth.uid())
          and r.status = 'scheduled'
          and private.has_org_role(
              rehearsal_assignments.organization_id,
              array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
          )
    )
    and response_status in ('available', 'unavailable')
    and responded_at is not null
);

-- Creating direct or group conversations is not available to read-only guests.
create or replace function public.create_group_chat(
    p_organization_id uuid,
    p_title text,
    p_member_user_ids uuid[]
)
returns table(conversation_id uuid)
language plpgsql
security definer
set search_path = ''
as $function$
declare
    v_current_user uuid := (select auth.uid());
    v_conversation_id uuid;
    v_participant_ids uuid[];
    v_member_count integer;
begin
    if v_current_user is null
       or not private.has_org_role(
           p_organization_id,
           array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
       ) then
        raise exception 'Only collaborative team roles can create a group conversation.'
            using errcode = '42501';
    end if;

    if char_length(btrim(coalesce(p_title, ''))) not between 2 and 80 then
        raise exception 'Enter a group name between 2 and 80 characters.'
            using errcode = '22023';
    end if;

    select array_agg(distinct participant_id)
      into v_participant_ids
      from unnest(array_append(coalesce(p_member_user_ids, array[]::uuid[]), v_current_user)) as participant_id;

    v_member_count := coalesce(cardinality(v_participant_ids), 0);
    if v_member_count < 2 or v_member_count > 50 then
        raise exception 'A group must contain you and between 1 and 49 other members.'
            using errcode = '22023';
    end if;

    if exists (
        select 1
          from unnest(v_participant_ids) as participant(user_id)
         where not exists (
             select 1 from public.organization_members as member
              where member.organization_id = p_organization_id
                and member.user_id = participant.user_id
         )
    ) then
        raise exception 'Every group member must belong to this organization.'
            using errcode = '42501';
    end if;

    insert into public.chat_conversations (
        organization_id, conversation_type, title, created_by
    ) values (
        p_organization_id, 'group', btrim(p_title), v_current_user
    ) returning id into v_conversation_id;

    insert into public.chat_conversation_members (
        organization_id, conversation_id, user_id, member_role
    )
    select
        p_organization_id,
        v_conversation_id,
        participant.user_id,
        case when participant.user_id = v_current_user then 'owner' else 'member' end
    from unnest(v_participant_ids) as participant(user_id);

    return query select v_conversation_id;
end;
$function$;

create or replace function public.get_or_create_direct_chat(
    p_organization_id uuid,
    p_other_user_id uuid
)
returns table(conversation_id uuid)
language plpgsql
security definer
set search_path = ''
as $function$
declare
    v_current_user uuid := (select auth.uid());
    v_direct_key text;
    v_conversation_id uuid;
begin
    if v_current_user is null
       or p_other_user_id is null
       or p_other_user_id = v_current_user
       or not private.has_org_role(
           p_organization_id,
           array['admin', 'song_editor', 'team_member', 'worship_leader']::text[]
       )
       or not exists (
            select 1 from public.organization_members as member
             where member.organization_id = p_organization_id
               and member.user_id = p_other_user_id
       ) then
        raise exception 'Only collaborative team roles can create a direct conversation with another current member.'
            using errcode = '42501';
    end if;

    v_direct_key := least(v_current_user::text, p_other_user_id::text)
        || ':' || greatest(v_current_user::text, p_other_user_id::text);

    insert into public.chat_conversations (
        organization_id, conversation_type, direct_key, created_by
    ) values (
        p_organization_id, 'direct', v_direct_key, v_current_user
    )
    on conflict (organization_id, direct_key) where direct_key is not null
    do nothing;

    select conversation.id into v_conversation_id
      from public.chat_conversations as conversation
     where conversation.organization_id = p_organization_id
       and conversation.direct_key = v_direct_key;

    insert into public.chat_conversation_members (
        organization_id, conversation_id, user_id, member_role
    ) values
        (p_organization_id, v_conversation_id, v_current_user, 'owner'),
        (p_organization_id, v_conversation_id, p_other_user_id, 'member')
    on conflict (organization_id, conversation_id, user_id) do nothing;

    return query select v_conversation_id;
end;
$function$;

revoke all on function public.create_group_chat(uuid, text, uuid[]) from public, anon;
grant execute on function public.create_group_chat(uuid, text, uuid[]) to authenticated;
revoke all on function public.get_or_create_direct_chat(uuid, uuid) from public, anon;
grant execute on function public.get_or_create_direct_chat(uuid, uuid) to authenticated;
