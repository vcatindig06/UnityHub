-- Preserve soft-delete semantics for church contacts while allowing
-- leaders to acknowledge/deactivate those rows with UPDATE ... RETURNING.
-- Ordinary members continue to see only active contacts within their audience.
drop policy if exists church_contacts_member_read on public.church_contacts;

create policy church_contacts_member_read on public.church_contacts
for select to authenticated
using (
    exists (
        select 1
        from public.organization_members m
        where m.organization_id = church_contacts.organization_id
          and m.user_id = (select auth.uid())
          and (
              (
                  church_contacts.is_active
                  and (
                      church_contacts.visibility = 'members'
                      or m.role in ('admin', 'worship_leader')
                  )
              )
              or (
                  not church_contacts.is_active
                  and m.role in ('admin', 'worship_leader')
              )
          )
    )
);
