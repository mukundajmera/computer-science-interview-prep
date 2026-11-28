"""Runnable demonstration of the v1-basic Event Bus / Pub-Sub Broker."""

from typing import List

from broker import Broker
from consumer import Consumer
from message import Message
from producer import Producer


class PrintingConsumer(Consumer):
    """Demo consumer that records and prints every delivered message."""

    def __init__(self, cid: str) -> None:
        self._id = cid
        self._received: List[Message] = []

    @property
    def consumer_id(self) -> str:
        return self._id

    def consume(self, message: Message) -> None:
        self._received.append(message)
        key_text = "null" if message.key is None else message.key
        print(
            "  [{id}] partition={part} offset={off} key={key} payload={payload}".format(
                id=self._id,
                part=message.partition_id,
                off=message.offset,
                key=key_text,
                payload=message.payload,
            )
        )

    def count(self) -> int:
        return len(self._received)


def main() -> None:
    """Exercise topic management, partitioning, groups, broadcast, and backlog replay."""
    broker = Broker(clock=lambda: 1700000000000)

    broker.create_topic("orders", 4)
    broker.create_topic("audit", 2)
    print("Topics created:", broker.list_topics())

    producer = Producer("order-service", broker)

    producer.publish("orders", "order-created:1001", "order-1001")
    producer.publish("orders", "order-paid:1001", "order-1001")

    billing_a = PrintingConsumer("billing-a")
    billing_b = PrintingConsumer("billing-b")
    analytics_1 = PrintingConsumer("analytics-1")

    print("Subscribing billing group (receives retained backlog):")
    broker.subscribe("orders", billing_a, group_id="billing-group")
    broker.subscribe("orders", billing_b, group_id="billing-group")

    print("Subscribing analytics group (broadcasts retained backlog):")
    broker.subscribe("orders", analytics_1, group_id="analytics-group")

    print("Publishing live events:")
    producer.publish("orders", "order-shipped:1001", "order-1001")
    producer.publish("orders", "unkeyed-heartbeat-1", None)
    producer.publish("orders", "unkeyed-heartbeat-2", None)

    print(
        "Summary -> billing-a={a}, billing-b={b}, analytics-1={c}".format(
            a=billing_a.count(),
            b=billing_b.count(),
            c=analytics_1.count(),
        )
    )

    broker.delete_topic("audit")
    print("Remaining topics after delete:", broker.list_topics())


if __name__ == "__main__":
    main()
