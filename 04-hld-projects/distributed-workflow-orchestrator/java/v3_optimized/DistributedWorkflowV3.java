package v3_optimized;

import java.util.*;
import java.util.function.LongSupplier;

/**
 * v3-optimized distributed workflow orchestrator. v1/v2 keep their own
 * files untouched; v3's step-ups are the ones DESIGN.md describes:
 *
 * 1. Durable event-sourced state: every state change is an Event appended
 *    to an EventStore log, and the whole engine state is rebuilt by
 *    replaying the log (resume). A crashed worker is modeled by building
 *    a new engine over the same store - the injected Map-backed store is
 *    the durable medium (Cassandra in production).
 * 2. Retries with backoff: RetryPolicy computes capped exponential
 *    delays; a failed activity is re-scheduled as a retry event until the
 *    attempt budget is spent, then fails terminally.
 * 3. Durable timers: TIMER_STARTED/TIMER_FIRED are events, so a timer
 *    survives a restart and can never fire twice.
 * 4. Idempotent task completion: completing an already-completed task
 *    returns the recorded result without appending a duplicate event.
 */
public class DistributedWorkflowV3 {

    public enum EventType {
        WORKFLOW_STARTED, ACTIVITY_SCHEDULED, ACTIVITY_COMPLETED, ACTIVITY_FAILED,
        ACTIVITY_RETRY_SCHEDULED, TIMER_STARTED, TIMER_FIRED, WORKFLOW_COMPLETED
    }

    public static class Event {
        public final EventType eventType;
        public final String eventId;
        public final Object payload;

        public Event(EventType eventType, String eventId, Object payload) {
            this.eventType = eventType;
            this.eventId = eventId;
            this.payload = payload;
        }
    }

    /** The durable medium: a log per workflow id that outlives any engine instance. */
    public static class EventStore {
        private final Map<String, List<Event>> logs = new HashMap<>();

        public void append(String workflowId, Event event) {
            logs.computeIfAbsent(workflowId, k -> new ArrayList<>()).add(event);
        }

        public List<Event> get(String workflowId) {
            return logs.getOrDefault(workflowId, new ArrayList<>());
        }

        public int size(String workflowId) {
            return get(workflowId).size();
        }
    }

    /** Capped exponential backoff: delay(attempt) = initial * coeff^(attempt-1), capped. */
    public static class RetryPolicy {
        public final int maxAttempts;
        public final long initialIntervalMs;
        public final double backoffCoefficient;
        public final long maximumIntervalMs;

        public RetryPolicy(int maxAttempts, long initialIntervalMs, double backoffCoefficient, long maximumIntervalMs) {
            this.maxAttempts = maxAttempts;
            this.initialIntervalMs = initialIntervalMs;
            this.backoffCoefficient = backoffCoefficient;
            this.maximumIntervalMs = maximumIntervalMs;
        }

        public long delayForAttempt(int attempt) {
            double delay = initialIntervalMs * Math.pow(backoffCoefficient, attempt - 1);
            return Math.min(maximumIntervalMs, (long) delay);
        }
    }

    public static class ActivityState {
        public final String taskId;
        public final String activityName;
        public int attempts;
        public String status = "PENDING";
        public Object result;
        public long nextRetryAtMs;

        public ActivityState(String taskId, String activityName) {
            this.taskId = taskId;
            this.activityName = activityName;
        }
    }

    /** The event-sourced engine. All state here is a replay cache of the log. */
    public static class WorkflowEngine {
        private final EventStore store;
        private final String workflowId;
        private final LongSupplier clock;
        private final Map<String, ActivityState> activities = new LinkedHashMap<>();
        private final Map<String, Long> timers = new LinkedHashMap<>();
        private final Set<String> firedTimers = new HashSet<>();
        private boolean completed;

        private WorkflowEngine(EventStore store, String workflowId, LongSupplier clock) {
            this.store = store;
            this.workflowId = workflowId;
            this.clock = clock;
            for (Event event : store.get(workflowId)) {
                apply(event);
            }
        }

        /** Start a fresh workflow (appends WORKFLOW_STARTED). */
        public static WorkflowEngine start(EventStore store, String workflowId, LongSupplier clock) {
            WorkflowEngine engine = new WorkflowEngine(store, workflowId, clock);
            engine.append(EventType.WORKFLOW_STARTED, "wf:" + workflowId + ":start", null);
            return engine;
        }

        /** Crash-recovery: rebuild an engine over the durable log. */
        public static WorkflowEngine resume(EventStore store, String workflowId, LongSupplier clock) {
            return new WorkflowEngine(store, workflowId, clock);
        }

        private void apply(Event event) {
            String id = event.eventId;
            switch (event.eventType) {
                case WORKFLOW_STARTED:
                    break;
                case ACTIVITY_SCHEDULED: {
                    String taskId = id.substring("act:".length(), id.lastIndexOf(':'));
                    activities.put(taskId, new ActivityState(taskId, (String) event.payload));
                    break;
                }
                case ACTIVITY_COMPLETED: {
                    String taskId = id.substring("done:".length());
                    ActivityState state = activities.get(taskId);
                    state.status = "COMPLETED";
                    state.result = event.payload;
                    break;
                }
                case ACTIVITY_RETRY_SCHEDULED: {
                    String taskId = id.substring("retry:".length(), id.lastIndexOf(':'));
                    ActivityState state = activities.get(taskId);
                    state.attempts++;
                    state.status = "PENDING";
                    state.nextRetryAtMs = (Long) event.payload;
                    break;
                }
                case ACTIVITY_FAILED: {
                    String taskId = id.substring("fail:".length());
                    activities.get(taskId).status = "FAILED";
                    break;
                }
                case TIMER_STARTED:
                    timers.put(id.substring("timer:".length()), (Long) event.payload);
                    break;
                case TIMER_FIRED:
                    firedTimers.add(id.substring("fired:".length()));
                    break;
                case WORKFLOW_COMPLETED:
                    completed = true;
                    break;
            }
        }

        private Event append(EventType type, String eventId, Object payload) {
            Event event = new Event(type, eventId, payload);
            store.append(workflowId, event);
            apply(event);
            return event;
        }

        private boolean hasEvent(String eventId) {
            for (Event event : store.get(workflowId)) {
                if (event.eventId.equals(eventId)) return true;
            }
            return false;
        }

        /** Replay-safe: scheduling the same task twice appends nothing. */
        public void scheduleActivity(String taskId, String activityName) {
            String eventId = "act:" + taskId + ":schedule";
            if (hasEvent(eventId)) return;
            append(EventType.ACTIVITY_SCHEDULED, eventId, activityName);
        }

        /**
         * Idempotent completion: a duplicate completion returns the recorded
         * result and appends no event (a redelivered worker response is safe).
         */
        public Object completeActivity(String taskId, Object result) {
            String eventId = "done:" + taskId;
            if (hasEvent(eventId)) {
                return activities.get(taskId).result;
            }
            append(EventType.ACTIVITY_COMPLETED, eventId, result);
            return result;
        }

        /** Failure with backoff: re-schedule until maxAttempts, then terminal failure. */
        public String failActivity(String taskId, RetryPolicy policy) {
            ActivityState state = activities.get(taskId);
            int nextAttempt = state.attempts + 1;
            if (nextAttempt >= policy.maxAttempts) {
                append(EventType.ACTIVITY_FAILED, "fail:" + taskId, null);
                return "FAILED";
            }
            long retryAt = clock.getAsLong() + policy.delayForAttempt(nextAttempt + 1);
            append(EventType.ACTIVITY_RETRY_SCHEDULED, "retry:" + taskId + ":" + nextAttempt, retryAt);
            return "RETRY_AT:" + retryAt;
        }

        /** Durable timer: TIMER_STARTED is an event, so restart never double-schedules. */
        public long startTimer(String timerId, long delayMs) {
            String eventId = "timer:" + timerId;
            if (hasEvent(eventId)) return timers.get(timerId);
            long fireAt = clock.getAsLong() + delayMs;
            append(EventType.TIMER_STARTED, eventId, fireAt);
            return fireAt;
        }

        /** Fire due timers; TIMER_FIRED in the log guarantees exactly-once firing. */
        public List<String> pollExpiredTimers(long nowMs) {
            List<String> fired = new ArrayList<>();
            for (Map.Entry<String, Long> timer : timers.entrySet()) {
                if (timer.getValue() <= nowMs && !firedTimers.contains(timer.getKey())) {
                    append(EventType.TIMER_FIRED, "fired:" + timer.getKey(), null);
                    fired.add(timer.getKey());
                }
            }
            return fired;
        }

        public void completeWorkflow() {
            if (completed) return;
            append(EventType.WORKFLOW_COMPLETED, "wf:" + workflowId + ":complete", null);
        }

        public ActivityState getActivity(String taskId) { return activities.get(taskId); }
        public boolean isCompleted() { return completed; }
        public int eventCount() { return store.size(workflowId); }
        public Set<String> timerIds() { return timers.keySet(); }
    }
}
