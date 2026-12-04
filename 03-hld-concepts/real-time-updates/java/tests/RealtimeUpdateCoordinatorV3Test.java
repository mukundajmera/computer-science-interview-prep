import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Tests for the v3 RealtimeUpdateCoordinator: fanout with a per-connection
 * delivered offset, a bounded replay buffer, resumeFrom, and slow consumers.
 * Plain main() test in the default package with explicit AssertionError
 * checks. The v3 folder embeds its own package-private ConnectionRegistry,
 * so this test compiles with the v3 folder alone.
 */
public final class RealtimeUpdateCoordinatorV3Test {

    /** Push adapter that records deliveries and can throw on demand. */
    private static final class Recorder implements RealtimeUpdateCoordinator.PushAdapter {
        final List<String> delivered = new ArrayList<>();
        String failPayload = null;
        String failMessage = "SlowConsumer";

        @Override
        public void push(String connectionId, String payload) throws Exception {
            if (payload.equals(failPayload)) {
                throw new Exception(failMessage);
            }
            delivered.add(connectionId + ":" + payload);
        }
    }

    public static void main(String[] args) {
        publishFansOutToEverySubscriberOfTheTopicOnly();
        offsetsAtOrBelowTheLastDeliveredAreSkipped();
        offsetZeroIsDeliveredToANewConnection();
        resumeReplaysOnlyMessagesAfterTheClientOffset();
        resumeOnATopicWithoutHistoryRecordsTheClientOffset();
        resumeBeyondTheNewestOffsetReplaysNothing();
        replayBufferHolds100Messages();
        slowConsumerIsCutOffUntilItResumes();
        otherPushErrorsDoNotFlagTheConnectionAsSlow();
        slowConsumerDuringResumeStopsTheReplay();
        System.out.println("RealtimeUpdateCoordinatorV3Test passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkList(List<String> expected, List<String> actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected + " got " + actual);
        }
    }

    private static void publishFansOutToEverySubscriberOfTheTopicOnly() {
        ConnectionRegistry registry = new ConnectionRegistry();
        Recorder push = new Recorder();
        RealtimeUpdateCoordinator coordinator = new RealtimeUpdateCoordinator(registry, push);
        registry.subscribe("news", "c1");
        registry.subscribe("news", "c2");
        registry.subscribe("sports", "c3");
        coordinator.publish("news", "m1", 1);
        checkList(Arrays.asList("c1:m1", "c2:m1"), push.delivered, "fanout");
    }

    private static void offsetsAtOrBelowTheLastDeliveredAreSkipped() {
        ConnectionRegistry registry = new ConnectionRegistry();
        Recorder push = new Recorder();
        RealtimeUpdateCoordinator coordinator = new RealtimeUpdateCoordinator(registry, push);
        registry.subscribe("news", "c1");
        coordinator.publish("news", "m5", 5);
        coordinator.publish("news", "old", 3);
        coordinator.publish("news", "dup", 5); // equal offset is skipped
        coordinator.publish("news", "m6", 6);
        checkList(Arrays.asList("c1:m5", "c1:m6"), push.delivered, "deliveries");
    }

    private static void offsetZeroIsDeliveredToANewConnection() {
        // Pinned as current behavior: a connection with no recorded offset
        // gets any first event, including offset 0 (the python coordinator
        // defaults the last offset to 0 and skips it).
        ConnectionRegistry registry = new ConnectionRegistry();
        Recorder push = new Recorder();
        RealtimeUpdateCoordinator coordinator = new RealtimeUpdateCoordinator(registry, push);
        registry.subscribe("news", "c1");
        coordinator.publish("news", "zero", 0);
        checkList(Arrays.asList("c1:zero"), push.delivered, "offset zero");
    }

    private static void resumeReplaysOnlyMessagesAfterTheClientOffset() {
        ConnectionRegistry registry = new ConnectionRegistry();
        Recorder push = new Recorder();
        RealtimeUpdateCoordinator coordinator = new RealtimeUpdateCoordinator(registry, push);
        coordinator.publish("news", "m1", 1);
        coordinator.publish("news", "m2", 2);
        coordinator.publish("news", "m3", 3);
        coordinator.resumeFrom("c1", 1, "news");
        checkList(Arrays.asList("c1:m2", "c1:m3"), push.delivered, "replay");
        // Replayed offsets are recorded as delivered: duplicates are skipped.
        coordinator.publish("news", "m3-again", 3);
        coordinator.publish("news", "m2-again", 2);
        checkList(Arrays.asList("c1:m2", "c1:m3"), push.delivered, "duplicates skipped");
        // The resumed connection is subscribed and continues from offset 3.
        coordinator.publish("news", "m4", 4);
        checkList(Arrays.asList("c1:m2", "c1:m3", "c1:m4"), push.delivered, "after resume");
    }

    private static void resumeOnATopicWithoutHistoryRecordsTheClientOffset() {
        ConnectionRegistry registry = new ConnectionRegistry();
        Recorder push = new Recorder();
        RealtimeUpdateCoordinator coordinator = new RealtimeUpdateCoordinator(registry, push);
        coordinator.resumeFrom("c1", 10, "fresh");
        check(push.delivered.isEmpty(), "nothing to replay");
        coordinator.publish("fresh", "old", 9); // below the client offset
        coordinator.publish("fresh", "new", 11);
        checkList(Arrays.asList("c1:new"), push.delivered, "only the newer event");
    }

    private static void resumeBeyondTheNewestOffsetReplaysNothing() {
        ConnectionRegistry registry = new ConnectionRegistry();
        Recorder push = new Recorder();
        RealtimeUpdateCoordinator coordinator = new RealtimeUpdateCoordinator(registry, push);
        coordinator.publish("news", "m1", 1);
        coordinator.resumeFrom("c1", 5, "news");
        check(push.delivered.isEmpty(), "nothing newer than offset 5");
    }

    private static void replayBufferHolds100Messages() {
        ConnectionRegistry registry = new ConnectionRegistry();
        Recorder push = new Recorder();
        RealtimeUpdateCoordinator coordinator = new RealtimeUpdateCoordinator(registry, push);
        for (int offset = 1; offset <= 101; offset++) {
            coordinator.publish("news", "m" + offset, offset);
        }
        coordinator.resumeFrom("c1", 0, "news");
        check(push.delivered.size() == 100, "100 messages replayed, got " + push.delivered.size());
        check(push.delivered.get(0).equals("c1:m2"), "oldest message was evicted");
        check(push.delivered.get(99).equals("c1:m101"), "newest message kept");
    }

    private static void slowConsumerIsCutOffUntilItResumes() {
        ConnectionRegistry registry = new ConnectionRegistry();
        Recorder push = new Recorder();
        RealtimeUpdateCoordinator coordinator = new RealtimeUpdateCoordinator(registry, push);
        registry.subscribe("news", "c1");
        push.failPayload = "m2";
        coordinator.publish("news", "m1", 1);
        coordinator.publish("news", "m2", 2); // throws SlowConsumer
        coordinator.publish("news", "m3", 3); // skipped: c1 is flagged slow
        checkList(Arrays.asList("c1:m1"), push.delivered, "before resume");
        push.failPayload = null;
        coordinator.resumeFrom("c1", 1, "news");
        checkList(Arrays.asList("c1:m1", "c1:m2", "c1:m3"), push.delivered, "replay after resume");
        coordinator.publish("news", "m4", 4); // flag cleared by resume
        check(push.delivered.get(push.delivered.size() - 1).equals("c1:m4"), "m4 delivered");
    }

    private static void otherPushErrorsDoNotFlagTheConnectionAsSlow() {
        ConnectionRegistry registry = new ConnectionRegistry();
        Recorder push = new Recorder();
        RealtimeUpdateCoordinator coordinator = new RealtimeUpdateCoordinator(registry, push);
        registry.subscribe("news", "c1");
        push.failPayload = "m1";
        push.failMessage = "boom";
        coordinator.publish("news", "m1", 1); // error swallowed, offset not advanced
        push.failPayload = null;
        coordinator.publish("news", "m2", 2);
        checkList(Arrays.asList("c1:m2"), push.delivered, "later event still delivered");
    }

    private static void slowConsumerDuringResumeStopsTheReplay() {
        ConnectionRegistry registry = new ConnectionRegistry();
        Recorder push = new Recorder();
        RealtimeUpdateCoordinator coordinator = new RealtimeUpdateCoordinator(registry, push);
        coordinator.publish("news", "m1", 1);
        coordinator.publish("news", "m2", 2);
        coordinator.publish("news", "m3", 3);
        push.failPayload = "m2";
        coordinator.resumeFrom("c1", 0, "news");
        checkList(Arrays.asList("c1:m1"), push.delivered, "m3 never attempted");
        coordinator.publish("news", "m4", 4);
        checkList(Arrays.asList("c1:m1"), push.delivered, "c1 flagged slow");
    }
}
