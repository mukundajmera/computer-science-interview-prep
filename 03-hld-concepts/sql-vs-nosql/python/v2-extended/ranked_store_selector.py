"""Score five storage families against a workload and explain the ranking."""

from dataclasses import dataclass
from typing import List, Tuple

STORES = ("Relational", "Document", "KeyValue", "WideColumn", "Graph")

# Each need adds or subtracts points for a store. Order matches STORES.
NEEDS = (
    ("strong_transactions", (3, 1, 0, -1, 1)),
    ("join_heavy_queries", (3, 0, -2, -2, 1)),
    ("flexible_schema", (-1, 3, 1, 0, 0)),
    ("massive_scale", (-2, 2, 3, 3, -1)),
    ("graph_traversals", (0, 0, -1, -1, 3)),
    ("key_lookups_only", (0, 1, 3, 0, 0)),
    ("time_series_writes", (-1, 0, 0, 3, -1)),
)


@dataclass(frozen=True)
class Workload:
    strong_transactions: bool = False
    join_heavy_queries: bool = False
    flexible_schema: bool = False
    massive_scale: bool = False
    graph_traversals: bool = False
    key_lookups_only: bool = False
    time_series_writes: bool = False


@dataclass(frozen=True)
class Ranking:
    store: str
    score: int
    reasons: Tuple[str, ...]


def rank_stores(workload: Workload) -> List[Ranking]:
    """Best first. Ties keep the STORES order, so a workload with no needs picks Relational."""
    if workload is None:
        raise ValueError("workload must not be None")
    ranked = []
    for index, store in enumerate(STORES):
        score = 0
        reasons = []
        for need, points in NEEDS:
            if getattr(workload, need):
                score += points[index]
                reasons.append(f"{need}: {points[index]:+d}")
        ranked.append(Ranking(store, score, tuple(reasons)))
    return sorted(ranked, key=lambda r: -r.score)


def choose_store(workload: Workload) -> str:
    return rank_stores(workload)[0].store


if __name__ == "__main__":
    for r in rank_stores(Workload(massive_scale=True, key_lookups_only=True)):
        print(r.store, r.score, ", ".join(r.reasons))
