import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

public class ResumableConnectionManagerV3Test {
    private static void assertResume(ResumableConnectionManager.Resume r, boolean gap, Object... seqAndText) {
        assertEquals(seqAndText.length / 2, r.messages.size());
        for (int i = 0; i < r.messages.size(); i++) {
            assertEquals(((Number) seqAndText[2 * i]).longValue(), r.messages.get(i).seq);
            assertEquals(seqAndText[2 * i + 1], r.messages.get(i).text);
        }
        assertEquals(gap, r.gap);
    }

    @Test
    public void sequenceNumbersStartAtOneAndCountPerRoom() {
        ResumableConnectionManager m = new ResumableConnectionManager(5);
        assertEquals(1, m.publish("a", "x"));
        assertEquals(2, m.publish("a", "y"));
        assertEquals(1, m.publish("b", "z"));
    }

    @Test
    public void reconnectReceivesOnlyMessagesAfterLastSeq() {
        ResumableConnectionManager m = new ResumableConnectionManager(5);
        for (String t : new String[] {"a", "b", "c"}) {
            m.publish("r", t);
        }
        assertResume(m.connect("r", "u1", 1), false, 2, "b", 3, "c");
        assertResume(m.connect("r", "u2", 3), false);
        assertResume(m.connect("r", "u3"), false, 1, "a", 2, "b", 3, "c");
    }

    @Test
    public void historyIsBoundedAndAGapIsReported() {
        ResumableConnectionManager m = new ResumableConnectionManager(2);
        for (String t : new String[] {"a", "b", "c", "d"}) {
            m.publish("r", t);
        }
        assertResume(m.connect("r", "u1", 2), false, 3, "c", 4, "d");
        assertResume(m.connect("r", "u2", 1), true, 3, "c", 4, "d");
        assertResume(m.connect("r", "u3", 0), true, 3, "c", 4, "d");
        assertResume(m.connect("r", "u4", 4), false);
    }

    @Test
    public void historySurvivesAnEmptyRoom() {
        ResumableConnectionManager m = new ResumableConnectionManager(3);
        m.connect("r", "u1");
        m.publish("r", "a");
        m.disconnect("r", "u1");
        assertEquals(List.of(), m.broadcastTargets("r"));
        assertResume(m.connect("r", "u1", 0), false, 1, "a");
    }

    @Test
    public void newRoomWithNoMessagesHasNoGap() {
        ResumableConnectionManager m = new ResumableConnectionManager(3);
        assertResume(m.connect("r", "u1"), false);
    }

    @Test
    public void membershipMatchesV1Behaviour() {
        ResumableConnectionManager m = new ResumableConnectionManager(3);
        m.connect("r", "u1");
        m.connect("r", "u1");
        m.connect("r", "u2");
        assertEquals(List.of("u1", "u2"), m.broadcastTargets("r"));
        m.disconnect("r", "u1");
        m.disconnect("r", "ghost");
        assertEquals(List.of("u2"), m.broadcastTargets("r"));
    }

    @Test
    public void lastSeqMustBeInRange() {
        ResumableConnectionManager m = new ResumableConnectionManager(3);
        m.publish("r", "a");
        for (long bad : new long[] {-1, 2}) {
            Exception e = assertThrows(IllegalArgumentException.class, () -> m.connect("r", "u1", bad));
            assertEquals("last_seq must be between 0 and the latest sequence of the room", e.getMessage());
        }
        assertEquals(List.of(), m.broadcastTargets("r"));
    }

    @Test
    public void historyLimitMustBePositive() {
        for (int bad : new int[] {0, -1}) {
            Exception e = assertThrows(IllegalArgumentException.class, () -> new ResumableConnectionManager(bad));
            assertEquals("history_limit must be positive", e.getMessage());
        }
    }

    @Test
    public void historyLimitOneKeepsOnlyTheLatest() {
        ResumableConnectionManager m = new ResumableConnectionManager(1);
        m.publish("r", "a");
        m.publish("r", "b");
        assertResume(m.connect("r", "u1", 1), false, 2, "b");
        assertResume(m.connect("r", "u2", 0), true, 2, "b");
    }

    @Test
    public void neverPublishedRoomRejectsAnyPositiveLastSeq() {
        ResumableConnectionManager m = new ResumableConnectionManager(3);
        Exception e = assertThrows(IllegalArgumentException.class, () -> m.connect("fresh", "u1", 1));
        assertEquals("last_seq must be between 0 and the latest sequence of the room", e.getMessage());
        assertEquals(List.of(), m.broadcastTargets("fresh"));
    }
}
