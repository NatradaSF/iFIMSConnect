# iFIMSConnect



## Redis FIDS publisher

Replaces the legacy EchoClient processes for BKK, DMK, CEI, CNX, HDY and HKT.
The feature is disabled by default so deployment does not publish alongside legacy senders.
The five flight datasets are read directly from the existing Redis keys `HOPO/DS` every
5 seconds, then sent as `{ "TYPE": "DEP", "DATA": [...] }` over persistent WebSockets.
No DB read or refresh HTTP call is performed by the publisher.

### Device cache contract (schema 1)

All three applications must use the same Redis host and port:
`FIDS_REDIS_HOST`, `FIDS_REDIS_PORT` (defaults: 192.168.10.14, 6380).
They use Redis database 0 by default; no database setting is needed.
Configure `spring.data.redis.password` on each application when authentication is required.

* `BKK/DEVICES/CONFIG`: object with `schemaVersion`, `updatedAt`, `devices` array.
  Each device has `dvname`, `ip`, `gpname`, `gpno`, `gprow`, `blackStart`, `blackEnd`, `blackImage`.
  Only fidsMgr-backend writes this key, after DB commit. No session/status fields are copied.
  A 60-second reconciliation rebuilds settings from DB after Redis loss or missed publication;
  this is a manager-side DB read, not a publisher read every five seconds.
* `BKK/DEVICES/SESSION`: array of `dvname`, `sessionId`.
  Only the single WebSocketServer writes this snapshot, every 5 seconds,
  with a 30-second TTL. Normal disconnects disappear on the next flush. Server crashes
  expire; a device without a live cached session does not contribute to group offsets.


Offsets are calculated per group ordered by `gpno` then `dvname`, summing nonnegative
`gprow` for online devices. Duplicate connections for one device count once.
Devices outside a group receive offset zero. Schedules use `BACK_STA`, `BACK_END`,
`FILENAME`; blank schedules send `0000`/`0000` to clear a previous schedule. The client
handles time and overnight ranges locally. Invalid schedules are logged and skipped.
Controls are sent when changed, for new sessions, after sender reconnect, and at least
once every `fids.echo.control-resend-ms` (default 60 seconds) to recover from client resets.

### Rollout

1. Deploy fidsMgr-backend with `FIDS_DEVICES_CACHE_ENABLED=true`. Confirm config keys for all six airports.
2. Deploy the single WebSocketServer on port 8083 with `FIDS_DEVICE_SESSIONS_ENABLED=true`.
   DB ALIVE/close updates remain enabled. No server ID is required.
   Session registration uses actual device identity from DB, scoped to its airport.
3. iFIMSConnect runs on port 8081 and sends to `ws://localhost:8083/WebSocketServer` by default.
   If the applications run on different hosts, set `FIDS_WEBSOCKET_URL` to
   `ws://WEBSOCKET_HOST:8083/WebSocketServer`. Use the actual context path and `wss` if required.
4. Stop the legacy EchoClient processes for these airports, then enable `FIDS_ECHO_ENABLED=true`.
5. Verify data, group offsets, overnight schedules, client reconnect, and sender restart on screens.
   For rollback disable the new publisher before restarting legacy senders.

An empty valid array is sent so screens clear old rows. A missing key, malformed JSON or
Redis failure is logged and skipped, never converted to `[]`. Reads and sends have timeouts;
one airport runs in one worker without overlapping rounds. A slow round can exceed 5 seconds;
it is skipped while still running rather than accumulating old snapshots.

**Freshness:** publishing every 5 seconds does not rebuild flight cache. Existing ESB/FIDSDataServices
refresh remains responsible for flight data and time-derived rolloff. The airport-wide timestamp
is not a per-dataset freshness guarantee. Verify refresh during quiet periods before rollout.

**Deployment checks:** run one iFIMSConnect publisher and one WebSocketServer; there is
no Redis publisher lease or server-ID routing. WebSocketServer text buffer defaults to 8 MiB
and can be adjusted using `fids.websocket.max-text-buffer-bytes` after measuring snapshots.
The publisher sends to WebSocketServer, not directly to device IPs. Existing ALIVE/layout
DB access on WebSocketServer remains; this does not eliminate every application DB query.

**Key change:** device caches use `HOPO/DEVICES/CONFIG` and `HOPO/DEVICES/SESSION` only.
Existing keys with the previous naming are not read or deleted by this code. Fresh snapshots
are written by the manager and server after their features are enabled.

Tests use mocked DB/Redis/WebSocket boundaries and do not contact operational systems:
`DeviceConfigCacheTest` in fidsMgr-backend; `DeviceSessionCacheTest` and
`EchoServerDeviceCacheTest` in WebSocketServer; `DeviceCommandPlannerTest` and
`RedisEchoPublisherTest` in iFIMSConnect. End-to-end deployment tests are still required.
