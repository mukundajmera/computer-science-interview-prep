"""
Market Alert Engine - V2 Extended.

The intermediate step between v1 (inline synchronous dispatch, plain
cooldown) and v3 (bounded queue + worker + async sink pool):
- Typed alerts: every firing is recorded as an Alert with the rule's
  AlertType, and history is queryable per rule.
- Cooldown windows, upgraded: v1's per-rule cooldown plus an optional
  sliding rate limit (max_alerts_per_window over window_ms).
- Per-sink error isolation: a throwing sink no longer blocks the
  remaining sinks; failures are counted in RuleStats.
Dispatch is still synchronous; v3 makes ingestion and dispatch async.
"""
import threading
from typing import Dict, List, Optional
try:
    from .models import (Tick, AlertRule, Alert, AlertType, RuleStats, Sink)
except (ImportError, ValueError):
    from models import Tick, AlertRule, Alert, AlertType, RuleStats, Sink


class AlertEngine:
    def __init__(self):
        self.rules_by_symbol: Dict[str, List[AlertRule]] = {}
        self.last_alert_times: Dict[str, int] = {}
        self.alert_history: Dict[str, List[Alert]] = {}
        self.rule_stats: Dict[str, RuleStats] = {}
        self.trigger_timestamps: Dict[str, List[int]] = {}
        self._alert_counter = 0
        self.rules_lock = threading.Lock()
        self.cooldown_lock = threading.Lock()

    def add_rule(self, rule: AlertRule):
        with self.rules_lock:
            if rule.symbol not in self.rules_by_symbol:
                self.rules_by_symbol[rule.symbol] = []
            self.rules_by_symbol[rule.symbol].append(rule)

    def process_tick(self, tick: Tick):
        with self.rules_lock:
            rules = list(self.rules_by_symbol.get(tick.symbol, []))

        for rule in rules:
            if rule.condition.evaluate(tick):
                if self._acquire_dispatch_slot(rule, tick.timestamp):
                    self._record_and_dispatch(rule, tick)

    def _acquire_dispatch_slot(self, rule: AlertRule, current_time: int) -> bool:
        """Cooldown first, then the optional sliding rate-limit window."""
        cooldown_key = f"{rule.rule_id}-{rule.symbol}"
        with self.cooldown_lock:
            last_time = self.last_alert_times.get(cooldown_key)
            if last_time is not None and (current_time - last_time < rule.cooldown_ms):
                self._stats(rule).suppressed_count += 1
                return False
            if rule.max_alerts_per_window > 0:
                window = self.trigger_timestamps.setdefault(rule.rule_id, [])
                cutoff = current_time - rule.window_ms
                window[:] = [t for t in window if t >= cutoff]
                if len(window) >= rule.max_alerts_per_window:
                    self._stats(rule).suppressed_count += 1
                    return False
                window.append(current_time)
            self.last_alert_times[cooldown_key] = current_time
        return True

    def _record_and_dispatch(self, rule: AlertRule, tick: Tick):
        with self.cooldown_lock:
            self._alert_counter += 1
            alert = Alert(
                alert_id=f"{rule.rule_id}-{self._alert_counter}",
                rule_id=rule.rule_id,
                symbol=tick.symbol,
                alert_type=rule.alert_type,
                price=tick.price,
                volume=tick.volume,
                timestamp=tick.timestamp,
            )
            self.alert_history.setdefault(rule.rule_id, []).append(alert)
            stats = self._stats(rule)
            stats.trigger_count += 1
            stats.last_trigger_time = tick.timestamp
        self._dispatch_alert(rule, tick)

    def _dispatch_alert(self, rule: AlertRule, tick: Tick):
        """Each sink is isolated: one failure never blocks the others."""
        for sink in rule.sinks:
            try:
                sink.send(rule, tick)
            except Exception:
                with self.cooldown_lock:
                    self._stats(rule).sink_failures += 1

    def _stats(self, rule: AlertRule) -> RuleStats:
        stats = self.rule_stats.get(rule.rule_id)
        if stats is None:
            stats = RuleStats()
            self.rule_stats[rule.rule_id] = stats
        return stats

    # --- v2 query API -------------------------------------------------------
    def get_alert_history(self, rule_id: str) -> List[Alert]:
        with self.cooldown_lock:
            return list(self.alert_history.get(rule_id, []))

    def get_rule_stats(self, rule_id: str) -> Optional[RuleStats]:
        with self.cooldown_lock:
            stats = self.rule_stats.get(rule_id)
            if stats is None:
                return None
            return RuleStats(stats.trigger_count, stats.suppressed_count,
                             stats.sink_failures, stats.last_trigger_time)
