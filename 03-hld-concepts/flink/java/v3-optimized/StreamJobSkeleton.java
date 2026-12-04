package v3optimized;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Stream-job abstraction with event-time lateness and checkpoint recovery.
 */
public class StreamJobSkeleton {

    public interface Source<T> {
        T readNext();
    }

    public interface Operator<I, O> {
        O process(I input, Instant eventTime);
    }

    public interface Sink<T> {
        void write(T record);
    }

    public static final class JobConfig {
        private final String jobName;
        private final long checkpointIntervalMs;
        private final long allowedLatenessMs;

        public JobConfig(String jobName, long checkpointIntervalMs, long allowedLatenessMs) {
            this.jobName = Objects.requireNonNull(jobName, "jobName");
            this.checkpointIntervalMs = checkpointIntervalMs;
            this.allowedLatenessMs = allowedLatenessMs;
        }

        public String jobName() {
            return jobName;
        }

        public long checkpointIntervalMs() {
            return checkpointIntervalMs;
        }

        public long allowedLatenessMs() {
            return allowedLatenessMs;
        }
    }

    public static final class Event<T> {
        public final T value;
        public final long eventTimeMs;

        public Event(T value, long eventTimeMs) {
            this.value = value;
            this.eventTimeMs = eventTimeMs;
        }
    }

    public static final class StreamResult<T> {
        public final int processed;
        /** Late events seen in this run only. */
        public final List<Event<T>> late;
        /** Late events in the whole job, including runs before a restore. */
        public final int lateCount;

        public StreamResult(int processed, List<Event<T>> late, int lateCount) {
            this.processed = processed;
            this.late = late;
            this.lateCount = lateCount;
        }
    }

    /** Everything needed to continue a job: how many records were read and the event-time state. */
    public static final class Checkpoint {
        public final int position;
        public final Long maxEventTimeMs;
        public final int processed;
        public final int lateCount;

        public Checkpoint(int position, Long maxEventTimeMs, int processed, int lateCount) {
            this.position = position;
            this.maxEventTimeMs = maxEventTimeMs;
            this.processed = processed;
            this.lateCount = lateCount;
        }
    }

    private Checkpoint lastCheckpoint;

    /** The newest checkpoint saved by runStream, or null if none was taken. */
    public Checkpoint lastCheckpoint() {
        return lastCheckpoint;
    }

    public <I, O> void run(Source<I> source, Operator<I, O> operator, Sink<O> sink) {
        I next = source.readNext();
        if (next == null) {
            return;
        }
        O output = operator.process(next, Instant.now());
        sink.write(output);
    }

    /** Same as the six-argument form with no checkpoints and no restore. */
    public <I, O> StreamResult<I> runStream(Source<Event<I>> source, Operator<I, O> operator, Sink<O> sink,
                                            JobConfig config) {
        return runStream(source, operator, sink, config, 0, null);
    }

    /**
     * Reads events until the source is empty, in event time, with checkpoints. An event is late when it is
     * older than the newest event processed so far minus allowedLatenessMs (exactly that old is still on
     * time). Late events skip the operator and the sink and are returned in the result.
     *
     * With checkpointEvery = N the job saves a Checkpoint after every N-th record it reads (late or not).
     * resumeFrom restarts a job from a Checkpoint: the source must replay from its start, and the first
     * position records are skipped. Output written after the last checkpoint and before a failure is
     * written again on replay.
     */
    public <I, O> StreamResult<I> runStream(Source<Event<I>> source, Operator<I, O> operator, Sink<O> sink,
                                            JobConfig config, int checkpointEvery, Checkpoint resumeFrom) {
        if (checkpointEvery < 0) {
            throw new IllegalArgumentException("checkpointEvery must not be negative");
        }
        Long maxEventTime = null;
        int processed = 0;
        int lateCount = 0;
        int position = 0;
        List<Event<I>> late = new ArrayList<>();
        if (resumeFrom != null) {
            for (int i = 0; i < resumeFrom.position; i++) {
                if (source.readNext() == null) {
                    throw new IllegalArgumentException("source has fewer records than the checkpoint position");
                }
            }
            maxEventTime = resumeFrom.maxEventTimeMs;
            processed = resumeFrom.processed;
            lateCount = resumeFrom.lateCount;
            position = resumeFrom.position;
        }
        while (true) {
            Event<I> event = source.readNext();
            if (event == null) {
                break;
            }
            position++;
            if (maxEventTime != null && event.eventTimeMs < maxEventTime - config.allowedLatenessMs()) {
                late.add(event);
                lateCount++;
            } else {
                if (maxEventTime == null || event.eventTimeMs > maxEventTime) {
                    maxEventTime = event.eventTimeMs;
                }
                sink.write(operator.process(event.value, Instant.ofEpochMilli(event.eventTimeMs)));
                processed++;
            }
            if (checkpointEvery > 0 && position % checkpointEvery == 0) {
                lastCheckpoint = new Checkpoint(position, maxEventTime, processed, lateCount);
            }
        }
        return new StreamResult<>(processed, late, lateCount);
    }
}
