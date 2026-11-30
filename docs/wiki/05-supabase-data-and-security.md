# 5. Supabase data and security

## Backend responsibilities

UnityHub uses Supabase for:
- Authentication and user sessions.
- PostgreSQL application records.
- Row Level Security (RLS) authorization.
- Storage for private attachments and managed update artifacts.
- Realtime changes for supported features.
- Edge Functions for trusted server-side operations, including push delivery.

The Android app must use the project's publishable key. A publishable key is not a substitute for RLS. Never embed a service-role key or other server secret in a mobile binary.

## Security invariants

1. **RLS is the authorization boundary.** Hiding or disabling a button is not security.
2. **Scope every query.** Organization, user, conversation, and record relationships must be validated on the server.
3. **Minimize grants.** Grant only the table/column operations required by authenticated clients.
4. **Use trusted functions for privileged operations.** Ownership transfer and push delivery must not be reimplemented as a sequence of unrestricted client writes.
5. **Protect private storage.** Use authenticated access or short-lived signed URLs; do not publish private attachments.
6. **Validate ownership at every boundary.** A user-supplied ID is not proof of membership or ownership.
7. **Avoid sensitive push payloads.** Do not put private message content or unnecessary personal data into push previews.

## Migration workflow

Migrations live in `supabase/migrations/` and are timestamp-prefixed.

Before writing a migration:
- Inspect the current schema and all migrations touching the same tables, policies, triggers, functions, and grants.
- Confirm the intended behavior for existing rows and legacy data.
- Design RLS policies for SELECT, INSERT, UPDATE, and DELETE separately.
- Add explicit Data API grants where required.
- Restrict column-level updates when only a subset of columns should be mutable.
- Consider concurrent updates and transaction/locking requirements.
- Preserve backward compatibility for currently deployed app versions where possible.

After writing:
- Review the complete SQL diff.
- Test with at least two users in different organizations and two users in the same organization with different roles.
- Verify both allowed and denied operations.
- Deploy only when explicitly authorized and against the intended Supabase project.
- Never assume a local migration file has been deployed.

Migrations should be append-only. Correct mistakes with a follow-up migration rather than rewriting a migration that may already have been applied remotely.

## Known security-sensitive areas

- Organization ownership transfer and last-administrator safeguards.
- Membership role changes and member removal.
- Personal song favorites.
- Service and rehearsal assignment responses.
- Conversation membership, message access, read cursors, and chat attachments.
- Notification recipient and read timestamp scope.
- Shared file storage and category/ownership changes.
- Profile activity scoped to the active organization.

## Storage

Keep chat attachments and organization shared-library files conceptually separate. Confirm bucket names, MIME allowlists, maximum size, path structure, and storage object policies in source and SQL before changing them.

The update bucket is intended for public download of published update artifacts with restricted publishing credentials. Never put publishing credentials in the app.

## Incident response

If a possible cross-organization exposure or privilege escalation is found:
1. Stop the affected rollout.
2. Preserve relevant logs and the exact commit/migration identifiers.
3. Reproduce with least-privileged test accounts.
4. Fix the server-side policy/function first.
5. Add a regression test or reproducible SQL validation.
6. Review related tables, storage objects, realtime subscriptions, and notification paths.
