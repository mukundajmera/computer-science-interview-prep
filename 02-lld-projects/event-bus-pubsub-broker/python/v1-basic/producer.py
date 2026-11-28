"""Producer facade for publishing messages to a Broker."""

from typing import TYPE_CHECKING, Optional

from message import Message

if TYPE_CHECKING:
    from broker import Broker


class Producer:
    """Thin client facade that publishes messages to a Broker.

    Producers remain decoupled from consumers and consumer groups; all routing
    and delivery are mediated by the Broker.

    Time Complexity: O(1) overhead on top of Broker.publish().
    Space Complexity: O(1).
    """

    def __init__(self, producer_id: str, broker: "Broker") -> None:
        if not producer_id or not producer_id.strip():
            raise ValueError("Producer id must not be empty or blank")
        if broker is None:
            raise ValueError("Broker must not be None")
        self._producer_id = producer_id
        self._broker = broker

    @property
    def producer_id(self) -> str:
        """Producer identifier."""
        return self._producer_id

    def publish(
        self,
        topic_name: str,
        payload: str,
        key: Optional[str] = None,
    ) -> Message:
        """Publish a message with an optional routing key to topic_name."""
        return self._broker.publish(topic_name, payload, key)
