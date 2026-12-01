-- Administrators can manage shared-file metadata and storage objects
-- regardless of which collaborative member originally uploaded them.

drop policy if exists chat_shared_files_delete_own on public.chat_shared_files;
create policy chat_shared_files_delete_own
on public.chat_shared_files
for delete to authenticated
using (
    private.has_org_role(organization_id, array['admin']::text[])
    or (
        uploader_id = (select auth.uid())
        and private.has_org_role(
            organization_id,
            array['song_editor', 'team_member', 'worship_leader']::text[]
        )
    )
);

drop policy if exists chat_shared_files_update_own_library on public.chat_shared_files;
create policy chat_shared_files_update_own_library
on public.chat_shared_files
for update to authenticated
using (
    conversation_id is null
    and shared_to_team
    and (
        private.has_org_role(organization_id, array['admin']::text[])
        or (
            uploader_id = (select auth.uid())
            and private.has_org_role(
                organization_id,
                array['song_editor', 'team_member', 'worship_leader']::text[]
            )
        )
    )
)
with check (
    conversation_id is null
    and shared_to_team
    and (
        private.has_org_role(organization_id, array['admin']::text[])
        or (
            uploader_id = (select auth.uid())
            and private.has_org_role(
                organization_id,
                array['song_editor', 'team_member', 'worship_leader']::text[]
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
          and (
              private.has_org_role(file.organization_id, array['admin']::text[])
              or (
                  file.uploader_id = (select auth.uid())
                  and private.has_org_role(
                      file.organization_id,
                      array['song_editor', 'team_member', 'worship_leader']::text[]
                  )
              )
          )
    )
);
