"""Contract pins for the v3-distributed track. The v3 folder holds only one
Protocol class (distributed_video_service.py, no implementation), so these tests
pin the declared surface and round-trip a fake defined in this file. The existing
v1 test_video_service.py is left as is."""
import importlib.util
import inspect
import os
import sys
import typing

_PATH = os.path.join(os.path.dirname(__file__), '..', '..', 'v3-distributed', 'distributed_video_service.py')
_spec = importlib.util.spec_from_file_location('distributed_video_service_v3', _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
DistributedVideoService = _module.DistributedVideoService


def public_members(protocol):
    return sorted(
        name for name, value in vars(protocol).items()
        if callable(value) and not name.startswith('_'))


def parameters(func):
    return [name for name in inspect.signature(func).parameters if name != 'self']


def test_protocol_declares_exactly_three_operations():
    assert getattr(DistributedVideoService, '_is_protocol', False) is True
    assert public_members(DistributedVideoService) == [
        'rebuild_manifest_index', 'replicate_hot_asset', 'resolve_ingest_region']


def test_operation_parameters_and_annotations():
    hints = typing.get_type_hints(DistributedVideoService.resolve_ingest_region)
    assert parameters(DistributedVideoService.resolve_ingest_region) == ['client_region']
    assert hints == {'client_region': str, 'return': str}

    hints = typing.get_type_hints(DistributedVideoService.replicate_hot_asset)
    assert parameters(DistributedVideoService.replicate_hot_asset) == ['video_id', 'target_region']
    assert hints == {'video_id': str, 'target_region': str, 'return': type(None)}

    hints = typing.get_type_hints(DistributedVideoService.rebuild_manifest_index)
    assert parameters(DistributedVideoService.rebuild_manifest_index) == ['region']
    assert hints == {'region': str, 'return': type(None)}


def test_protocol_methods_are_plain_sync_methods_with_no_defaults():
    for name in public_members(DistributedVideoService):
        func = vars(DistributedVideoService)[name]
        assert not isinstance(func, (staticmethod, classmethod)), name
        assert not inspect.iscoroutinefunction(func), name
        for pname, param in inspect.signature(func).parameters.items():
            assert param.kind == inspect.Parameter.POSITIONAL_OR_KEYWORD, (name, pname)
            assert param.default is inspect.Parameter.empty, (name, pname)


class FakeService:
    """Fake defined in this test, not production code: ingest goes to the
    client's region when it is known and otherwise to a default, and
    replication and index rebuilds are recorded per region."""

    known_regions = ('us-east', 'eu-west')

    def __init__(self):
        self.replicated = {}
        self.rebuilt = []

    def resolve_ingest_region(self, client_region):
        return client_region if client_region in self.known_regions else 'us-east'

    def replicate_hot_asset(self, video_id, target_region):
        self.replicated.setdefault(target_region, []).append(video_id)

    def rebuild_manifest_index(self, region):
        self.rebuilt.append(region)


def test_fake_implementation_routes_replicates_and_rebuilds():
    for name in public_members(DistributedVideoService):
        assert parameters(getattr(FakeService, name)) == parameters(getattr(DistributedVideoService, name)), name

    service = FakeService()

    assert service.resolve_ingest_region('eu-west') == 'eu-west'
    assert service.resolve_ingest_region('mars') == 'us-east'

    service.replicate_hot_asset('vid-1', 'eu-west')
    service.replicate_hot_asset('vid-2', 'eu-west')
    service.rebuild_manifest_index('eu-west')

    assert service.replicated == {'eu-west': ['vid-1', 'vid-2']}
    assert service.rebuilt == ['eu-west']
