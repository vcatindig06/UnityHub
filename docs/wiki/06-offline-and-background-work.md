# 6. Offline and background work

## Offline contract

Offline support is deliberately limited. It is not a general offline-first editor.

The app caches supported content for read-only use, including:
- Songs and ChordPro charts.
- Service plans and ordered setlists.
- User-scoped service assignments.
- Previously synchronized rehearsal schedules and invited rosters.

Supported member actions can be queued while offline:
- Confirm or decline an eligible service assignment.
- Respond Available or Can't attend to an eligible previously synchronized rehearsal invitation.

Offline mode does not grant permission to edit service plans, create assignments, manage members, or modify arbitrary records.

## Local storage

Room entities and DAOs live under `data/cache/`. The database includes cached song, service, assignment, rehearsal, and pending-response records.

Pending queue records must be scoped to the signed-in user and active organization. Do not reuse a queue item across accounts. Signing out clears user-scoped offline data and warns when unsent responses would be lost.

## Synchronization

`OfflineSyncScheduler` schedules network-constrained work. `OfflineSyncWorker` coordinates pending response submission and snapshot refresh. The expected order is important:

1. Resolve and validate the saved account/workspace scope.
2. Submit eligible queued member responses.
3. Remove queue records only after server acceptance or a confirmed no-longer-eligible outcome.
4. Refresh supported offline snapshots.
5. Record sync outcome for internal diagnostics.

Do not mark a response as synchronized merely because it was added to Room or a request was attempted.

## Conflict and eligibility handling

The server remains authoritative. A queued response may no longer be eligible because the assignment changed, the user left the organization, or the underlying record was removed/closed. Handle these outcomes explicitly and avoid retry loops for permanent authorization or eligibility failures.

Transient network failures should remain retryable under WorkManager's constraints/backoff behavior.

## User experience

The dashboard's dedicated sync status card and visible queue labels have been removed by product direction. This is a presentation change only. Do not remove the cache, queue, scheduler, worker, retry behavior, or sync triggers as part of UI cleanup.

## Testing checklist

- Online response submits and refreshes correctly.
- Offline response is retained locally and reflected appropriately.
- Reconnect submits only the active user's queue.
- Switching accounts never uploads the previous account's pending response.
- Leaving an organization invalidates ineligible queued writes safely.
- Transient failure retries; permanent authorization failure does not loop forever.
- Cached content remains read-only.
- Sign-out warns before clearing unsent responses and clears scoped local data.
