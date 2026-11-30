# 11. Contributing

## Before changing code

1. Read the relevant feature documentation and this wiki.
2. Inspect the current implementation and recent commits.
3. Confirm the active branch and working tree.
4. Identify the smallest safe change that meets the requirement.
5. Check whether a migration, permission change, or cache schema change is involved.

## Branch and pull request workflow

- Work on a focused feature/fix branch.
- Do not commit directly to `main` unless the repository owner explicitly requests it.
- Keep PRs narrow enough to review.
- Describe user-visible behavior, implementation details, and security implications.
- Link relevant issues and screenshots where useful.
- Do not merge a PR without explicit authorization from the repository owner.

## UI changes

- Reuse the shared Compose component library.
- Preserve the existing brand palette and theme support.
- Do not remove functionality while simplifying layouts.
- Keep navigation/back behavior stable.
- Check loading, empty, error, disabled, and success states.
- Update `docs/UI_UX_COMPONENT_INVENTORY.md` when component usage or screen coverage changes.

## Database changes

- Add a new timestamped migration; do not rewrite deployed migrations.
- Review RLS and grants for every affected table and operation.
- Preserve organization/user scope.
- Include data backfill and rollback considerations.
- Test with multiple roles and organizations.
- Deploy only when explicitly requested.

## Dependency changes

- Avoid dynamic versions.
- Review Android/Kotlin/Compose/Supabase compatibility as a set.
- Keep version catalog entries consistent.
- Document material toolchain changes and test clean builds.

## Commit quality

Prefer imperative, specific commit messages, for example:
- `docs: add developer wiki`
- `fix: preserve song chart preview state`
- `feat: add rehearsal reminder controls`

Do not include generated APKs, build directories, local properties, signing files, or secrets.

## Pull request checklist

- [ ] Requirement and scope are clear.
- [ ] No unrelated UI or architecture rewrites.
- [ ] Existing feature behavior is preserved.
- [ ] Authorization and organization scoping are correct.
- [ ] Tests and debug build were run.
- [ ] Documentation and migration notes are updated.
- [ ] No credentials or private user data are included.
