"""Fair distributed lock on a tiny ZooKeeper simulator.

Each waiter creates an ephemeral sequential znode under the lock path. The lowest sequence number holds the lock.
Every other waiter watches only the znode just before its own, so a release wakes one successor, not all of them.
If a waiter in the middle leaves, its successor is woken, looks again, and watches the next znode before it.
Single-threaded: callbacks run inside the call that causes them, so tests are deterministic.
"""

from typing import Callable, Dict, List, Optional


class SimZk:
    def __init__(self):
        self.nodes: Dict[str, Optional[str]] = {"/": None}  # path -> owning session, or None if persistent
        self._counters: Dict[str, int] = {}
        self._watches: Dict[str, List[Callable[[], None]]] = {}

    def create(self, path: str, session: Optional[str] = None, sequential: bool = False) -> str:
        parent = path.rsplit("/", 1)[0] or "/"
        if parent not in self.nodes:
            raise ValueError("parent does not exist")
        if sequential:
            n = self._counters.get(parent, 0)
            self._counters[parent] = n + 1
            path = "%s%010d" % (path, n)
        if path in self.nodes:
            raise ValueError("node already exists")
        self.nodes[path] = session
        return path

    def children(self, parent: str) -> List[str]:
        prefix = parent.rstrip("/") + "/"
        names = (p[len(prefix):] for p in self.nodes if p.startswith(prefix))
        return sorted(n for n in names if n and "/" not in n)

    def exists(self, path: str, watch: Optional[Callable[[], None]] = None) -> bool:
        if watch is not None:
            self._watches.setdefault(path, []).append(watch)
        return path in self.nodes

    def delete(self, path: str) -> None:
        if path in self.nodes:
            del self.nodes[path]
            callbacks = self._watches.pop(path, [])  # watches fire once
            for callback in callbacks:
                callback()

    def expire(self, session: str) -> None:
        for path in sorted(p for p, owner in self.nodes.items() if owner == session):
            self.delete(path)


class ZkLock:
    def __init__(self, zk: SimZk, lock_path: str, session: str):
        self.zk = zk
        self.lock_path = lock_path
        self.session = session
        self.node: Optional[str] = None
        self.held = False
        if lock_path not in zk.nodes:
            zk.create(lock_path)

    def acquire(self) -> bool:
        """Join the queue. Returns True if the lock is held at once; otherwise the lock is taken later, on a release."""
        if self.node is not None:
            raise RuntimeError("already acquiring or holding")
        self.node = self.zk.create(self.lock_path + "/l_", self.session, sequential=True)
        self._check()
        return self.held

    def release(self) -> None:
        """Leave the queue, whether waiting or holding. Safe to call twice."""
        if self.node is not None:
            node, self.node, self.held = self.node, None, False
            self.zk.delete(node)

    def _check(self) -> None:
        if self.node is None:
            return
        names = self.zk.children(self.lock_path)
        mine = self.node.rsplit("/", 1)[1]
        index = names.index(mine)
        if index == 0:
            self.held = True
            return
        predecessor = self.lock_path + "/" + names[index - 1]
        if not self.zk.exists(predecessor, watch=self._check):
            self._check()


if __name__ == "__main__":
    zk = SimZk()
    a, b = ZkLock(zk, "/lock", "s1"), ZkLock(zk, "/lock", "s2")
    print(a.acquire(), b.acquire())
    a.release()
    print(b.held)
