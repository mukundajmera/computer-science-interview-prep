"""Index with a write-ahead log (WAL), v3: durability and crash recovery.

v1 and v2 keep everything in memory, so a crash loses every row. A real
database writes each change to an append-only log BEFORE it touches the index
(THEORY.md: WAL and point-in-time recovery). This version adds that:

* every put/delete first appends one log record ``lsn|op|key|hex(value)|crc``;
* ``checkpoint()`` snapshots the state and truncates the log;
* ``recover(snapshot, log)`` rebuilds an index from the last snapshot plus the
  log, and stops at the first record that is torn (bad checksum) or out of
  sequence, because nothing after a damaged record can be trusted.

The "disk" is a plain list of strings so tests are deterministic. Keys are
ints and values are strings. Records are replayed in LSN order, so replay is
idempotent: applying the same log twice gives the same state.
"""
import bisect
import zlib
from typing import Dict, List, Optional, Tuple

PUT = "P"
DELETE = "D"


def _crc(body: str) -> str:
    return "%08x" % (zlib.crc32(body.encode("utf-8")) & 0xFFFFFFFF)


def encode_record(lsn: int, op: str, key: int, value: str) -> str:
    body = "%d|%s|%d|%s" % (lsn, op, key, value.encode("utf-8").hex())
    return body + "|" + _crc(body)


def decode_record(line: str) -> Optional[Tuple[int, str, int, str]]:
    """Return (lsn, op, key, value) or None when the record is damaged."""
    body, sep, crc = line.rpartition("|")
    if not sep or crc != _crc(body):
        return None
    parts = body.split("|")
    if len(parts) != 4 or parts[1] not in (PUT, DELETE):
        return None
    try:
        return int(parts[0]), parts[1], int(parts[2]), bytes.fromhex(parts[3]).decode("utf-8")
    except ValueError:
        return None


class WalIndex:
    def __init__(self) -> None:
        self._keys: List[int] = []
        self._data: Dict[int, str] = {}
        self.log: List[str] = []
        self.snapshot: Dict[int, str] = {}
        self.snapshot_lsn = 0
        self.last_lsn = 0

    # ---- reads ----

    def get(self, key: int) -> Optional[str]:
        return self._data.get(key)

    def range_scan(self, start_key: int, end_key: int) -> List[Tuple[int, str]]:
        lo = bisect.bisect_left(self._keys, start_key)
        hi = bisect.bisect_right(self._keys, end_key)
        return [(k, self._data[k]) for k in self._keys[lo:hi]]

    def __len__(self) -> int:
        return len(self._keys)

    # ---- writes: log first, then apply ----

    def put(self, key: int, value: str) -> int:
        return self._write(PUT, key, value)

    def delete(self, key: int) -> bool:
        if key not in self._data:
            return False
        self._write(DELETE, key, "")
        return True

    def _write(self, op: str, key: int, value: str) -> int:
        lsn = self.last_lsn + 1
        self.log.append(encode_record(lsn, op, key, value))
        self.last_lsn = lsn
        self._apply(op, key, value)
        return lsn

    def _apply(self, op: str, key: int, value: str) -> None:
        if op == PUT:
            if key not in self._data:
                bisect.insort(self._keys, key)
            self._data[key] = value
        elif key in self._data:
            del self._data[key]
            self._keys.pop(bisect.bisect_left(self._keys, key))

    # ---- checkpoint and recovery ----

    def checkpoint(self) -> int:
        """Snapshot the state, drop the log. Returns the snapshot LSN."""
        self.snapshot = dict(self._data)
        self.snapshot_lsn = self.last_lsn
        self.log = []
        return self.snapshot_lsn

    @classmethod
    def recover(cls, snapshot: Dict[int, str], snapshot_lsn: int, log: List[str]) -> "WalIndex":
        index = cls()
        for key in sorted(snapshot):
            index._apply(PUT, key, snapshot[key])
        index.snapshot = dict(snapshot)
        index.snapshot_lsn = snapshot_lsn
        index.last_lsn = snapshot_lsn
        for line in log:
            record = decode_record(line)
            if record is None:
                break
            lsn, op, key, value = record
            if lsn <= snapshot_lsn:
                continue  # already inside the snapshot
            if lsn != index.last_lsn + 1:
                break  # gap: later records cannot be trusted
            index._apply(op, key, value)
            index.last_lsn = lsn
            index.log.append(line)
        return index

    def crash_copy(self) -> Tuple[Dict[int, str], int, List[str]]:
        """What survives a crash: the snapshot, its LSN and the log."""
        return dict(self.snapshot), self.snapshot_lsn, list(self.log)
