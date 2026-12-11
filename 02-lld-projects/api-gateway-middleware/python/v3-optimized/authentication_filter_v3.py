"""Authentication middleware filter that short-circuits unauthorized requests."""

from typing import FrozenSet, Iterable

from context_v3 import HttpContext
from filter_chain_v3 import Filter, FilterChain


class AuthenticationFilter(Filter):
    """Validates an authentication token header and short-circuits with 401.

    Thread Safety: Immutable after construction; safe to share across threads.
    Time Complexity: O(1) average per request via frozenset membership check.
    Space Complexity: O(T) where T is the number of valid tokens.
    """

    DEFAULT_HEADER = "Authorization"

    def __init__(
        self,
        valid_tokens: Iterable[str],
        header_name: str = DEFAULT_HEADER,
    ) -> None:
        if valid_tokens is None:
            raise ValueError("valid_tokens must not be None")
        if not header_name or not header_name.strip():
            raise ValueError("header_name must not be empty")
        self._valid_tokens: FrozenSet[str] = frozenset(valid_tokens)
        self._header_name: str = header_name

    def do_filter(self, context: HttpContext, chain: FilterChain) -> None:
        token = context.request.get_header(self._header_name)
        if token is None or token not in self._valid_tokens:
            context.response.status_code = 401
            context.response.set_header("Content-Type", "application/json")
            context.response.body = '{"error":"Unauthorized","status":401}'
            return
        chain.do_filter(context)
