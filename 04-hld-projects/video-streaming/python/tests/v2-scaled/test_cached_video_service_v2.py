"""Contract pins for the v2-scaled track. The v2 folder holds only three Protocol
classes (cached_video_service.py, no implementation), so these tests pin the
declared surface and round-trip fakes defined in this file. The existing v1
test_video_service.py is left as is."""
import importlib.util
import inspect
import os
import sys
import typing

_PATH = os.path.join(os.path.dirname(__file__), '..', '..', 'v2-scaled', 'cached_video_service.py')
_spec = importlib.util.spec_from_file_location('cached_video_service_v2', _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
ProcessingOrchestrator = _module.ProcessingOrchestrator
UploadPartRegistry = _module.UploadPartRegistry
ManifestReadinessStore = _module.ManifestReadinessStore


def public_members(protocol):
    return sorted(
        name for name, value in vars(protocol).items()
        if callable(value) and not name.startswith('_'))


def parameters(func):
    return [name for name in inspect.signature(func).parameters if name != 'self']


def test_processing_orchestrator_protocol_surface():
    assert getattr(ProcessingOrchestrator, '_is_protocol', False) is True
    assert public_members(ProcessingOrchestrator) == [
        'enqueue_variant_jobs', 'mark_failed', 'mark_variant_ready']

    hints = typing.get_type_hints(ProcessingOrchestrator.enqueue_variant_jobs)
    assert parameters(ProcessingOrchestrator.enqueue_variant_jobs) == ['video_id']
    assert hints == {'video_id': str, 'return': type(None)}

    hints = typing.get_type_hints(ProcessingOrchestrator.mark_variant_ready)
    assert parameters(ProcessingOrchestrator.mark_variant_ready) == ['video_id', 'variant']
    assert hints == {'video_id': str, 'variant': str, 'return': type(None)}

    hints = typing.get_type_hints(ProcessingOrchestrator.mark_failed)
    assert parameters(ProcessingOrchestrator.mark_failed) == ['video_id', 'reason']
    assert hints == {'video_id': str, 'reason': str, 'return': type(None)}


def test_upload_part_registry_protocol_surface():
    assert getattr(UploadPartRegistry, '_is_protocol', False) is True
    assert public_members(UploadPartRegistry) == ['has_all_parts', 'record_part']

    hints = typing.get_type_hints(UploadPartRegistry.record_part)
    assert parameters(UploadPartRegistry.record_part) == ['session_id', 'part_number', 'etag']
    assert hints == {'session_id': str, 'part_number': int, 'etag': str, 'return': type(None)}

    hints = typing.get_type_hints(UploadPartRegistry.has_all_parts)
    assert parameters(UploadPartRegistry.has_all_parts) == ['session_id', 'expected_parts']
    assert hints == {'session_id': str, 'expected_parts': int, 'return': bool}


def test_manifest_readiness_store_protocol_surface():
    assert getattr(ManifestReadinessStore, '_is_protocol', False) is True
    assert public_members(ManifestReadinessStore) == ['get_state', 'set_state']

    hints = typing.get_type_hints(ManifestReadinessStore.get_state)
    assert parameters(ManifestReadinessStore.get_state) == ['video_id']
    assert hints == {'video_id': str, 'return': str}

    hints = typing.get_type_hints(ManifestReadinessStore.set_state)
    assert parameters(ManifestReadinessStore.set_state) == ['video_id', 'state']
    assert hints == {'video_id': str, 'state': str, 'return': type(None)}


def test_protocol_methods_are_plain_sync_methods_with_no_defaults():
    for protocol in (ProcessingOrchestrator, UploadPartRegistry, ManifestReadinessStore):
        for name in public_members(protocol):
            func = vars(protocol)[name]
            assert not isinstance(func, (staticmethod, classmethod)), name
            assert not inspect.iscoroutinefunction(func), name
            for pname, param in inspect.signature(func).parameters.items():
                assert param.kind == inspect.Parameter.POSITIONAL_OR_KEYWORD, (name, pname)
                assert param.default is inspect.Parameter.empty, (name, pname)


class FakeRegistry:
    """Fake defined in this test, not production code."""

    def __init__(self):
        self.parts = {}

    def record_part(self, session_id, part_number, etag):
        self.parts.setdefault(session_id, {})[part_number] = etag

    def has_all_parts(self, session_id, expected_parts):
        seen = self.parts.get(session_id)
        if seen is None:
            return False
        return all(i in seen for i in range(1, expected_parts + 1))


class FakeStore:
    """Fake defined in this test, not production code."""

    def __init__(self):
        self.states = {}

    def get_state(self, video_id):
        return self.states.get(video_id, 'UNKNOWN')

    def set_state(self, video_id, state):
        self.states[video_id] = state


class FakeOrchestrator:
    """Fake defined in this test, not production code."""

    def __init__(self, store):
        self.store = store
        self.queued = []
        self.ready = set()

    def enqueue_variant_jobs(self, video_id):
        self.queued.append(video_id)
        self.store.set_state(video_id, 'PROCESSING')

    def mark_variant_ready(self, video_id, variant):
        self.ready.add(video_id + '/' + variant)
        self.store.set_state(video_id, 'READY')

    def mark_failed(self, video_id, reason):
        self.store.set_state(video_id, 'FAILED')


def test_fakes_match_protocol_signatures():
    for protocol, fake in ((ProcessingOrchestrator, FakeOrchestrator),
                           (UploadPartRegistry, FakeRegistry),
                           (ManifestReadinessStore, FakeStore)):
        for name in public_members(protocol):
            assert parameters(getattr(fake, name)) == parameters(getattr(protocol, name)), name


def test_fake_registry_reports_all_parts_only_when_every_part_is_recorded():
    registry = FakeRegistry()

    assert registry.has_all_parts('s1', 2) is False
    registry.record_part('s1', 1, 'etag-1')
    assert registry.has_all_parts('s1', 2) is False
    registry.record_part('s1', 2, 'etag-2')
    assert registry.has_all_parts('s1', 2) is True
    # another session is unaffected, and re-recording a part keeps the count
    assert registry.has_all_parts('s2', 1) is False
    registry.record_part('s1', 2, 'etag-2b')
    assert registry.has_all_parts('s1', 2) is True


def test_fake_orchestrator_drives_readiness_store():
    store = FakeStore()
    orchestrator = FakeOrchestrator(store)

    assert store.get_state('v1') == 'UNKNOWN'
    orchestrator.enqueue_variant_jobs('v1')
    assert store.get_state('v1') == 'PROCESSING'
    orchestrator.mark_variant_ready('v1', '720p')
    assert store.get_state('v1') == 'READY'
    assert 'v1/720p' in orchestrator.ready

    orchestrator.enqueue_variant_jobs('v2')
    orchestrator.mark_failed('v2', 'transcode error')
    assert store.get_state('v2') == 'FAILED'
    assert store.get_state('v1') == 'READY'
    assert orchestrator.queued == ['v1', 'v2']
