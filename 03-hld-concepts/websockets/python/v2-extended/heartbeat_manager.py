"""Connection manager with heartbeats: clients that stop answering pings are evicted.

Time is passed in by the caller (any integer clock, for example seconds), so the code is deterministic.
A client is stale when now - last_seen >= timeout.
"""

from typing import Dict, List


class HeartbeatConnectionManager:
    def __init__(self, timeout: int):
        if timeout <= 0:
            raise ValueError("timeout must be positive")
        self.timeout = timeout
        self._rooms: Dict[str, List[str]] = {}
        self._last_seen: Dict[str, int] = {}

    def connect(self, room: str, client_id: str, now: int) -> None:
        clients = self._rooms.setdefault(room, [])
        if client_id not in clients:
            clients.append(client_id)
        self._last_seen[client_id] = now

    def heartbeat(self, client_id: str, now: int) -> bool:
        """Record a pong. Returns False for a client that is not connected."""
        if client_id not in self._last_seen:
            return False
        self._last_seen[client_id] = max(self._last_seen[client_id], now)
        return True

    def disconnect(self, room: str, client_id: str) -> None:
        clients = self._rooms.get(room)
        if clients and client_id in clients:
            clients.remove(client_id)
            if not clients:
                del self._rooms[room]
        if not any(client_id in members for members in self._rooms.values()):
            self._last_seen.pop(client_id, None)

    def broadcast_targets(self, room: str) -> List[str]:
        return list(self._rooms.get(room, []))

    def evict_stale(self, now: int) -> List[str]:
        """Remove every client idle for at least `timeout` from all rooms. Returns their ids, sorted."""
        stale = sorted(c for c, seen in self._last_seen.items() if now - seen >= self.timeout)
        for client_id in stale:
            for room in list(self._rooms):
                self.disconnect(room, client_id)
            self._last_seen.pop(client_id, None)
        return stale

    def connected_count(self) -> int:
        return len(self._last_seen)


if __name__ == "__main__":
    manager = HeartbeatConnectionManager(timeout=30)
    manager.connect("chat-1", "u1", now=0)
    manager.connect("chat-1", "u2", now=0)
    manager.heartbeat("u1", now=20)
    print(manager.evict_stale(now=35))
    print(manager.broadcast_targets("chat-1"))
