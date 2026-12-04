"""Stream processing skeleton with event-time lateness and checkpoint recovery."""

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
    late: Tuple[Event, ...]  # late events seen in this run only
    late_count: int  # late events in the whole job, including runs before a restore


@dataclass(frozen=True)
class Checkpoint:
    """Everything needed to continue a job: how many records were read and the event-time state."""
    position: int
    max_event_time_ms: Optional[int]
    processed: int
    late_count: int


class StreamJobSkeleton(Generic[InputT, OutputT]):
    """Runs a tiny source->operator->sink chain."""

    def __init__(self) -> None:
        self.last_checkpoint: Optional[Checkpoint] = None

    def run(self, source: Source[InputT], operator: Operator[InputT, OutputT], sink: Sink[OutputT]) -> None:
        next_record = source.read_next()
        if next_record is None:
            return
        output = operator.process(next_record, datetime.now(timezone.utc))
        sink.write(output)

    def run_stream(self, source: Source[Event], operator: Operator, sink: Sink,
                   config: JobConfig, checkpoint_every: int = 0,
                   resume_from: Optional[Checkpoint] = None) -> StreamResult:
        """Reads events until the source is empty, in event time, with checkpoints.

        An event is late when it is older than the newest event processed so far minus
        config.allowed_lateness_ms (exactly that old is still on time). Late events skip the
        operator and the sink and are returned in the result.

        With checkpoint_every = N the job saves a Checkpoint after every N-th record it reads
        (late or not) into last_checkpoint. resume_from restarts a job from a Checkpoint: the
        source must replay from its start, and the first `position` records are skipped.
        Output written after the last checkpoint and before a failure is written again on replay.
        """
        if checkpoint_every < 0:
            raise ValueError("checkpoint_every must not be negative")
        max_event_time: Optional[int] = None
        processed = 0
        late_count = 0
        position = 0
        late: List[Event] = []
        if resume_from is not None:
            for _ in range(resume_from.position):
                if source.read_next() is None:
                    raise ValueError("source has fewer records than the checkpoint position")
            max_event_time = resume_from.max_event_time_ms
            processed = resume_from.processed
            late_count = resume_from.late_count
            position = resume_from.position
        while True:
            event = source.read_next()
            if event is None:
                break
            position += 1
            if max_event_time is not None and event.event_time_ms < max_event_time - config.allowed_lateness_ms:
                late.append(event)
                late_count += 1
            else:
                if max_event_time is None or event.event_time_ms > max_event_time:
                    max_event_time = event.event_time_ms
                event_time = _EPOCH + timedelta(milliseconds=event.event_time_ms)
                sink.write(operator.process(event.value, event_time))
                processed += 1
            if checkpoint_every > 0 and position % checkpoint_every == 0:
                self.last_checkpoint = Checkpoint(position, max_event_time, processed, late_count)
        return StreamResult(processed=processed, late=tuple(late), late_count=late_count)
