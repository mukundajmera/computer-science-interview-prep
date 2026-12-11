"""Core Chain of Responsibility abstractions: Filter, BackendHandler, FilterChain."""

from abc import ABC, abstractmethod
from typing import Callable, List, Optional, Sequence, Union

from context_v3 import HttpContext


class Filter(ABC):
    """Middleware filter contract in the Chain of Responsibility pipeline.

    Implementations run pre-processing before calling ``chain.do_filter(context)``
    and post-processing after it returns. Returning without calling
    ``chain.do_filter(context)`` short-circuits all remaining filters and the
    target backend handler.
    """

    @abstractmethod
    def do_filter(self, context: HttpContext, chain: "FilterChain") -> None:
        """Intercept a request/response pair in the middleware pipeline."""


class BackendHandler(ABC):
    """Target endpoint handler invoked at the end of a FilterChain."""

    @abstractmethod
    def execute(self, context: HttpContext) -> None:
        """Execute backend logic and populate ``context.response``."""


HandlerLike = Union[BackendHandler, Callable[[HttpContext], None]]


class FilterChain:
    """Stateful per-request Chain of Responsibility engine.

    Each filter invokes ``chain.do_filter(context)`` recursively, so
    pre-processing runs in forward order (0..F-1) and post-processing runs in
    reverse order (F-1..0) as the call stack unwinds. A fresh chain is created
    per request so the index cursor is never shared across threads.

    Time Complexity: O(F) dispatch overhead for F filters.
    Space Complexity: O(F) call-stack frames and filter snapshot.
    """

    def __init__(
        self,
        filters: Optional[Sequence[Filter]],
        target: HandlerLike,
    ) -> None:
        if target is None:
            raise ValueError("BackendHandler target must not be None")
        self._filters: List[Filter] = list(filters) if filters else []
        self._target: HandlerLike = target
        self._index: int = 0

    def do_filter(self, context: HttpContext) -> None:
        """Advance to the next filter, or execute the target handler."""
        if context is None:
            raise ValueError("HttpContext must not be None")
        if self._index < len(self._filters):
            current = self._filters[self._index]
            self._index += 1
            current.do_filter(context, self)
        else:
            if isinstance(self._target, BackendHandler):
                self._target.execute(context)
            else:
                self._target(context)
