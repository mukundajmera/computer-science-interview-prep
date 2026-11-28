import org.junit.jupiter.api.Test;

import v3_optimized.Clock;
import v3_optimized.ClockMovedBackwardsException;
import v3_optimized.SnowflakeGenerator;
import v3_optimized.SnowflakeIdApi;
import v3_optimized.StaleLeaseException;
import v3_optimized.TimestampOverflowException;
import v3_optimized.WorkerIdLeasePool;
import v3_optimized.WorkerIdPoolExhaustedException;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

public class SnowflakeGeneratorV3Test {

    private static class MockClock implements Clock {
        long time = 1000;

        @Override
        public long currentTimeMillis() {
            return time;
        }

        void advanceMillis(long millis) {
            time += millis;
        }

        void setTime(long t) {
            time = t;
        }
    }

    // --- Parity tests: v3 must keep every v1/v2 guarantee. ---

    @Test
    public void testNextId() {
        MockClock clock = new MockClock();
        SnowflakeGenerator generator = new SnowflakeGenerator(1, 0, clock);
        assertEquals((1000L << 22) | (1L << 12) | 0, generator.nextId());
        assertEquals((1000L << 22) | (1L << 12) | 1, generator.nextId());
        clock.advanceMillis(1);
        assertEquals((1001L << 22) | (1L << 12) | 0, generator.nextId());
    }

    @Test
    public void testSequenceRollover() {
        Clock rolloverClock = new Clock() {
            int calls = 0;

            @Override
            public long currentTimeMillis() {
                if (calls <= 4096) {
                    calls++;
                    return 1000;
                }
                return 1001;
            }
        };
        SnowflakeGenerator generator = new SnowflakeGenerator(1, 0, rolloverClock);
        for (int i = 0; i < 4096; i++) {
            assertEquals((1000L << 22) | (1L << 12) | i, generator.nextId());
        }
        assertEquals((1001L << 22) | (1L << 12) | 0, generator.nextId());
    }

    @Test
    public void testClockMovedBackwardsThrowsByDefault() {
        MockClock clock = new MockClock();
        SnowflakeGenerator generator = new SnowflakeGenerator(1, 0, clock);
        generator.nextId();
        clock.setTime(999);
        assertThrows(ClockMovedBackwardsException.class, generator::nextId);
    }

    @Test
    public void testWaitPolicyToleratesSmallBackwardsJump() {
        Clock recovering = new Clock() {
            int reads = 0;

            @Override
            public long currentTimeMillis() {
                reads++;
                if (reads == 1) return 1000;
                if (reads <= 6) return 995 + (reads - 2); // 995..999, then 1000
                return 1000;
            }
        };
        SnowflakeGenerator generator = new SnowflakeGenerator(1, 0, recovering,
                SnowflakeGenerator.BackwardsClockPolicy.WAIT, 5);
        assertEquals((1000L << 22) | (1L << 12) | 0, generator.nextId());
        assertEquals((1000L << 22) | (1L << 12) | 1, generator.nextId());
    }

    @Test
    public void testWaitPolicyRejectsJumpBeyondTolerance() {
        MockClock clock = new MockClock();
        SnowflakeGenerator generator = new SnowflakeGenerator(1, 0, clock,
                SnowflakeGenerator.BackwardsClockPolicy.WAIT, 10);
        generator.nextId();
        clock.setTime(900);
        assertThrows(ClockMovedBackwardsException.class, generator::nextId);
    }

    @Test
    public void testNullPolicyRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new SnowflakeGenerator(1, 0, new MockClock(), null, 10));
    }

    @Test
    public void testOverflowGuardRaisesBeyond41Bits() {
        MockClock clock = new MockClock();
        SnowflakeGenerator generator = new SnowflakeGenerator(1, 0, clock);
        clock.setTime(1L << 41);
        assertThrows(TimestampOverflowException.class, generator::nextId);
    }

    @Test
    public void testOverflowGuardAllowsMaxDelta() {
        MockClock clock = new MockClock();
        SnowflakeGenerator generator = new SnowflakeGenerator(1, 0, clock);
        clock.setTime((1L << 41) - 1);
        assertEquals((((1L << 41) - 1) << 22) | (1L << 12) | 0, generator.nextId());
    }

    // --- v3 item 1: clock-drift observability. ---

    @Test
    public void testThrowPolicyRecordsRejection() {
        MockClock clock = new MockClock();
        SnowflakeGenerator generator = new SnowflakeGenerator(1, 0, clock);
        generator.nextId(); // last = 1000
        clock.setTime(995);
        assertThrows(ClockMovedBackwardsException.class, generator::nextId);
        Map<String, Long> stats = generator.driftStats();
        assertEquals(1L, stats.get("backwards_jumps"));
        assertEquals(1L, stats.get("thrown_rejections"));
        assertEquals(0L, stats.get("tolerated_waits"));
        assertEquals(5L, stats.get("max_backwards_ms"));
        assertEquals(5L, stats.get("total_backwards_ms"));
    }

    @Test
    public void testWaitPolicyRecordsToleratedDrift() {
        // 1000 (first id), dip to 997 and recover (3ms), dip to 996 and
        // recover (4ms vs lastTimestamp 1000).
        long[] script = {1000, 997, 998, 999, 1000, 996, 997, 1000};
        Clock recovering = new Clock() {
            int reads = 0;

            @Override
            public long currentTimeMillis() {
                return script[Math.min(reads++, script.length - 1)];
            }
        };
        SnowflakeGenerator generator = new SnowflakeGenerator(1, 0, recovering,
                SnowflakeGenerator.BackwardsClockPolicy.WAIT, 10);
        generator.nextId();
        generator.nextId();
        generator.nextId();
        Map<String, Long> stats = generator.driftStats();
        assertEquals(2L, stats.get("backwards_jumps"));
        assertEquals(2L, stats.get("tolerated_waits"));
        assertEquals(0L, stats.get("thrown_rejections"));
        assertEquals(4L, stats.get("max_backwards_ms"));
        assertEquals(7L, stats.get("total_backwards_ms"));
    }

    @Test
    public void testWaitPolicyBeyondToleranceCountsRejectionNotWait() {
        // Review round 2 (B finding 1): a beyond-tolerance jump that
        // raises must count as a thrown rejection, never a tolerated wait.
        MockClock clock = new MockClock();
        SnowflakeGenerator generator = new SnowflakeGenerator(1, 0, clock,
                SnowflakeGenerator.BackwardsClockPolicy.WAIT, 10);
        generator.nextId(); // last = 1000
        clock.setTime(900); // 100ms backwards, beyond the 10ms tolerance
        assertThrows(ClockMovedBackwardsException.class, generator::nextId);
        Map<String, Long> stats = generator.driftStats();
        assertEquals(1L, stats.get("backwards_jumps"));
        assertEquals(0L, stats.get("tolerated_waits"));
        assertEquals(1L, stats.get("thrown_rejections"));
        assertEquals(100L, stats.get("max_backwards_ms"));
        assertEquals(100L, stats.get("total_backwards_ms"));
    }

    @Test
    public void testNoDriftReportsZeros() {
        SnowflakeGenerator generator = new SnowflakeGenerator(1, 0, new MockClock());
        generator.nextId();
        Map<String, Long> stats = generator.driftStats();
        assertEquals(0L, stats.get("backwards_jumps"));
        assertEquals(0L, stats.get("tolerated_waits"));
        assertEquals(0L, stats.get("thrown_rejections"));
        assertEquals(0L, stats.get("max_backwards_ms"));
        assertEquals(0L, stats.get("total_backwards_ms"));
    }

    // --- v3 item 2: string serialization at the API boundary. ---

    @Test
    public void testNextIdStringRoundTripsWithoutLoss() {
        SnowflakeIdApi api = new SnowflakeIdApi(new SnowflakeGenerator(1, 0, new MockClock()));
        String serialized = api.nextIdString();
        assertEquals((1000L << 22) | (1L << 12) | 0, SnowflakeIdApi.parseId(serialized));
    }

    @Test
    public void testJsonEnvelopeCarriesAStringId() {
        SnowflakeIdApi api = new SnowflakeIdApi(new SnowflakeGenerator(1, 0, new MockClock()));
        String json = api.nextIdJson();
        assertTrue(json.startsWith("{\"id\":\""), json);
        long parsed = SnowflakeIdApi.parseId(
                json.replace("{\"id\":\"", "").replace("\"}", ""));
        assertEquals((1000L << 22) | (1L << 12) | 0, parsed);
    }

    @Test
    public void testRealSnowflakeIdExceedsJsSafeRange() {
        // The pinned point of PITFALLS #4: a realistic 2023 timestamp puts
        // the ID far beyond 2^53-1.
        MockClock clock = new MockClock();
        clock.setTime(1_700_000_000_000L);
        SnowflakeGenerator generator = new SnowflakeGenerator(1, 0, clock);
        long raw = generator.nextId();
        assertTrue(raw > SnowflakeIdApi.JS_MAX_SAFE_INTEGER);
        assertThrows(SnowflakeIdApi.UnsafeIdSerializationException.class,
                () -> SnowflakeIdApi.assertJsSafe(raw));
        // String serialization carries the same ID exactly.
        assertEquals(raw, Long.parseLong(Long.toString(raw)));
    }

    @Test
    public void testJsSafeGuardAllowsSmallIds() {
        assertEquals(12345, SnowflakeIdApi.assertJsSafe(12345));
    }

    // --- v3 item 3: lease TTL, heartbeat and fencing tokens. ---

    private static class PoolClock {
        final AtomicLong now = new AtomicLong(50_000);
    }

    @Test
    public void testAcquireIsCollisionProofAndLowestFirst() {
        PoolClock clock = new PoolClock();
        WorkerIdLeasePool pool = new WorkerIdLeasePool(1023, 10_000, clock.now::get);
        WorkerIdLeasePool.Lease first = pool.acquire();
        WorkerIdLeasePool.Lease second = pool.acquire();
        assertNotEquals(first.workerId, second.workerId);
        assertEquals(0, first.workerId);
        assertEquals(1, second.workerId);
        assertTrue(pool.isLeased(0));
    }

    @Test
    public void testHeartbeatExtendsTheLease() {
        PoolClock clock = new PoolClock();
        WorkerIdLeasePool pool = new WorkerIdLeasePool(1023, 100, clock.now::get);
        WorkerIdLeasePool.Lease lease = pool.acquire();
        clock.now.addAndGet(90);
        pool.heartbeat(lease);
        clock.now.addAndGet(90); // 180ms > ttl, but the heartbeat renewed it
        assertTrue(pool.isLeased(lease.workerId));
        pool.heartbeat(lease); // still the current holder
    }

    @Test
    public void testExpiredLeaseIsReclaimedForAReplacement() {
        PoolClock clock = new PoolClock();
        WorkerIdLeasePool pool = new WorkerIdLeasePool(0, 100, clock.now::get);
        WorkerIdLeasePool.Lease lease = pool.acquire();
        clock.now.addAndGet(150); // node died, no heartbeat
        WorkerIdLeasePool.Lease replacement = pool.acquire();
        assertEquals(lease.workerId, replacement.workerId);
        assertTrue(replacement.fencingToken > lease.fencingToken);
    }

    @Test
    public void testStaleHolderCannotHeartbeatOrRelease() {
        PoolClock clock = new PoolClock();
        WorkerIdLeasePool pool = new WorkerIdLeasePool(0, 100, clock.now::get);
        WorkerIdLeasePool.Lease lease = pool.acquire();
        clock.now.addAndGet(150);
        pool.acquire(); // replacement now holds ID 0
        assertThrows(StaleLeaseException.class, () -> pool.heartbeat(lease));
        assertThrows(StaleLeaseException.class, () -> pool.release(lease));
        // The replacement's lease survives the stale holder's attempt.
        assertTrue(pool.isLeased(lease.workerId));
    }

    @Test
    public void testReleaseByCurrentHolderFreesTheId() {
        PoolClock clock = new PoolClock();
        WorkerIdLeasePool pool = new WorkerIdLeasePool(1023, 10_000, clock.now::get);
        WorkerIdLeasePool.Lease lease = pool.acquire();
        pool.release(lease);
        assertFalse(pool.isLeased(lease.workerId));
        WorkerIdLeasePool.Lease reacquired = pool.acquire();
        assertEquals(lease.workerId, reacquired.workerId);
        assertTrue(reacquired.fencingToken > lease.fencingToken);
    }

    @Test
    public void testExhaustionIsLoud() {
        PoolClock clock = new PoolClock();
        WorkerIdLeasePool pool = new WorkerIdLeasePool(0, 10_000, clock.now::get);
        pool.acquire();
        assertThrows(WorkerIdPoolExhaustedException.class, pool::acquire);
    }
}
