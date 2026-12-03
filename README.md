# Team-10_Full_Stack_end_term
# Synced Listening Rooms (PS06)

A Spring Boot + browser-audio demo for shared listening rooms. It implements the PS06 feature set: invite rooms, presence, Host/DJ/Listener/Admin roles, sequenced playback broadcasts, clock calibration, drift correction, late-join restoration, collaborative queues, skip voting, automatic advancement, host handover, per-client drift display, and browser autoplay handling.

> Demo scope: this is a hackathon prototype. It is not a commercial music service. Use only demo audio that your team owns or is licensed to use. The demo identity is a room/member ID rather than a full authentication system; do not expose it publicly without adding authentication and authorization tokens.

## Stack
- Java 17+ / Spring Boot 3.4.2
- Spring Web, WebSocket/STOMP, Spring Data JPA, Validation
- H2 by default; MySQL 8 optional
- HTML, CSS, JavaScript, browser `<audio>` API, SockJS/STOMP client

## Requirements
- JDK 17 or newer
- Maven 3.9+
- Python 3 (for serving the static frontend)
- Optional: Docker Desktop + MySQL 8

## Run on Windows (PowerShell)
Terminal 1:
```powershell
cd .\backend
mvn spring-boot:run
```
Terminal 2, from the project root:
```powershell
cd .\frontend
py -m http.server 5500
```
Open http://localhost:5500. H2 is the default database; no MySQL setup is required. Keep both terminals open. The first page load needs internet for the SockJS/STOMP browser libraries from jsDelivr.

## Optional MySQL
Start MySQL from the project root:
```powershell
docker compose up -d
```
Then in the backend terminal:
```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/listening_rooms"
$env:DB_USER="listening"
$env:DB_PASSWORD="listening123"
$env:DB_DRIVER="com.mysql.cj.jdbc.Driver"
mvn spring-boot:run
```

## Demo walkthrough
1. Create a room in browser/device A. Copy the invite code.
2. Open a second browser or device and join with the invite code. Joining users receive Listener role.
3. Host assigns DJ/Admin roles from the member list; Host can hand over ownership.
4. Host/DJ adds a licensed direct MP3/OGG URL. The browser may require a user gesture before audio starts.
5. Test Play, Pause, Seek, Next and late joining while a track is playing. New clients fetch the current playback snapshot and estimate target position from the server timestamp.
6. Test collaborative queue ordering, remove, skip votes and automatic track advancement when duration is supplied.
7. Observe each client’s clock offset and playback drift in the player status. Clients poll the server snapshot periodically and correct drift above the configured threshold.

## API
- `POST /api/rooms` `{ "roomName":"Room", "hostName":"Alex" }`
- `POST /api/rooms/{inviteCode}/join` `{ "displayName":"Sam" }`
- `GET /api/rooms/{roomId}/members`
- `POST /api/rooms/{roomId}/members/{memberId}/presence?online=true|false`
- `PUT /api/rooms/{roomId}/members/{targetId}/role?actorId={id}&role=DJ|LISTENER|ADMIN`
- `DELETE /api/rooms/{roomId}/members/{targetId}?actorId={id}`
- `POST /api/rooms/{roomId}/handover?hostId={id}&newHostId={id}`
- `GET/POST /api/rooms/{roomId}/queue`
- `DELETE /api/rooms/{roomId}/queue/{itemId}?memberId={id}`
- `PUT /api/rooms/{roomId}/queue/{itemId}/position?memberId={id}&position=0`
- `POST /api/rooms/{roomId}/queue/vote-skip?memberId={id}`
- `GET/POST /api/rooms/{roomId}/playback`
- `GET /api/time`
- STOMP endpoint `/ws`; subscribe `/topic/rooms/{roomId}`, `/topic/rooms/{roomId}/queue`, `/topic/rooms/{roomId}/members`; send playback via REST command route (server broadcasts state to `/topic/rooms/{roomId}`).

Playback command body: `{ "memberId":1, "action":"PLAY|PAUSE|SEEK|NEXT", "positionSeconds":12.5, "trackId":1 }`. Only Host/DJ can control playback or mutate the queue. Members can vote to skip; threshold is a majority of online members.

## Data model
`Room`, `Member`, `Track`, `QueueItem`, `PlaybackState`, `Vote`. H2 schema is created by JPA on startup; `database/schema.sql` is provided as a reference schema.

## Team split (4 developers)
- `feature/room-management`: rooms, invite codes, roles, presence, handover.
- `feature/playback-sync`: STOMP, playback state, sequence/timestamps, clock sync and drift correction.
- `feature/queue-management`: tracks, queue ordering, votes and advancement.
- `feature/frontend-integration`: UI, audio API, client sync display and integration testing.

Use shared contracts in `docs/TEAM_CONTRACTS.md`; merge via pull requests rather than committing directly to `main`.

## Known prototype limitations
- Member IDs are not authentication credentials. A production version needs login/JWT or session-bound identity, authorization checks on every route and WebSocket subscription, rate limiting, and abuse controls.
- Presence heartbeat is client-driven; production should expire stale sessions server-side and handle reconnects robustly.
- STOMP broker is Spring’s simple in-memory broker; multi-instance deployment needs a broker relay (e.g. RabbitMQ).
- Audio URLs are supplied by the demo team; there is no music catalog, transcoding, CDN, or rights-management system.
- Browser autoplay policies vary by browser; a user gesture may be required.
- Automatic server-side advance relies on a supplied track duration; browser `ended` also requests NEXT.
- Clock synchronization is an NTP-style midpoint estimate over several HTTP samples, not a precision time protocol.

## Troubleshooting
- `mvn` not recognized: install Maven and add its `bin` directory to PATH, then reopen PowerShell.
- `java` not recognized or version below 17: install JDK 17+ and configure JAVA_HOME/PATH.
- Frontend cannot connect: make sure backend is running on port 8080 and frontend is opened at localhost:5500.
- Audio does not start: press Play once to grant browser audio permission and use a direct, CORS-compatible audio URL.
