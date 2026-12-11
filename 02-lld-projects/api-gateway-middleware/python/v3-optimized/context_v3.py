"""Framework-agnostic request, response, and unified HTTP context models."""

from typing import Any, Dict, Optional


class RequestContext:
    """Encapsulates an incoming HTTP request flowing through the pipeline.

    Headers and query parameters are copied on construction so filters can
    enrich request metadata without mutating caller-owned dictionaries.

    Time Complexity: O(H + Q) to construct where H is header count and Q is
        query parameter count; O(1) average for header/query lookups.
    Space Complexity: O(H + Q).
    """

    def __init__(
        self,
        path: str,
        method: str = "GET",
        headers: Optional[Dict[str, str]] = None,
        query_params: Optional[Dict[str, str]] = None,
        body: str = "",
    ) -> None:
        if not method or not method.strip():
            raise ValueError("HTTP method must not be empty")
        if not path or not path.strip():
            raise ValueError("Request path must not be empty")
        self.method: str = method.upper()
        self.path: str = path
        self._headers: Dict[str, str] = dict(headers) if headers else {}
        self._query_params: Dict[str, str] = dict(query_params) if query_params else {}
        self.body: str = body if body is not None else ""

    def get_header(self, name: str) -> Optional[str]:
        return self._headers.get(name)

    def set_header(self, name: str, value: str) -> None:
        if name is None:
            raise ValueError("Header name must not be None")
        self._headers[name] = value

    @property
    def headers(self) -> Dict[str, str]:
        return dict(self._headers)

    def get_query_param(self, name: str) -> Optional[str]:
        return self._query_params.get(name)

    @property
    def query_params(self) -> Dict[str, str]:
        return dict(self._query_params)


class ResponseContext:
    """Encapsulates an outgoing HTTP response produced by a handler or filter.

    Time Complexity: O(1) average for header reads and writes.
    Space Complexity: O(H) where H is the number of response headers.
    """

    def __init__(
        self,
        status_code: int = 200,
        headers: Optional[Dict[str, str]] = None,
        body: str = "",
    ) -> None:
        self.status_code: int = status_code
        self._headers: Dict[str, str] = dict(headers) if headers else {}
        self.body: str = body if body is not None else ""

    def get_header(self, name: str) -> Optional[str]:
        return self._headers.get(name)

    def set_header(self, name: str, value: str) -> None:
        if name is None:
            raise ValueError("Header name must not be None")
        self._headers[name] = value

    @property
    def headers(self) -> Dict[str, str]:
        return dict(self._headers)


class HttpContext:
    """Unified per-request wrapper bundling RequestContext and ResponseContext.

    Also carries an extensible attribute dictionary so filters can pass
    per-request metadata without polluting transport headers.

    Time Complexity: O(1) average for attribute access.
    Space Complexity: O(A) where A is the number of stored attributes.
    """

    def __init__(self, request: RequestContext) -> None:
        if request is None:
            raise ValueError("RequestContext must not be None")
        self.request: RequestContext = request
        self.response: ResponseContext = ResponseContext()
        self._attributes: Dict[str, Any] = {}

    def get_attribute(self, key: str) -> Any:
        return self._attributes.get(key)

    def set_attribute(self, key: str, value: Any) -> None:
        if key is None:
            raise ValueError("Attribute key must not be None")
        self._attributes[key] = value

    @property
    def attributes(self) -> Dict[str, Any]:
        return dict(self._attributes)
