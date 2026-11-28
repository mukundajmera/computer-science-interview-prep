import unittest
import sys
import os

# Mirror the v2 test's explicit path loading so flat imports inside the
# v3 modules resolve against the v3 files.
import importlib.util
def import_module_from_path(module_name, file_path):
    spec = importlib.util.spec_from_file_location(module_name, file_path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[module_name] = module
    spec.loader.exec_module(module)
    return module

base_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized'))
clock = import_module_from_path("clock", os.path.join(base_dir, "clock.py"))
exceptions = import_module_from_path("exceptions", os.path.join(base_dir, "exceptions.py"))
worker_id_lease_pool = import_module_from_path(
    "worker_id_lease_pool", os.path.join(base_dir, "worker_id_lease_pool.py"))
snowflake_generator = import_module_from_path(
    "snowflake_generator", os.path.join(base_dir, "snowflake_generator.py"))
id_api = import_module_from_path("id_api", os.path.join(base_dir, "id_api.py"))


class MockClock(clock.Clock):
    def __init__(self):
        self.time = 1000

    def current_time_millis(self) -> int:
        return self.time

    def advance_millis(self, millis: int):
        self.time += millis

    def set_time(self, time: int):
        self.time = time


class TestSnowflakeGeneratorV3Parity(unittest.TestCase):
    """The v1/v2 scenarios re-run against v3 to lock in prior behavior."""

    def test_next_id(self):
        clk = MockClock()
        generator = snowflake_generator.SnowflakeGenerator(1, 0, clk)
        self.assertEqual(generator.next_id(), (1000 << 22) | (1 << 12) | 0)
        self.assertEqual(generator.next_id(), (1000 << 22) | (1 << 12) | 1)
        clk.advance_millis(1)
        self.assertEqual(generator.next_id(), (1001 << 22) | (1 << 12) | 0)

    def test_sequence_rollover(self):
        class SequenceRolloverClock(clock.Clock):
            def __init__(self):
                self.calls = 0

            def current_time_millis(self) -> int:
                if self.calls <= 4096:
                    self.calls += 1
                    return 1000
                return 1001

        generator = snowflake_generator.SnowflakeGenerator(1, 0, SequenceRolloverClock())
        for i in range(4096):
            self.assertEqual(generator.next_id(), (1000 << 22) | (1 << 12) | i)
        self.assertEqual(generator.next_id(), (1001 << 22) | (1 << 12) | 0)

    def test_clock_moved_backwards_throws_by_default(self):
        clk = MockClock()
        generator = snowflake_generator.SnowflakeGenerator(1, 0, clk)
        generator.next_id()
        clk.set_time(999)
        with self.assertRaises(exceptions.ClockMovedBackwardsException):
            generator.next_id()

    def test_wait_policy_tolerates_small_backwards_jump(self):
        class RecoveringClock(clock.Clock):
            def __init__(self):
                self.reads = 0

            def current_time_millis(self) -> int:
                self.reads += 1
                if self.reads == 1:
                    return 1000
                if self.reads <= 6:
                    return 995 + (self.reads - 2)
                return 1000

        generator = snowflake_generator.SnowflakeGenerator(
            1, 0, RecoveringClock(),
            backwards_policy=snowflake_generator.BackwardsClockPolicy.WAIT,
            max_wait_millis=5)
        self.assertEqual(generator.next_id(), (1000 << 22) | (1 << 12) | 0)
        self.assertEqual(generator.next_id(), (1000 << 22) | (1 << 12) | 1)

    def test_wait_policy_rejects_jump_beyond_tolerance(self):
        clk = MockClock()
        generator = snowflake_generator.SnowflakeGenerator(
            1, 0, clk,
            backwards_policy=snowflake_generator.BackwardsClockPolicy.WAIT,
            max_wait_millis=10)
        generator.next_id()
        clk.set_time(900)
        with self.assertRaises(exceptions.ClockMovedBackwardsException):
            generator.next_id()

    def test_invalid_policy_rejected(self):
        with self.assertRaises(ValueError):
            snowflake_generator.SnowflakeGenerator(1, 0, MockClock(), backwards_policy="panic")

    def test_overflow_guard_raises_beyond_41_bits(self):
        clk = MockClock()
        generator = snowflake_generator.SnowflakeGenerator(1, 0, clk)
        clk.set_time((1 << 41))
        with self.assertRaises(exceptions.TimestampOverflowException):
            generator.next_id()

    def test_overflow_guard_allows_max_delta(self):
        clk = MockClock()
        generator = snowflake_generator.SnowflakeGenerator(1, 0, clk)
        clk.set_time((1 << 41) - 1)
        expected = (((1 << 41) - 1) << 22) | (1 << 12) | 0
        self.assertEqual(generator.next_id(), expected)


class TestDriftObservabilityV3(unittest.TestCase):
    """v3 item 1: every backwards jump is counted and measured."""

    def test_throw_policy_records_rejection(self):
        clk = MockClock()
        generator = snowflake_generator.SnowflakeGenerator(1, 0, clk)
        generator.next_id()  # last = 1000
        clk.set_time(995)
        with self.assertRaises(exceptions.ClockMovedBackwardsException):
            generator.next_id()
        stats = generator.drift_stats()
        self.assertEqual(stats["backwards_jumps"], 1)
        self.assertEqual(stats["thrown_rejections"], 1)
        self.assertEqual(stats["tolerated_waits"], 0)
        self.assertEqual(stats["max_backwards_ms"], 5)
        self.assertEqual(stats["total_backwards_ms"], 5)

    def test_wait_policy_records_tolerated_drift(self):
        class RecoveringClock(clock.Clock):
            # 1000 (first id), dip to 997 and recover (3ms), dip to 996 and
            # recover (4ms vs last_timestamp 1000).
            SCRIPT = [1000, 997, 998, 999, 1000, 996, 997, 1000]

            def __init__(self):
                self.reads = 0

            def current_time_millis(self) -> int:
                value = self.SCRIPT[min(self.reads, len(self.SCRIPT) - 1)]
                self.reads += 1
                return value

        generator = snowflake_generator.SnowflakeGenerator(
            1, 0, RecoveringClock(),
            backwards_policy=snowflake_generator.BackwardsClockPolicy.WAIT,
            max_wait_millis=10)
        generator.next_id()  # at 1000
        generator.next_id()  # waits out a 3ms dip, issues at 1000
        generator.next_id()  # waits out a 4ms dip, issues at 1000
        stats = generator.drift_stats()
        self.assertEqual(stats["backwards_jumps"], 2)
        self.assertEqual(stats["tolerated_waits"], 2)
        self.assertEqual(stats["thrown_rejections"], 0)
        self.assertEqual(stats["max_backwards_ms"], 4)
        self.assertEqual(stats["total_backwards_ms"], 7)

    def test_wait_policy_beyond_tolerance_counts_rejection_not_wait(self):
        # Review round 2 (B finding 1): a beyond-tolerance jump that raises
        # must count as a thrown rejection, never as a tolerated wait.
        clk = MockClock()
        generator = snowflake_generator.SnowflakeGenerator(
            1, 0, clk,
            backwards_policy=snowflake_generator.BackwardsClockPolicy.WAIT,
            max_wait_millis=10)
        generator.next_id()  # last = 1000
        clk.set_time(900)  # 100ms backwards, beyond the 10ms tolerance
        with self.assertRaises(exceptions.ClockMovedBackwardsException):
            generator.next_id()
        stats = generator.drift_stats()
        self.assertEqual(stats["backwards_jumps"], 1)
        self.assertEqual(stats["tolerated_waits"], 0)
        self.assertEqual(stats["thrown_rejections"], 1)
        self.assertEqual(stats["max_backwards_ms"], 100)
        self.assertEqual(stats["total_backwards_ms"], 100)

    def test_no_drift_reports_zeros(self):
        generator = snowflake_generator.SnowflakeGenerator(1, 0, MockClock())
        generator.next_id()
        self.assertEqual(generator.drift_stats(), {
            "backwards_jumps": 0, "tolerated_waits": 0, "thrown_rejections": 0,
            "max_backwards_ms": 0, "total_backwards_ms": 0})


class TestIdApiV3(unittest.TestCase):
    """v3 item 2: 64-bit IDs leave the service as strings, never raw JSON
    numbers (JavaScript precision)."""

    def test_next_id_string_round_trips_without_loss(self):
        generator = snowflake_generator.SnowflakeGenerator(1, 0, MockClock())
        api = id_api.SnowflakeIdApi(generator)
        serialized = api.next_id_string()
        self.assertIsInstance(serialized, str)
        self.assertEqual(id_api.SnowflakeIdApi.parse_id(serialized),
                         (1000 << 22) | (1 << 12) | 0)

    def test_json_envelope_carries_a_string_id(self):
        import json as jsonlib
        generator = snowflake_generator.SnowflakeGenerator(1, 0, MockClock())
        api = id_api.SnowflakeIdApi(generator)
        payload = jsonlib.loads(api.next_id_json())
        self.assertIsInstance(payload["id"], str)
        self.assertEqual(int(payload["id"]), (1000 << 22) | (1 << 12) | 0)

    def test_real_snowflake_id_exceeds_js_safe_range(self):
        # The pinned point of PITFALLS #4: a real ID (timestamp ~1000ms)
        # is ~2^52 > 2^53-1? No: (1000<<22) = 4.19e12 < 9.0e15. Use a
        # realistic 2024 timestamp instead: ~1.7e12 ms << 22 >> 2^53.
        clk = MockClock()
        clk.set_time(1_700_000_000_000)
        generator = snowflake_generator.SnowflakeGenerator(1, 0, clk)
        raw = generator.next_id()
        self.assertGreater(raw, id_api.JS_MAX_SAFE_INTEGER)
        with self.assertRaises(id_api.UnsafeIdSerializationError):
            id_api.SnowflakeIdApi.assert_js_safe(raw)
        # String serialization carries the same ID exactly.
        self.assertEqual(int(str(raw)), raw)

    def test_js_safe_guard_allows_small_ids(self):
        self.assertEqual(id_api.SnowflakeIdApi.assert_js_safe(12345), 12345)


class TestWorkerIdLeasePoolV3(unittest.TestCase):
    """v3 item 3: lease TTL, heartbeat and fencing tokens."""

    def make_pool(self, ttl=10_000, max_worker_id=1023):
        self.now = [50_000]
        return worker_id_lease_pool.WorkerIdLeasePool(
            max_worker_id=max_worker_id, lease_ttl_millis=ttl,
            clock=lambda: self.now[0])

    def test_acquire_is_collision_proof_and_lowest_first(self):
        pool = self.make_pool()
        first = pool.acquire()
        second = pool.acquire()
        self.assertNotEqual(first.worker_id, second.worker_id)
        self.assertEqual(first.worker_id, 0)
        self.assertEqual(second.worker_id, 1)
        self.assertTrue(pool.is_leased(0))

    def test_heartbeat_extends_the_lease(self):
        pool = self.make_pool(ttl=100)
        lease = pool.acquire()
        self.now[0] += 90
        pool.heartbeat(lease)
        self.now[0] += 90  # 180ms > ttl, but the heartbeat renewed it
        self.assertTrue(pool.is_leased(lease.worker_id))
        pool.heartbeat(lease)  # still the current holder

    def test_expired_lease_is_reclaimed_for_a_replacement(self):
        pool = self.make_pool(ttl=100, max_worker_id=0)
        lease = pool.acquire()
        self.now[0] += 150  # node died, no heartbeat
        replacement = pool.acquire()  # session-expired ID reclaimed
        self.assertEqual(replacement.worker_id, lease.worker_id)
        self.assertGreater(replacement.fencing_token, lease.fencing_token)

    def test_stale_holder_cannot_heartbeat_or_release(self):
        pool = self.make_pool(ttl=100, max_worker_id=0)
        lease = pool.acquire()
        self.now[0] += 150
        pool.acquire()  # replacement now holds ID 0
        with self.assertRaises(exceptions.StaleLeaseError):
            pool.heartbeat(lease)
        with self.assertRaises(exceptions.StaleLeaseError):
            pool.release(lease)
        # The replacement's lease survives the stale holder's attempt.
        self.assertTrue(pool.is_leased(lease.worker_id))

    def test_release_by_current_holder_frees_the_id(self):
        pool = self.make_pool()
        lease = pool.acquire()
        pool.release(lease)
        self.assertFalse(pool.is_leased(lease.worker_id))
        reacquired = pool.acquire()
        self.assertEqual(reacquired.worker_id, lease.worker_id)
        self.assertGreater(reacquired.fencing_token, lease.fencing_token)

    def test_exhaustion_is_loud(self):
        pool = self.make_pool(max_worker_id=0)
        pool.acquire()
        with self.assertRaises(exceptions.WorkerIdPoolExhaustedError):
            pool.acquire()


if __name__ == '__main__':
    unittest.main()
