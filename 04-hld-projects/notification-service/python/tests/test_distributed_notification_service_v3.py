"""Tests for the v3-distributed track: GlobalLoadBalancer, RegionHealth,
DistributedNotificationService and BulkNotificationProcessor."""
import enum
import importlib.util
import os
import sys

import pytest

MODULE_PATH = os.path.join(
    os.path.dirname(__file__), '..', 'v3-distributed', 'distributed_notification_service.py')


def _fresh_module():
    spec = importlib.util.spec_from_file_location(
        'distributed_notification_service_under_test', MODULE_PATH)
    return importlib.util.module_from_spec(spec), spec


def test_module_imports_on_its_own():
    # The module uses Enum (DeliveryMode, ContentionPolicy). It used to raise
    # NameError on a plain import because Enum was never imported.
    module, spec = _fresh_module()
    spec.loader.exec_module(module)
    assert module.DeliveryMode.__mro__[1] is enum.Enum
    assert module.ContentionPolicy.__mro__[1] is enum.Enum


def _load():
    module, spec = _fresh_module()
    spec.loader.exec_module(module)
    return module


_v3 = _load()
BulkNotificationProcessor = _v3.BulkNotificationProcessor
BulkNotificationRequest = _v3.BulkNotificationRequest
BulkResult = _v3.BulkResult
DistributedNotificationService = _v3.DistributedNotificationService
GlobalLoadBalancer = _v3.GlobalLoadBalancer
RegionHealth = _v3.RegionHealth
RegionalNotificationService = _v3.RegionalNotificationService
DeliveryMode = _v3.DeliveryMode
ContentionPolicy = _v3.ContentionPolicy


class FakeRegion(RegionalNotificationService):
    """Regional service double that records what it was asked."""

    def __init__(self, region):
        self.region = region
        self.sent = []
        self.stored = {}
        self.status_calls = 0

    def send(self, request):
        self.sent.append(request)
        return {'notification_id': f"{self.region}-n{len(self.sent)}", 'status': 'queued'}

    def get_status(self, notification_id):
        self.status_calls += 1
        return self.stored.get(notification_id)

    def get_region(self):
        return self.region


def balancer():
    return GlobalLoadBalancer({
        "eu": ["eu-west-1", "us-east-1"],
        "ap": ["ap-south-1", "eu-west-1", "us-east-1"],
    })


class TestRegionHealth:
    def test_unhealthy_only_after_three_consecutive_failures(self):
        health = RegionHealth(region="eu-west-1")

        health.update(False)
        health.update(False)
        assert health.is_healthy() is True
        health.update(False)
        assert health.is_healthy() is False
        assert health.consecutive_failures == 3

    def test_success_resets_counter_and_restores_health(self):
        health = RegionHealth(region="eu-west-1")
        for _ in range(3):
            health.update(False)

        health.update(True)

        assert health.is_healthy() is True
        assert health.consecutive_failures == 0


class TestGlobalLoadBalancer:
    def test_picks_first_preference_and_defaults_for_unknown_region(self):
        lb = balancer()

        assert lb.get_best_region("eu") == "eu-west-1"
        assert lb.get_best_region("ap") == "ap-south-1"
        assert lb.get_best_region("mars") == "us-east-1"

    def test_skips_region_after_three_failures_and_recovers_on_success(self):
        lb = balancer()
        lb.update_health("eu-west-1", False)
        lb.update_health("eu-west-1", False)
        assert lb.get_best_region("eu") == "eu-west-1"

        lb.update_health("eu-west-1", False)
        assert lb.get_best_region("eu") == "us-east-1"

        lb.update_health("eu-west-1", True)
        assert lb.get_best_region("eu") == "eu-west-1"

    def test_success_between_failures_keeps_region_healthy(self):
        lb = balancer()
        for healthy in (False, False, True, False, False):
            lb.update_health("eu-west-1", healthy)

        assert lb.get_best_region("eu") == "eu-west-1"

    def test_falls_back_to_first_preference_when_all_regions_down(self):
        lb = balancer()
        for region in ("eu-west-1", "us-east-1"):
            for _ in range(3):
                lb.update_health(region, False)

        assert lb.get_best_region("eu") == "eu-west-1"

    def test_healthy_regions_lists_only_healthy_tracked_regions(self):
        lb = balancer()
        lb.update_health("eu-west-1", True)
        for _ in range(3):
            lb.update_health("us-east-1", False)

        assert lb.get_healthy_regions() == {"eu-west-1"}


class TestDistributedNotificationService:
    def make(self, local="us-east-1"):
        eu = FakeRegion("eu-west-1")
        us = FakeRegion("us-east-1")
        lb = balancer()
        service = DistributedNotificationService(
            local, {"eu-west-1": eu, "us-east-1": us}, lb)
        return service, eu, us, lb

    def test_send_routes_to_best_healthy_region_and_returns_its_response(self):
        service, eu, us, lb = self.make()

        first = service.send({'user_id': 'alice'}, "eu")
        assert first['notification_id'] == "eu-west-1-n1"
        assert eu.sent == [{'user_id': 'alice'}]
        assert us.sent == []

        for _ in range(3):
            lb.update_health("eu-west-1", False)
        second = service.send({'user_id': 'bob'}, "eu")
        assert second['notification_id'] == "us-east-1-n1"
        assert us.sent == [{'user_id': 'bob'}]
        assert len(eu.sent) == 1

    def test_get_status_prefers_local_region_without_fan_out(self):
        service, eu, us, _ = self.make(local="us-east-1")
        us.stored["n1"] = {'status': 'delivered'}

        assert service.get_status("n1") == {'status': 'delivered'}
        assert us.status_calls == 1
        assert eu.status_calls == 0

    def test_get_status_fans_out_to_other_regions_and_returns_none_when_unknown(self):
        service, eu, us, _ = self.make(local="us-east-1")
        eu.stored["n2"] = {'status': 'queued'}

        assert service.get_status("n2") == {'status': 'queued'}
        assert us.status_calls == 1
        assert eu.status_calls == 1

        assert service.get_status("missing") is None
        assert us.status_calls == 2
        assert eu.status_calls == 2


class RecordingService:
    def __init__(self, failing_user=None):
        self.requests = []
        self.failing_user = failing_user

    def send(self, request):
        self.requests.append(request)
        if request['user_id'] == self.failing_user:
            raise RuntimeError("boom")
        return {'notification_id': f"id-{request['user_id']}"}


class TestBulkNotificationProcessor:
    def test_sends_every_user_across_batches_and_counts_failures(self):
        recorder = RecordingService(failing_user="u3")
        processor = BulkNotificationProcessor(recorder, worker_count=2, batch_size=2)
        bulk = BulkNotificationRequest(
            user_ids=["u1", "u2", "u3", "u4", "u5"], template_id="promo-template",
            channel="push", priority="low", variables={"promo": "x"})

        result = processor.process_bulk(bulk)
        processor.shutdown()

        assert result == BulkResult(total=5, sent=4, failed=1)
        assert sorted(r['user_id'] for r in recorder.requests) == ["u1", "u2", "u3", "u4", "u5"]
        for sent in recorder.requests:
            assert sent['template_id'] == "promo-template"
            assert sent['channel'] == "push"
            assert sent['priority'] == "low"
            assert sent['variables'] == {"promo": "x"}

    def test_no_users_returns_zero_counts(self):
        recorder = RecordingService()
        processor = BulkNotificationProcessor(recorder, worker_count=2, batch_size=10)

        result = processor.process_bulk(BulkNotificationRequest(
            user_ids=[], template_id="t", channel="email", priority="normal"))
        processor.shutdown()

        assert result == BulkResult(total=0, sent=0, failed=0)
        assert recorder.requests == []

    def test_all_failures_are_counted(self):
        class AlwaysFails:
            def send(self, request):
                raise ValueError("down")

        processor = BulkNotificationProcessor(AlwaysFails(), worker_count=1, batch_size=1)

        result = processor.process_bulk(BulkNotificationRequest(
            user_ids=["a", "b", "c"], template_id="t", channel="email", priority="normal"))
        processor.shutdown()

        assert result == BulkResult(total=3, sent=0, failed=3)


class TestPatternHookEnums:
    def test_delivery_modes_and_contention_policies_are_defined_by_name(self):
        assert [m.name for m in DeliveryMode] == [
            "POLLING", "LONG_POLLING", "SSE", "WEBSOCKET"]
        assert [p.name for p in ContentionPolicy] == [
            "OPTIMISTIC", "PESSIMISTIC", "SERIAL_QUEUE", "DISTRIBUTED_LOCK"]
        assert DeliveryMode("SSE") is DeliveryMode.SSE

    def test_values_equal_names_and_unknown_values_are_rejected(self):
        assert all(m.value == m.name for m in DeliveryMode)
        assert all(p.value == p.name for p in ContentionPolicy)
        with pytest.raises(ValueError):
            DeliveryMode("WEBRTC")
        with pytest.raises(ValueError):
            ContentionPolicy("NONE")
