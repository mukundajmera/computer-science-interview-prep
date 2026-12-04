"""Stream processing skeleton with event-time lateness."""

from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
from typing import Generic, List, Optional, Protocol, Tuple, TypeVar


InputT = TypeVar("InputT")
OutputT = TypeVar("OutputT")


class Source(Protocol[InputT]):
    def read_next(self) -> Optional[InputT]:
        ...


class Operator(Protocol[InputT, OutputT]):
    def process(self, input_record: InputT, event_time: datetime) -> OutputT:
        ...


class Sink(Protocol[OutputT]):
    def write(self, record: OutputT) -> None:
        ...


@dataclass(frozen=True)
class JobConfig:
    job_name: str
    checkpoint_interval_ms: int
    allowed_lateness_ms: int


_EPOCH = datetime(1970, 1, 1, tzinfo=timezone.utc)


@dataclass(frozen=True)
class Event(Generic[InputT]):
    """A record with the time it happened (milliseconds since the epoch)."""
    value: InputT
    event_time_ms: int


@dataclass(frozen=True)
class StreamResult(Generic[InputT]):
    processed: int
    late: Tuple[Event, ...]


class StreamJobSkeleton(Generic[InputT, OutputT]):
    """Runs a tiny source->operator->sink chain."""

    def run(self, source: Source[InputT], operator: Operator[InputT, OutputT], sink: Sink[OutputT]) -> None:
        next_record = source.read_next()
        if next_record is None:
            return
        output = operator.process(next_record, datetime.now(timezone.utc))
        sink.write(output)

    def run_stream(self, source: Source[Event], operator: Operator, sink: Sink,
                   config: JobConfig) -> StreamResult:
        """Reads events until the source is empty, in event time.

        An event is late when it is older than the newest event processed so far minus
        config.allowed_lateness_ms (exactly that old is still on time). Late events skip the
        operator and the sink and are returned in the result.
        """
        max_event_time: Optional[int] = None
        processed = 0
        late: List[Event] = []
        while True:
            event = source.read_next()
            if event is None:
                break
            if max_event_time is not None and event.event_time_ms < max_event_time - config.allowed_lateness_ms:
                late.append(event)
                continue
            if max_event_time is None or event.event_time_ms > max_event_time:
                max_event_time = event.event_time_ms
            event_time = _EPOCH + timedelta(milliseconds=event.event_time_ms)
            sink.write(operator.process(event.value, event_time))
            processed += 1
        return StreamResult(processed=processed, late=tuple(late))
