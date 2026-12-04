"""Tests for the v3-distributed DistributedTicketingService with in-test fakes
for the router, waiting-room queue, event repository and orchestrator. The
existing multi-version test_ticketing_platform.py is left as is."""
import importlib.util
import os
import sys

_PATH = os.path.join(os.path.dirname(__file__), '..', 'v3-distributed', 'distributed_ticketing_service.py')
_spec = importlib.util.spec_from_file_location('distributed_ticketing_service_v3', _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
DistributedTicketingService = _module.DistributedTicketingService
RegionPlan = _module.RegionPlan


class FakeRouter:
    def __init__(self, write_regions=None):
        self.read_calls = []
        self.write_calls = []
        self.write_regions = write_regions or {}

    def read_region(self, user_region, event_id):
        self.read_calls.append((user_region, event_id))
        return 'read-for-' + user_region

    def write_region(self, event_id):
        self.write_calls.append(event_id)
        return self.write_regions.get(event_id, 'us-east-1')


class FakeQueue:
    def __init__(self):
        self.calls = []

    def enqueue(self, user_id, event_id):
        self.calls.append(('enqueue', user_id, event_id))
        return 'token'

    def check_status(self, token_id):
        self.calls.append(('check_status', token_id))
        return 'waiting'


class FakeRepo:
    def __init__(self, result=None):
        self.searches = []
        self.result = result if result is not None else []

    def search(self, region, city, page, page_size):
        self.searches.append((region, city, page, page_size))
        return self.result


class FakeOrchestrator:
    def __init__(self):
        self.creates = []

    def create(self, region, event_id, hold_id, payment_token, idempotency_key):
        self.creates.append((region, event_id, hold_id, payment_token, idempotency_key))
        return 'booking-%d' % len(self.creates)


def make(router=None, queue=None, repo=None, orchestrator=None):
    return DistributedTicketingService(
        router or FakeRouter(), queue or FakeQueue(),
        repo or FakeRepo(), orchestrator or FakeOrchestrator())


def test_search_routes_read_region_with_wildcard_event_and_passes_query_through():
    router, repo = FakeRouter(), FakeRepo([{'id': 'evt1'}])

    found = make(router=router, repo=repo).search_events_global('eu', 'Berlin', 2, 25)

    assert found is repo.result
    assert router.read_calls == [('eu', '*')]
    assert repo.searches == [('read-for-eu', 'Berlin', 2, 25)]
    assert router.write_calls == []


def test_search_returns_empty_list_when_repository_has_no_matches():
    repo = FakeRepo()

    assert make(repo=repo).search_events_global('ap', 'Nowhere', 0, 10) == []
    assert len(repo.searches) == 1


def test_create_booking_routes_to_write_region_and_keeps_argument_order():
    router = FakeRouter({'evt9': 'ap-northeast-1'})
    orchestrator = FakeOrchestrator()

    booking = make(router=router, orchestrator=orchestrator).create_booking_global(
        'evt9', 'hold-1', 'tok-1', 'idem-1')

    assert booking == 'booking-1'
    assert router.write_calls == ['evt9']
    assert router.read_calls == []
    assert orchestrator.creates == [('ap-northeast-1', 'evt9', 'hold-1', 'tok-1', 'idem-1')]


def test_region_plan_uses_write_region_as_primary_then_fixed_read_regions():
    plan = make(router=FakeRouter({'evt1': 'us-west-2'})).region_plan('evt1')

    assert isinstance(plan, RegionPlan)
    assert plan.event_id == 'evt1'
    assert plan.primary_region == 'us-west-2'
    assert plan.read_regions == ['us-west-2', 'eu-west-1', 'ap-northeast-1']


def test_region_plan_lists_primary_twice_when_primary_is_a_fixed_read_region():
    plan = make(router=FakeRouter({'evt2': 'eu-west-1'})).region_plan('evt2')

    # Pinned as current behavior: no de-duplication of read regions.
    assert plan.read_regions == ['eu-west-1', 'eu-west-1', 'ap-northeast-1']


def test_waiting_room_queue_is_stored_but_never_used_by_any_operation():
    queue = FakeQueue()
    service = make(queue=queue)

    service.search_events_global('eu', 'Berlin', 0, 10)
    service.create_booking_global('evt1', 'h', 't', 'i')
    service.region_plan('evt1')

    # Pinned as current behavior: the wait_queue dependency is unused.
    assert service.wait_queue is queue
    assert queue.calls == []


def test_protocols_keep_their_operations_and_are_plain_methods():
    import inspect
    expected = {
        'RegionRouter': ['read_region', 'write_region'],
        'WaitingRoomQueue': ['check_status', 'enqueue'],
        'EventRepositoryGlobal': ['search'],
        'BookingOrchestrator': ['create'],
    }
    for name, methods in expected.items():
        protocol = getattr(_module, name)
        assert getattr(protocol, '_is_protocol', False) is True, name
        names = sorted(n for n, v in vars(protocol).items() if callable(v) and not n.startswith('_'))
        assert names == methods, name
        for method_name in methods:
            assert not isinstance(inspect.getattr_static(protocol, method_name), staticmethod), (name, method_name)
            assert not inspect.iscoroutinefunction(getattr(protocol, method_name)), (name, method_name)

