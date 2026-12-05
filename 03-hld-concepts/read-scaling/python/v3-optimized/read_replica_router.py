import time
from typing import List, Dict, Optional

class Replica:
    def __init__(self, replica_id: str):
        self.id = replica_id
        self.healthy: bool = True
        self.lag_ms: int = 0
        self.replayed_up_to: int = 0  # v3: replication position this replica has applied

class ReadReplicaRouter:
    STRATEGIES = ("round_robin", "least_lag")

    def __init__(self, primary: str, replica_ids: List[str], max_lag_ms: int, strategy: str = "round_robin"):
        if strategy not in self.STRATEGIES:
            raise ValueError("unknown strategy: %r" % (strategy,))
        self.primary = primary
        self.replicas = [Replica(rid) for rid in replica_ids]
        self.max_lag_ms = max_lag_ms
        self.strategy = strategy
        self.user_last_write: Dict[str, int] = {}
        self.user_write_token: Dict[str, int] = {}
        self.token_counter = 0
        self.rr_index = 0
        self.mock_time_ms: Optional[int] = None

    def _now(self) -> int:
        if self.mock_time_ms is not None:
            return self.mock_time_ms
        return int(time.time() * 1000)

    def set_mock_time(self, mock_time_ms: int) -> None:
        self.mock_time_ms = mock_time_ms

    def route_write(self, user_id: str) -> str:
        self.user_last_write[user_id] = self._now()
        self.token_counter += 1
        self.user_write_token[user_id] = self.token_counter
        return self.primary

    def write_token(self, user_id: str) -> int:
        return self.user_write_token.get(user_id, 0)

    def route_read(self, user_id: str) -> str:
        now = self._now()
        last_write = self.user_last_write.get(user_id)

        eligible: List[Replica] = []
        for r in self.replicas:
            if not r.healthy:
                continue
            if r.lag_ms > self.max_lag_ms:
                continue

            # Read-your-own-writes check
            if last_write is not None:
                elapsed = now - last_write
                if r.lag_ms >= elapsed:
                    continue

            # v3: token check - the replica must have replayed the user's last write.
            if r.replayed_up_to < self.write_token(user_id):
                continue

            eligible.append(r)

        if not eligible:
            return self.primary

        if self.strategy == "least_lag":
            # v2: pick the eligible replica with the smallest lag; ties keep list order.
            selected = eligible[0]
            for r in eligible[1:]:
                if r.lag_ms < selected.lag_ms:
                    selected = r
            return selected.id

        selected = eligible[self.rr_index % len(eligible)].id
        self.rr_index += 1
        return selected

    def update_replica_health(self, replica_id: str, healthy: bool) -> None:
        for r in self.replicas:
            if r.id == replica_id:
                r.healthy = healthy
                break

    def update_replica_lag(self, replica_id: str, lag_ms: int) -> None:
        for r in self.replicas:
            if r.id == replica_id:
                r.lag_ms = lag_ms
                break

    def update_replay_position(self, replica_id: str, position: int) -> None:
        for r in self.replicas:
            if r.id == replica_id:
                r.replayed_up_to = position
                break
