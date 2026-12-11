"""Identity of a cacheable request: method, path and the Vary header values."""

from typing import List, Optional, Sequence

ABSENT = "\x00absent"


class CacheKey:
    """What two requests must agree on to share a cache entry.

    Two requests share an entry only when the method, the path and every header
    named in the cache's Vary-style configuration agree. Header names are
    matched case-insensitively, so a response negotiated on ``Accept-Language``
    is not served to a client that asked for another language.

    Time Complexity: O(V) to build for V vary headers.
    Space Complexity: O(V).
    """

    __slots__ = ("_method", "_path", "_vary_values")

    def __init__(self, method: str, path: str, vary_values: Sequence[str]) -> None:
        self._method = method
        self._path = path
        self._vary_values = tuple(vary_values)

    @classmethod
    def of(
        cls,
        method: str,
        path: str,
        vary_headers: Optional[Sequence[str]],
        headers: Optional[dict],
    ) -> "CacheKey":
        values: List[str] = []
        for name in vary_headers or ():
            value = cls._header_value(headers, name)
            values.append(ABSENT if value is None else value)
        return cls(method, path, values)

    @staticmethod
    def _header_value(headers: Optional[dict], name: str) -> Optional[str]:
        if not headers or name is None:
            return None
        if name in headers:
            return headers[name]
        lowered = name.lower()
        for key, value in headers.items():
            if isinstance(key, str) and key.lower() == lowered:
                return value
        return None

    @property
    def method(self) -> str:
        return self._method

    @property
    def path(self) -> str:
        return self._path

    @property
    def vary_values(self) -> tuple:
        return self._vary_values

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, CacheKey):
            return NotImplemented
        return (
            self._method == other._method
            and self._path == other._path
            and self._vary_values == other._vary_values
        )

    def __hash__(self) -> int:
        return hash((self._method, self._path, self._vary_values))

    def __repr__(self) -> str:
        return "CacheKey({0!r}, {1!r}, {2!r})".format(
            self._method, self._path, list(self._vary_values)
        )
