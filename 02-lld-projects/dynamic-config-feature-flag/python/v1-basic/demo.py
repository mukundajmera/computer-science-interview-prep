"""Runnable demonstration exercising dynamic-config-feature-flag v1-basic."""

from typing import Optional

from configuration_store import FeatureFlag
from evaluation_context import EvaluationContext
from evaluation_strategy import (
    AllowlistStrategy,
    BooleanStrategy,
    PercentageRolloutStrategy,
    RuleBasedStrategy,
)
from feature_flag_manager import FeatureFlagManager
from flag_observer import FlagObserver
from rule_engine import (
    LogicalCondition,
    NumericCondition,
    NumericOperator,
    StringCondition,
    StringOperator,
)


class _ConsoleObserver(FlagObserver):
    def on_update(
        self,
        flag_key: str,
        old_flag: Optional[FeatureFlag],
        new_flag: FeatureFlag,
    ) -> None:
        print(
            "[Observer] {} updated to v{} ({}) at {}".format(
                flag_key,
                new_flag.version,
                new_flag.strategy,
                new_flag.updated_at_millis,
            )
        )


def main() -> None:
    FeatureFlagManager.reset_instance()
    # 2026-01-15T10:00:00Z in epoch milliseconds
    manager = FeatureFlagManager.get_instance(clock=lambda: 1768471200000)

    print("=== Dynamic Config & Feature Flag Service (v1-basic) ===")

    # 1. Boolean flag
    manager.update_flag("maintenance-banner", BooleanStrategy(True))
    alice = EvaluationContext(
        "alice@example.com",
        {"country": "US", "appVersion": 2.5, "plan": "pro"},
    )
    print(
        "[Boolean] maintenance-banner -> {}".format(
            manager.evaluate("maintenance-banner", alice, False)
        )
    )

    # 2. Allowlist flag
    manager.update_flag(
        "beta-dashboard", AllowlistStrategy(["user-42", "alice@example.com"])
    )
    print(
        "[Allowlist] beta-dashboard (alice) -> {}".format(
            manager.evaluate("beta-dashboard", alice, False)
        )
    )
    print(
        "[Allowlist] beta-dashboard (bob) -> {}".format(
            manager.evaluate("beta-dashboard", EvaluationContext("bob"), False)
        )
    )

    # 3. Deterministic percentage rollout (SHA-256)
    manager.update_flag("dark-mode", PercentageRolloutStrategy("dark-mode", 30))
    alice_bucket = PercentageRolloutStrategy.compute_bucket("dark-mode", "alice@example.com")
    print(
        "[Percentage] dark-mode (alice, bucket={}, 30%) -> {}".format(
            alice_bucket,
            manager.evaluate("dark-mode", alice, False),
        )
    )

    # 4. Rule-based flag: (country == US AND appVersion >= 2.0) AND NOT(plan == free)
    rule = LogicalCondition.and_all(
        StringCondition("country", StringOperator.EQUALS, "US"),
        NumericCondition("appVersion", NumericOperator.GREATER_THAN_OR_EQUAL, 2.0),
        LogicalCondition.negate(StringCondition("plan", StringOperator.EQUALS, "free")),
    )
    manager.update_flag("ai-assistant", RuleBasedStrategy(rule))
    print(
        "[Rule] ai-assistant (alice) -> {}".format(
            manager.evaluate("ai-assistant", alice, False)
        )
    )

    # 5. Dynamic update + observer notification
    manager.subscribe("maintenance-banner", _ConsoleObserver())
    manager.update_flag("maintenance-banner", BooleanStrategy(False))
    print(
        "[Boolean after update] maintenance-banner -> {}".format(
            manager.evaluate("maintenance-banner", alice, True)
        )
    )

    # 6. Unknown flag fallback
    print(
        "[Fallback] nonexistent-flag (default=True) -> {}".format(
            manager.evaluate("nonexistent-flag", alice, True)
        )
    )


if __name__ == "__main__":
    main()
