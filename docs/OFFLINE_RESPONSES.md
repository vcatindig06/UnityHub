# Offline member responses

UnityHub supports two narrowly scoped offline-first member actions: confirming or declining an assigned service role, and marking availability for an invited rehearsal. These are member responses only; they do not grant offline editing or administration access.

## Service assignment responses

1. The Home dashboard displays upcoming assignments from Supabase or the user's last saved offline snapshot.
2. When a member chooses **Confirm** or **Can't serve** while offline, UnityHub stores that response in the local Room database. A decline may include an explanation of up to 300 characters.
3. The assignment card shows **Saved · waiting to sync**. This is a local save, not a server-confirmed response.
4. WorkManager submits queued service responses before downloading fresh offline snapshots.
5. The queue entry is removed after Supabase confirms the update. A leader can then see the response and any decline note.

## Rehearsal availability

1. Rehearsal schedules and invited rosters are saved in the signed-in user's organization-scoped Room cache when they are loaded online or refreshed by background sync.
2. An invited member can open the last synced rehearsal details and choose **Available** or **Can't attend** when there is no validated internet connection.
3. UnityHub stores the choice locally and overlays it on the cached roster. The member sees **Saved on this device · waiting to sync**; other members and leaders do not see it until Supabase accepts it.
4. WorkManager submits the response when a network connection is available, before refreshing rehearsal snapshots. Choosing another response before sync replaces the earlier queued choice for that invitation.
5. If the invitation was deleted, the member no longer belongs to the organization, or the rehearsal was completed/cancelled before sync, the existing database policy rejects the update. UnityHub discards that stale queue entry and reports that a saved response could not be sent.

Offline rehearsal availability is limited to invitations and rehearsal details that were previously synced to this device. A response note is not collected in this offline flow. Scheduling, editing, cancelling, completing, inviting members, changing the roster, and recording attendance remain online-only.

## Authorization and data scope

Every queued response stores its owner user ID, organization ID, assignment ID, member-membership ID, response value, and queue timestamp. Rehearsal responses also store the rehearsal ID.

Before an upload, the worker confirms that the active Supabase account is the queue owner, that the active membership is still in the requested organization, and that the stored membership ID matches the live membership. The rehearsal update is filtered by assignment ID, rehearsal ID, organization ID, and membership ID.

Supabase Row Level Security remains the authorization boundary. Its rehearsal self-response policy requires the assignment to belong to the authenticated member in the same organization, the rehearsal to remain scheduled, and the new response to be Available or Can't attend. Local queue contents and hidden UI controls do not grant permission to update another member's response. A zero-row update is treated as stale and is discarded, not retried indefinitely.

## Local database and sign-out

Room database version 6 adds user-scoped rehearsal and invitation snapshots plus a separate pending rehearsal availability queue. The migration is additive and preserves all existing cached songs, services, assignments, and pending service responses.

Signing out clears the current user's queued service and rehearsal responses, cached rehearsal details and rosters, and the existing offline copies. Another account on the same device cannot submit the previous user's queue.

## Sync behavior and limitations

WorkManager requires a validated network connection and retries temporary upload or download failures. The worker submits queued service and rehearsal responses before refreshing songs, service plans, setlists, assignments, rehearsals, and rehearsal rosters.

Offline response status is local until the server accepts it. If access or the underlying assignment changes before synchronization, UnityHub discards the stale response rather than replaying it later. Offline song editing, service-plan editing, assignment creation/removal, rehearsal management, attendance recording, member administration, and other writes are not enabled.


## Community church read-only snapshot

The My Church screen keeps a local snapshot of the church profile, active service schedules, and published announcements after a successful online load. The snapshot is scoped to both the authenticated user ID and organization ID, and is accepted for offline display for up to seven days. A snapshot older than that, with a missing timestamp, implausible future timestamp, mismatched account, or mismatched organization is rejected.

When a valid snapshot is available, the screen can render it immediately while attempting a fresh Supabase read. If refresh fails, the screen keeps the saved content visible and labels it as an offline copy with its last-updated time. A successful refresh replaces the snapshot and clears the offline-copy state.

This first Community cache deliberately excludes leave requests, member availability blocks, and RSVP notes because those can contain sensitive personal information. Offline editing, event RSVP submission, church-profile changes, and administrative actions remain online-only; cached data is never treated as authorization to write.


## Community events read-only snapshot and RSVP recovery

The Events screen stores a read-only snapshot of events that are both **Published** and **organization-wide**. The snapshot is scoped to the signed-in user and organization, expires after seven days, and is labeled with its last successful refresh time. It can be displayed immediately while the screen attempts to refresh from Supabase.

The cache deliberately excludes drafts, leader-only/restricted-audience events, cancelled or archived events, and all RSVP rows. This prevents a previously authorized leader-only event or draft from being exposed later through a member's offline cache. Event creation, publication, cancellation, archive actions, and RSVP changes remain online-only.

An RSVP selection is reflected in the UI only after Supabase confirms the write. If the write request fails or its response is interrupted, the app re-reads the signed-in user's RSVP rows for that organization and checks whether the requested response actually reached the server. If confirmed, the UI displays a success state; otherwise, the previous selection remains and the user receives a retryable error. No RSVP is queued or replayed offline, and RSVP notes are never stored in the events snapshot.


## Community availability privacy-safe offline view

The My Availability screen stores a seven-day, user-, organization-, and month-scoped snapshot of the signed-in member's own availability blocks. The cache filters every record by the authenticated user ID before saving, including blocks marked private. It never caches other members' availability, member names, leave requests, leave reasons, handoff notes, or reviewer notes.

When the network is unavailable, the screen can show the user's own saved availability with an explicit offline-copy timestamp. It explains that team availability and leave requests require a connection. Creating/removing availability, submitting/reviewing leave, and viewing other members' schedules remain online-only. A cached record is display-only and never grants permission to write.
