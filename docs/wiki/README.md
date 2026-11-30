# UnityHub Developer Wiki

Welcome to the engineering handbook for **UnityHub**, a native Android application for worship-team coordination, song management, and service planning.

This wiki is maintained in the repository so documentation changes can be reviewed with the code they describe. It is written for new contributors, maintainers, testers, and administrators responsible for the backend.

## Start here

| If you want to… | Read |
|---|---|
| Understand the product and its boundaries | [Project overview](01-project-overview.md) |
| Set up Android Studio and run the app | [Development setup](02-development-setup.md) |
| Find code and understand its structure | [Architecture and codebase](03-architecture-and-codebase.md) |
| Learn what each screen and workflow does | [Feature guide](04-feature-guide.md) |
| Work with Supabase, migrations, and access rules | [Supabase data and security](05-supabase-data-and-security.md) |
| Understand cache, queues, and background sync | [Offline and background work](06-offline-and-background-work.md) |
| Build consistent Compose UI | [UI/UX and accessibility](07-ui-ux-and-accessibility.md) |
| Build APKs and publish updates | [Build, release, and updates](08-build-release-and-updates.md) |
| Validate changes before opening a PR | [Testing and quality](09-testing-and-quality.md) |
| Diagnose common setup/runtime failures | [Troubleshooting](10-troubleshooting.md) |
| Submit safe, reviewable changes | [Contributing](11-contributing.md) |
| Decode project terminology | [Glossary](12-glossary.md) |

## Source-of-truth order

When documentation and implementation disagree, use this order:

1. Current source code and active database migrations.
2. Current workflow definitions and Gradle configuration.
3. Feature-specific documentation in `docs/`.
4. This wiki and the top-level README.

Report stale documentation and update it with the code change. Do not silently treat planned work as implemented.

## Project facts at a glance

- **Platform:** Android, minimum API 26.
- **Language/UI:** Kotlin, Jetpack Compose, Material 3.
- **Backend:** Supabase Auth, PostgreSQL, Storage, Realtime, and Edge Functions.
- **Local persistence:** Room-backed, user-scoped offline cache and response queues.
- **Background execution:** WorkManager.
- **Push delivery:** Firebase Cloud Messaging with server-side delivery.
- **Build:** Gradle Wrapper, Java 17, GitHub Actions.
- **Primary app package:** `com.unityhub.app`.

Version numbers are pinned in the Gradle version catalog and build files. Check those files before upgrading tools or dependencies.

## Documentation conventions

- **Implemented** means the current branch contains the relevant code or migration.
- **Configured** means a deployment-specific dashboard, secret, bucket, or function setting is also required.
- **Planned** means a direction or requested feature that is not yet confirmed in the current source.
- Never put credentials, access tokens, service-role keys, keystores, signing material, or personal data in docs or commits.
- Keep procedures reproducible and include validation steps.
