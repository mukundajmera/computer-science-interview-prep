"""Tests for the observability demo (mirrors TracingDemoTest.java)."""

import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import tracing_demo as td


class TestTracingDemo(unittest.TestCase):
    def test_traceparent_round_trip_w3c_shape(self):
        ctx = td.SpanContext("0af7651916cd43dd8448eb211c80319c", "b7ad6b7169203331", True)
        header = ctx.format_traceparent()
        self.assertEqual("00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01", header)
        parsed = td.SpanContext.parse_traceparent(header)
        self.assertEqual(ctx.trace_id, parsed.trace_id)
        self.assertEqual(ctx.span_id, parsed.span_id)
        self.assertTrue(parsed.sampled)
        self.assertFalse(td.SpanContext.parse_traceparent(header[:-2] + "00").sampled)
        with self.assertRaises(ValueError):
            td.SpanContext.parse_traceparent("garbage")

    def test_propagation_and_head_sampling_consistency(self):
        ids = td.IdGenerator()
        sampler = td.HeadSampler(percent=10)
        gateway = td.Service("gateway", ids, sampler)
        orders = td.Service("orders", ids, sampler)
        # Head decision rides the header: downstream services always agree.
        sampled_id = "%032x" % 5    # 5 % 100 < 10 -> sampled
        dropped_id = "%032x" % 50   # 50 % 100 >= 10 -> dropped
        self.assertTrue(sampler.is_sampled(sampled_id))
        self.assertFalse(sampler.is_sampled(dropped_id))
        root = gateway.start_request("POST /checkout")
        child = gateway.call_downstream(orders, "create-order", root)
        self.assertEqual(root.context.trace_id, child.context.trace_id)
        self.assertEqual(root.context.sampled, child.context.sampled)
        self.assertEqual(root.context.span_id, child.parent_span_id)
        self.assertIsNone(root.parent_span_id)

    def test_tail_sampling_keeps_errors_and_slow_traces(self):
        tail = td.TailSampler(latency_threshold_ms=200)
        ids = td.IdGenerator()
        svc = td.Service("svc", ids, td.HeadSampler(100))
        slow = svc.start_request("slow-op")
        svc.finish(slow, duration_ms=250)
        fast = svc.start_request("fast-op")
        svc.finish(fast, duration_ms=20)
        failing = svc.start_request("failing-op")
        failing.record_error()
        svc.finish(failing, duration_ms=5)
        self.assertTrue(tail.should_keep([slow]))
        self.assertFalse(tail.should_keep([fast]))
        self.assertTrue(tail.should_keep([failing]))
        self.assertFalse(tail.should_keep([]))


if __name__ == "__main__":
    unittest.main()
