"""Connection manager with message replay, so a client that reconnects can resume.

Each room numbers its messages 1, 2, 3, ... and keeps the last `history_limit` of them, even while the room has no
clients. connect(room, client, last_seq) returns what the client missed. If the room already dropped some of those
messages, `gap` is True and the client must reload its state from elsewhere.
"""

from collections import deque
from typing import Deque, Dict, List, NamedTuple, Tuple


class Resume(NamedTuple):
    messages: List[Tuple[int, str]]
    gap: bool


class ResumableConnectionManager:
    def __init__(self, history_limit: int):
        if history_limit <= 0:
            raise ValueError("history_limit must be positive")
        self.history_limit = history_limit
        self._rooms: Dict[str, List[str]] = {}
        self._history: Dict[str, Deque[Tuple[int, str]]] = {}
        self._latest: Dict[str, int] = {}

    def publish(self, room: str, message: str) -> int:
        """Store the message and return its sequence number. Delivery targets come from broadcast_targets."""
        seq = self._latest.get(room, 0) + 1
        self._latest[room] = seq
        history = self._history.setdefault(room, deque(maxlen=self.history_limit))
        history.append((seq, message))
        return seq

    def connect(self, room: str, client_id: str, last_seq: int = 0) -> Resume:
        if last_seq < 0 or last_seq > self._latest.get(room, 0):
            raise ValueError("last_seq must be between 0 and the latest sequence of the room")
        clients = self._rooms.setdefault(room, [])
        if client_id not in clients:
            clients.append(client_id)
        history = self._history.get(room, deque())
        missed = [(seq, msg) for seq, msg in history if seq > last_seq]
        oldest_kept = history[0][0] if history else 1
        gap = last_seq < self._latest.get(room, 0) and oldest_kept > last_seq + 1
        return Resume(missed, gap)

    def disconnect(self, room: str, client_id: str) -> None:
        clients = self._rooms.get(room)
        if clients and client_id in clients:
            clients.remove(client_id)
            if not clients:
                del self._rooms[room]

    def broadcast_targets(self, room: str) -> List[str]:
        return list(self._rooms.get(room, []))


if __name__ == "__main__":
    manager = ResumableConnectionManager(history_limit=2)
    manager.connect("chat-1", "u1")
    for text in ("a", "b", "c"):
        manager.publish("chat-1", text)
    manager.disconnect("chat-1", "u1")
    print(manager.connect("chat-1", "u1", last_seq=1))
