package v2extended;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Stream-job abstraction with event-time lateness.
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
        public final List<Event<T>> late;

        public StreamResult(int processed, List<Event<T>> late) {
            this.processed = processed;
            this.late = late;
        }
    }

    public <I, O> void run(Source<I> source, Operator<I, O> operator, Sink<O> sink) {
        I next = source.readNext();
        if (next == null) {
            return;
        }
        O output = operator.process(next, Instant.now());
        sink.write(output);
    }

    /**
     * Reads events until the source is empty, in event time. An event is late when it is older than the
     * newest event processed so far minus allowedLatenessMs (exactly that old is still on time). Late
     * events skip the operator and the sink and are returned in the result.
     */
    public <I, O> StreamResult<I> runStream(Source<Event<I>> source, Operator<I, O> operator, Sink<O> sink,
                                            JobConfig config) {
        Long maxEventTime = null;
        int processed = 0;
        List<Event<I>> late = new ArrayList<>();
        while (true) {
            Event<I> event = source.readNext();
            if (event == null) {
                break;
            }
            if (maxEventTime != null && event.eventTimeMs < maxEventTime - config.allowedLatenessMs()) {
                late.add(event);
                continue;
            }
            if (maxEventTime == null || event.eventTimeMs > maxEventTime) {
                maxEventTime = event.eventTimeMs;
            }
            sink.write(operator.process(event.value, Instant.ofEpochMilli(event.eventTimeMs)));
            processed++;
        }
        return new StreamResult<>(processed, late);
    }
}
