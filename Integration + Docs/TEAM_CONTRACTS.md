# Team contracts

## Shared identifiers
- `roomId`: numeric database ID.
- `inviteCode`: short uppercase code shared with invitees.
- `memberId`: participant record ID scoped to a room.
- `trackId`: stored track ID; `queueItemId` identifies a particular occurrence in a queue.

## Playback event contract
Topic: `/topic/rooms/{roomId}`

```json
{
  "roomId": 1,
  "trackId": 4,
  "status": "PLAYING",
  "positionSeconds": 42.5,
  "serverTimestamp": 1760000000000,
  "sequenceNumber": 12
}
```

Clients discard events with sequence numbers older than or equal to the latest applied event. The position is a server-time snapshot; playing clients advance locally and correct large drift.

## Branch ownership
- Room domain: `feature/room-management`
- Playback domain: `feature/playback-sync`
- Queue domain: `feature/queue-management`
- Browser client and integration: `feature/frontend-integration`

## PR rules
1. Pull latest `main` before starting a task.
2. Keep commits focused and explain API/schema changes in the PR.
3. Do not edit another member's owned files without coordination.
4. Run the backend and browser demo before merging.
5. Merge only through PR; after merge, each teammate runs `git switch main` and `git pull origin main`.
