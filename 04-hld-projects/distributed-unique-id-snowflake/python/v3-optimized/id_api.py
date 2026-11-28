"""API boundary for Snowflake IDs: always string-serialized (v3 item 2).

PITFALLS.md #4 / FOLLOW-UPS.md #2: JavaScript numbers are IEEE-754
doubles, exact only up to 2^53 - 1 = 9007199254740991. A Snowflake ID
with a realistic timestamp exceeds that by ~2^10, so returning the raw
64-bit integer in a JSON response silently truncates it in every JS
client - and the truncated IDs collide. The boundary therefore serializes
the ID as a STRING, and refuses to hand out a raw number that would not
survive a JS round trip.
"""
import json

JS_MAX_SAFE_INTEGER = (1 << 53) - 1


class UnsafeIdSerializationError(Exception):
    """Raised when a caller asks for a raw JSON number for an ID beyond
    the JavaScript safe-integer range."""
    pass


class SnowflakeIdApi:
    """The HTTP-facing wrapper around a SnowflakeGenerator."""

    def __init__(self, generator):
        self.generator = generator

    def next_id(self) -> int:
        return self.generator.next_id()

    def next_id_string(self) -> str:
        """The ID as a decimal string: exact in every client, JS included."""
        return str(self.generator.next_id())

    def next_id_json(self) -> str:
        """A JSON envelope whose id field is a string, never a number."""
        return json.dumps({"id": self.next_id_string()})

    @staticmethod
    def parse_id(serialized: str) -> int:
        """Reads a string-serialized ID back (round trip, no loss)."""
        return int(serialized)

    @staticmethod
    def assert_js_safe(raw_id: int) -> int:
        """Guard for legacy numeric endpoints: returns the ID only when a
        JS client can represent it exactly, else raises instead of letting
        the client silently truncate it."""
        if raw_id > JS_MAX_SAFE_INTEGER:
            raise UnsafeIdSerializationError(
                f"ID {raw_id} exceeds the JS safe-integer range "
                f"({JS_MAX_SAFE_INTEGER}); serialize as a string")
        return raw_id
