"""Observer interface for feature flag configuration changes."""

from abc import ABC, abstractmethod
from typing import Optional

from configuration_store import FeatureFlag


class FlagObserver(ABC):
    """Listener notified whenever a subscribed feature flag changes."""

    @abstractmethod
    def on_update(
        self,
        flag_key: str,
        old_flag: Optional[FeatureFlag],
        new_flag: FeatureFlag,
    ) -> None:
        """Handle a configuration update for flag_key."""
