import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import v3optimized.IdempotencyKeyManager;
import v3optimized.IdempotencyKeyManager.ConflictException;
import v3optimized.IdempotencyKeyManager.IdempotencyException;
import v3optimized.IdempotencyKeyManager.InProgressException;
import v3optimized.IdempotencyKeyManager.Record;
import v3optimized.IdempotencyKeyManager.Status;

public class IdempotencyKeyManagerV3Test {
    private final AtomicLong now = new AtomicLong(1000L);
    private final IdempotencyKeyManager m = new IdempotencyKeyManager(10L, now::get, 30L);

    private int storeSize() {
        try {
            Field f = IdempotencyKeyManager.class.getDeclaredField("store");
            f.setAccessible(true);
            return ((java.util.Map<?, ?>) f.get(m)).size();
        } catch (ReflectiveOperationException e) {
            fail("store field missing");
            return -1;
        }
    }

    private void expectInProgress(String key, String payload) {
        try {
            m.beginRequest(key, payload);
            fail("expected InProgressException");
        } catch (InProgressException e) {
            assertEquals(InProgressException.class, e.getClass());
            assertEquals("Request is already in progress", e.getMessage());
        }
    }

    private void expectConflict(String key, String payload) {
        try {
            m.beginRequest(key, payload);
            fail("expected ConflictException");
        } catch (ConflictException e) {
            assertEquals(ConflictException.class, e.getClass());
            assertEquals("Payload mismatch for idempotency key", e.getMessage());
            assertTrue(e instanceof IdempotencyException);
        }
    }

    @Test
    public void newKeyStartsInProgressRecord() {
        Record r = m.beginRequest("k", "p");
        assertEquals("k", r.key);
        assertEquals(Status.IN_PROGRESS, r.status);
        assertNull(r.response);
        assertEquals(1, r.attempts);
        assertEquals(1010L, r.expiresAt);
    }

    @Test
    public void payloadIsHashedWithSha256() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                m.beginRequest("k", "abc").payloadHash);
        assertEquals("", m.beginRequest("n", null).payloadHash);
        expectInProgress("n", null);
        assertEquals(64, m.beginRequest("z", "\u0001").payloadHash.length());
    }

    @Test
    public void completedRequestIsReplayedUnchanged() {
        Record first = m.beginRequest("k", "p");
        m.completeRequest("k", "resp");
        Record again = m.beginRequest("k", "p");
        assertSame(first, again);
        assertEquals(Status.COMPLETED, again.status);
        assertEquals("resp", again.response);
        assertEquals(1, again.attempts);
    }

    @Test
    public void differentPayloadConflictsInEveryStatus() {
        m.beginRequest("a", "p");
        m.beginRequest("b", "p");
        m.completeRequest("b", "r");
        m.beginRequest("c", "p");
        m.failRequest("c");
        expectConflict("a", "other");
        expectConflict("b", "other");
        expectConflict("c", "other");
        assertEquals(2, m.beginRequest("c", "p").attempts);
    }

    @Test
    public void samePayloadWhileInProgressIsRejected() {
        m.beginRequest("k", "p");
        expectInProgress("k", "p");
    }

    @Test
    public void failedRequestIsRetriedAsNewAttempt() {
        Record first = m.beginRequest("k", "p");
        m.failRequest("k");
        assertEquals(Status.FAILED, first.status);
        now.set(1004L);
        Record retry = m.beginRequest("k", "p");
        assertNotSame(first, retry);
        assertEquals(Status.IN_PROGRESS, retry.status);
        assertNull(retry.response);
        assertEquals(2, retry.attempts);
        assertEquals(1014L, retry.expiresAt);
        assertEquals(Status.FAILED, first.status);
    }

    @Test
    public void eachFailureAddsAnAttemptAndSuccessEndsRetries() {
        for (int expected = 1; expected <= 3; expected++) {
            assertEquals(expected, m.beginRequest("k", "p").attempts);
            m.failRequest("k");
        }
        assertEquals(4, m.beginRequest("k", "p").attempts);
        m.completeRequest("k", "ok");
        Record replay = m.beginRequest("k", "p");
        assertEquals(Status.COMPLETED, replay.status);
        assertEquals("ok", replay.response);
        assertEquals(4, replay.attempts);
    }

    @Test
    public void recordIsLiveUntilStrictlyAfterExpiry() {
        m.beginRequest("k", "p");
        now.set(1010L);
        expectInProgress("k", "p");
        now.set(1011L);
        Record fresh = m.beginRequest("k", "other");
        assertEquals(Status.IN_PROGRESS, fresh.status);
        assertEquals(1, fresh.attempts);
        assertEquals(1021L, fresh.expiresAt);
    }

    @Test
    public void expiredFailedRecordRestartsAtAttemptOne() {
        m.beginRequest("k", "p");
        m.failRequest("k");
        m.beginRequest("k", "p");
        m.failRequest("k");
        now.set(1011L);
        assertEquals(1, m.beginRequest("k", "p").attempts);
    }

    @Test
    public void cleanupRemovesOnlyExpiredRecords() {
        Record old = m.beginRequest("old", "p");
        now.set(1005L);
        Record mid = m.beginRequest("mid", "p");
        now.set(1010L);
        m.cleanup();
        assertEquals(2, storeSize());
        now.set(1011L);
        m.cleanup();
        assertEquals(1, storeSize());
        Record again = m.beginRequest("old", "p");
        assertNotSame(old, again);
        expectInProgress("mid", "p");
    }

    @Test
    public void completeAndFailIgnoreUnknownKeys() {
        m.completeRequest("nope", "r");
        m.failRequest("nope");
        Record r = m.beginRequest("nope", "p");
        assertEquals(Status.IN_PROGRESS, r.status);
        assertNull(r.response);
    }

    @Test
    public void completeAndFailTouchOnlyTheirOwnKey() {
        Record a = m.beginRequest("a", "p");
        Record b = m.beginRequest("b", "p");
        m.completeRequest("a", "r");
        assertEquals(Status.COMPLETED, a.status);
        assertEquals(Status.IN_PROGRESS, b.status);
        m.failRequest("b");
        assertEquals(Status.COMPLETED, a.status);
        assertEquals(Status.FAILED, b.status);
        assertNull(b.response);
    }

    @Test
    public void defaultClockIsTheSystemClockAndDefaultsAreSet() {
        IdempotencyKeyManager real = new IdempotencyKeyManager(5000L);
        long before = Instant.now().toEpochMilli();
        Record r = real.beginRequest("k", "p");
        long after = Instant.now().toEpochMilli();
        assertTrue(r.expiresAt >= before + 5000L && r.expiresAt <= after + 5000L);
        Record plain = new Record("k", "h", 5L);
        assertEquals(1, plain.attempts);
        assertEquals(Status.IN_PROGRESS, plain.status);
        assertNull(plain.response);
        assertEquals(5L, plain.expiresAt);
        assertEquals("h", plain.payloadHash);
        assertEquals("k", plain.key);
        assertEquals(0L, plain.startedAt);
        try {
            Field f = IdempotencyKeyManager.class.getDeclaredField("leaseMillis");
            f.setAccessible(true);
            assertEquals(30000L, f.getLong(real));
            assertEquals(30000L, f.getLong(new IdempotencyKeyManager(1L, now::get)));
        } catch (ReflectiveOperationException e) {
            fail("leaseMillis field missing");
        }
    }

    private IdempotencyKeyManager leased() {
        return new IdempotencyKeyManager(100L, now::get, 5L);
    }

    @Test
    public void newRecordsRememberWhenTheyStarted() {
        assertEquals(1000L, m.beginRequest("a", "p").startedAt);
        m.beginRequest("b", "p");
        m.failRequest("b");
        now.set(1003L);
        assertEquals(1003L, m.beginRequest("b", "p").startedAt);
        now.set(1011L);
        assertEquals(1011L, m.beginRequest("a", "q").startedAt);
    }

    @Test
    public void attemptInsideLeaseIsStillInProgress() {
        IdempotencyKeyManager l = leased();
        l.beginRequest("k", "p");
        now.set(1004L);
        try {
            l.beginRequest("k", "p");
            fail("expected InProgressException");
        } catch (InProgressException e) {
            assertEquals("Request is already in progress", e.getMessage());
        }
    }

    @Test
    public void attemptPastItsLeaseIsTakenOver() {
        IdempotencyKeyManager l = leased();
        Record first = l.beginRequest("k", "p");
        now.set(1005L);
        Record taken = l.beginRequest("k", "p");
        assertNotSame(first, taken);
        assertEquals(Status.IN_PROGRESS, taken.status);
        assertEquals(2, taken.attempts);
        assertEquals(1005L, taken.startedAt);
        assertEquals(1105L, taken.expiresAt);
    }

    @Test
    public void leaseRestartsAfterTakeover() {
        IdempotencyKeyManager l = leased();
        l.beginRequest("k", "p");
        now.set(1006L);
        l.beginRequest("k", "p");
        now.set(1010L);
        try {
            l.beginRequest("k", "p");
            fail("expected InProgressException");
        } catch (InProgressException e) {
            assertEquals("Request is already in progress", e.getMessage());
        }
        now.set(1011L);
        assertEquals(3, l.beginRequest("k", "p").attempts);
    }

    @Test
    public void staleAttemptWithOtherPayloadConflicts() {
        IdempotencyKeyManager l = leased();
        l.beginRequest("k", "p");
        now.set(1050L);
        try {
            l.beginRequest("k", "other");
            fail("expected ConflictException");
        } catch (ConflictException e) {
            assertEquals("Payload mismatch for idempotency key", e.getMessage());
        }
    }

    @Test
    public void expiredRecordWinsOverLease() {
        IdempotencyKeyManager l = new IdempotencyKeyManager(3L, now::get, 50L);
        l.beginRequest("k", "p");
        now.set(1004L);
        Record r = l.beginRequest("k", "other");
        assertEquals(1, r.attempts);
        assertEquals(1004L, r.startedAt);
    }

    @Test
    public void completedRecordIsNeverTakenOver() {
        IdempotencyKeyManager l = leased();
        Record first = l.beginRequest("k", "p");
        l.completeRequest("k", "r");
        now.set(1050L);
        assertSame(first, l.beginRequest("k", "p"));
    }

    @Test
    public void completingAfterTakeoverCompletesTheNewAttempt() {
        IdempotencyKeyManager l = leased();
        Record old = l.beginRequest("k", "p");
        now.set(1006L);
        Record fresh = l.beginRequest("k", "p");
        l.completeRequest("k", "r");
        assertEquals(Status.IN_PROGRESS, old.status);
        assertEquals(Status.COMPLETED, fresh.status);
    }
}
