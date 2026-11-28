"""Immutable evaluation context DTO for feature flag evaluation."""

from typing import Any, Dict, Mapping, Optional


class EvaluationContext:
    """Immutable container of user and request attributes used during flag evaluation.

    Time Complexity: O(1) for attribute lookups; O(k) to defensively copy k attributes.
    Space Complexity: O(k) where k is the number of attributes.
    """

    def __init__(
        self,
        user_id: Optional[str] = None,
        attributes: Optional[Mapping[str, Any]] = None,
    ) -> None:
        self._user_id: Optional[str] = user_id
        copied: Dict[str, Any] = dict(attributes) if attributes is not None else {}
        if user_id is not None and "userId" not in copied:
            copied["userId"] = user_id
        self._attributes: Dict[str, Any] = copied

    @property
    def user_id(self) -> Optional[str]:
        return self._user_id

    @property
    def attributes(self) -> Dict[str, Any]:
        return dict(self._attributes)

    def get_attribute(self, key: Optional[str]) -> Any:
        if key is None:
            return None
        return self._attributes.get(key)

    def get_string(self, key: Optional[str]) -> Optional[str]:
        value = self.get_attribute(key)
        return value if isinstance(value, str) else None

    def get_number(self, key: Optional[str]) -> Optional[float]:
        value = self.get_attribute(key)
        if isinstance(value, (int, float)) and not isinstance(value, bool):
            return float(value)
        return None

    def get_boolean(self, key: Optional[str]) -> Optional[bool]:
        value = self.get_attribute(key)
        return value if isinstance(value, bool) else None

    def has_attribute(self, key: Optional[str]) -> bool:
        return key is not None and key in self._attributes
