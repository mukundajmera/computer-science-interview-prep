# WebSockets

A WebSocket keeps one connection open so a server can push messages to clients at any time. See [THEORY.md](THEORY.md) for the protocol and scaling, [INTERVIEW-QA.md](INTERVIEW-QA.md) for practice questions, and [the scaling backplane diagram](diagrams/scaling-backplane.mmd).

## Code versions

The room code in `java/` and `python/` has one folder per version, and each compiles and runs on its own. Tests live in `java/tests/` and `python/tests/`: v1 is `ConnectionManagerTest` / `test_connection_manager.py`, v2 is `HeartbeatConnectionManagerV2Test` / `test_heartbeat_manager_v2.py`, v3 is `ResumableConnectionManagerV3Test` / `test_resumable_manager_v3.py`.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | Clients join and leave rooms, and a broadcast reads the room's member list. |
| v2 | `v2-extended` | Heartbeats. Each client has a last-seen time, a pong refreshes it, and `evict_stale` drops clients idle for the timeout from every room. |
| v3 | `v3-optimized` | Replay for reconnects. Each room numbers its messages and keeps a bounded history, so a client that reconnects with its last sequence gets what it missed, or a gap flag if the history already dropped some. |

`connect` assigns the time it is given, so a connect with an older time moves a client's last-seen time backwards. Only `heartbeat` keeps the later of two times.

## Run

```bash
cd python && python3 -m pytest tests/test_heartbeat_manager_v2.py tests/test_resumable_manager_v3.py
```
