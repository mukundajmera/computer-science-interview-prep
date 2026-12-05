"""Configuration znode watcher that re-arms its one-shot watch and never reports a version twice.

ZooKeeper watches fire once. A watcher that re-reads the node while it re-arms the watch cannot miss a change
that lands between the trigger and the next read. A deleted node reports (None, -1), and the watch stays on
the path so a re-created node is noticed. Each callback carries the node version, so duplicates are dropped.
Single-threaded: callbacks run inside the call that causes them, so tests are deterministic.
"""

from typing import Callable, Dict, List, Optional, Tuple


class SimZk:
    def __init__(self):
        self.nodes: Dict[str, Tuple[str, int, Optional[str]]] = {}  # path -> (data, version, owning session)
        self._watches: Dict[str, List[Callable[[], None]]] = {}

    def create(self, path: str, data: str = "", session: Optional[str] = None) -> None:
        if path in self.nodes:
            raise ValueError("node already exists")
        self.nodes[path] = (data, 0, session)
        self._fire(path)

    def get(self, path: str, watch: Optional[Callable[[], None]] = None) -> Optional[Tuple[str, int]]:
        if watch is not None:
            self._watches.setdefault(path, []).append(watch)
        node = self.nodes.get(path)
        return None if node is None else (node[0], node[1])

    def set(self, path: str, data: str) -> int:
        if path not in self.nodes:
            raise ValueError("node does not exist")
        _, version, session = self.nodes[path]
        self.nodes[path] = (data, version + 1, session)
        self._fire(path)
        return version + 1

    def delete(self, path: str) -> None:
        if path in self.nodes:
            del self.nodes[path]
            self._fire(path)

    def expire(self, session: str) -> None:
        for path in sorted(p for p, node in self.nodes.items() if node[2] == session):
            self.delete(path)

    def _fire(self, path: str) -> None:
        for callback in self._watches.pop(path, []):  # watches fire once
            callback()


class ConfigWatcher:
    def __init__(self, zk: SimZk, path: str, on_change: Callable[[Optional[str], int], None]):
        self.zk = zk
        self.path = path
        self.on_change = on_change
        self.running = False
        self.last: Optional[Tuple[Optional[str], int]] = None

    def start(self) -> None:
        if self.running:
            raise RuntimeError("already started")
        self.running = True
        self.refresh()

    def stop(self) -> None:
        """Stop reporting and forget the last reported value, so a later start() reports the current state."""
        self.running = False
        self.last = None

    def refresh(self) -> None:
        """Read the node, re-arm the watch, and report the value unless this version was already reported."""
        if not self.running:
            return
        found = self.zk.get(self.path, watch=self.refresh)
        value = (None, -1) if found is None else found
        if self.last is None or self.last[1] != value[1]:
            self.last = value
            self.on_change(value[0], value[1])


if __name__ == "__main__":
    zk = SimZk()
    zk.create("/config", "a")
    ConfigWatcher(zk, "/config", lambda data, version: print(data, version)).start()
    zk.set("/config", "b")
    zk.delete("/config")
