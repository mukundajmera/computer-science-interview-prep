"""Tests for the file-system v3-optimized track (permissions, metadata group, job tracker, upload sessions)."""
import importlib.util
import os
import sys
from datetime import datetime, timedelta

import pytest

_FOLDER = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v3-optimized"))
_BARE = ("file_system_entry", "file", "directory", "file_system", "metadata", "permission", "search_criteria")


def _load_bare():
    """Import the v3 modules under their bare names, then put sys.modules back as it was."""
    saved = {n: sys.modules.pop(n) for n in _BARE if n in sys.modules}
    sys.path.insert(0, _FOLDER)
    try:
        mods = {n: importlib.import_module(n) for n in _BARE}
    finally:
        sys.path.remove(_FOLDER)
        for n in _BARE:
            sys.modules.pop(n, None)
        sys.modules.update(saved)
    return mods


def _load_file(name, alias):
    spec = importlib.util.spec_from_file_location(alias, os.path.join(_FOLDER, name + ".py"))
    module = importlib.util.module_from_spec(spec)
    sys.modules[alias] = module
    spec.loader.exec_module(module)
    return module


_M = _load_bare()
FileSystem = _M["file_system"].FileSystem
File = _M["file"].File
Permission = _M["permission"].Permission
PermissionSet = _M["permission"].PermissionSet
Metadata = _M["metadata"].Metadata
SearchCriteria = _M["search_criteria"].SearchCriteria
_JOBS = _load_file("long_running_job_tracker", "fs_v3_job_tracker")
_UPLOADS = _load_file("upload_session_coordinator", "fs_v3_upload_coordinator")


@pytest.fixture
def fs():
    FileSystem.reset_instance()
    yield FileSystem.get_instance()
    FileSystem.reset_instance()


# ---- file system core (same code as v2, pinned for the v3 folder) ----

def test_v3_copy_and_move_keep_content(fs):
    fs.create_file("/a.txt", "one")
    assert fs.copy("/a.txt", "/b.txt")
    assert fs.move("/b.txt", "/c.txt")
    assert fs.read_file("/c.txt") == "one"
    assert not fs.exists("/b.txt")


def test_v3_copy_into_itself_and_onto_existing_names_fail(fs):
    fs.create_directory("/parent/child")
    fs.create_file("/x.txt", "x")
    fs.create_file("/y.txt", "y")
    assert not fs.copy("/parent", "/parent/child/copy")
    assert not fs.copy("/x.txt", "/y.txt")
    assert fs.read_file("/y.txt") == "y"


def test_v3_find_by_extension_and_name(fs):
    fs.create_file("/d/one.txt", "1")
    fs.create_file("/d/two.md", "2")
    assert [f.name for f in fs.find_by_extension("/", "txt")] == ["one.txt"]
    assert sorted(e.name for e in fs.find_by_name("/", "t*")) == ["two.md"]


def test_v3_search_criteria_filters_by_size_and_type():
    crit = SearchCriteria().with_extension("txt").with_size_range(2, 4)
    assert crit.matches(File("a.txt", "123"))
    assert not crit.matches(File("a.txt", "1"))
    assert not crit.matches(File("a.md", "123"))


# ---- permissions ----

def test_v3_permission_from_octal_decodes_each_bit():
    assert str(Permission.from_octal(7)) == "rwx"
    assert str(Permission.from_octal(6)) == "rw-"
    assert str(Permission.from_octal(4)) == "r--"
    assert str(Permission.from_octal(0)) == "---"


def test_v3_permission_octal_round_trips_for_every_value():
    for value in range(8):
        assert Permission.from_octal(value).to_octal() == value


def test_v3_permission_rejects_out_of_range_octal():
    with pytest.raises(ValueError):
        Permission.from_octal(8)
    with pytest.raises(ValueError):
        Permission.from_octal(-1)


def test_v3_permission_setters_change_only_their_bit_and_copy_is_independent():
    p = Permission(True, True, False)
    clone = p.copy()
    p.set_execute(True)
    p.set_write(False)
    assert str(p) == "r-x"
    assert str(clone) == "rw-"


def test_v3_permission_set_defaults_to_755():
    ps = PermissionSet()
    assert str(ps) == "rwxr-xr-x"


def test_v3_permission_set_set_mode_splits_digits():
    ps = PermissionSet()
    ps.set_mode(640)
    assert str(ps.owner) == "rw-"
    assert str(ps.group) == "r--"
    assert str(ps.others) == "---"


def test_v3_permission_set_mode_with_a_digit_above_seven_raises():
    ps = PermissionSet()
    with pytest.raises(ValueError):
        ps.set_mode(789)


def test_v3_permission_set_copy_is_deep():
    ps = PermissionSet(7, 5, 5)
    clone = ps.copy()
    ps.set_mode(0)
    assert str(clone) == "rwxr-xr-x"


# ---- metadata ----

def test_v3_metadata_has_a_default_group_and_copy_keeps_it():
    meta = Metadata("alice")
    assert meta.group == "users"
    meta.group = "staff"
    clone = meta.copy()
    assert clone.group == "staff"
    assert clone.owner == "alice"


# ---- job tracker ----

def _tracker():
    return _JOBS.LongRunningJobTracker()


def test_v3_job_submit_is_idempotent_per_key():
    t = _tracker()
    first = t.submit_job("k1", _JOBS.JobType.THUMBNAIL_GEN, "blob://a")
    second = t.submit_job("k1", _JOBS.JobType.THUMBNAIL_GEN, "blob://other")
    assert first == second
    assert t.queue_depth("file-slow") == 1


def test_v3_job_claim_marks_running_and_empties_the_queue():
    t = _tracker()
    jid = t.submit_job("k1", _JOBS.JobType.THUMBNAIL_GEN, "blob://a")
    rec = t.claim_next("w1", "file-slow", 30)
    assert rec.job_id == jid
    assert rec.status == _JOBS.JobStatus.RUNNING
    assert rec.claimed_by == "w1"
    assert t.claim_next("w2", "file-slow", 30) is None


def test_v3_job_heartbeat_from_another_worker_is_rejected():
    t = _tracker()
    jid = t.submit_job("k1", _JOBS.JobType.THUMBNAIL_GEN, "blob://a")
    t.claim_next("w1", "file-slow", 30)
    t.heartbeat(jid, "w1")
    with pytest.raises(ValueError):
        t.heartbeat(jid, "w2")


def test_v3_job_retryable_failure_requeues_and_limit_goes_to_dead_letter():
    t = _tracker()
    jid = t.submit_job("k1", _JOBS.JobType.THUMBNAIL_GEN, "blob://a")
    rec = t.get_job(jid)
    rec.max_attempts = 2
    t.claim_next("w1", "file-slow", 30)
    t.mark_failed(jid, "E1", retryable=True)
    assert rec.status == _JOBS.JobStatus.QUEUED
    assert t.queue_depth("file-slow") == 1
    t.claim_next("w1", "file-slow", 30)
    t.mark_failed(jid, "E1", retryable=True)
    assert rec.status == _JOBS.JobStatus.DEAD_LETTER
    assert t.queue_depth("file-slow") == 0


def test_v3_job_non_retryable_failure_goes_straight_to_dead_letter():
    t = _tracker()
    jid = t.submit_job("k1", _JOBS.JobType.THUMBNAIL_GEN, "blob://a")
    t.mark_failed(jid, "BAD", retryable=False)
    assert t.get_job(jid).status == _JOBS.JobStatus.DEAD_LETTER
    assert t.get_job(jid).dead_letter_reason == "retry-limit-or-non-retryable"


def test_v3_job_success_records_the_result():
    t = _tracker()
    jid = t.submit_job("k1", _JOBS.JobType.THUMBNAIL_GEN, "blob://a")
    t.mark_succeeded(jid, "blob://thumb")
    rec = t.get_job(jid)
    assert rec.status == _JOBS.JobStatus.SUCCEEDED
    assert rec.result_ref == "blob://thumb"


def test_v3_job_timed_out_claims_are_requeued():
    t = _tracker()
    jid = t.submit_job("k1", _JOBS.JobType.THUMBNAIL_GEN, "blob://a")
    t.claim_next("w1", "file-slow", 10)
    assert t.retry_timed_out_claims(datetime.utcnow()) == 0
    assert t.retry_timed_out_claims(datetime.utcnow() + timedelta(seconds=60)) == 1
    assert t.get_job(jid).claimed_by == ""
    assert t.queue_depth("file-slow") == 1


def test_v3_unknown_job_raises():
    with pytest.raises(ValueError):
        _tracker().mark_succeeded("missing", "x")


def test_v3_job_type_virus_scan_and_metadata_extract_are_the_same_member():
    # Pinned as current behavior: two enum members share the value "file-fast", so Python makes one an alias of the other.
    assert _JOBS.JobType.METADATA_EXTRACT is _JOBS.JobType.VIRUS_SCAN
    assert [m.name for m in _JOBS.JobType] == ["VIRUS_SCAN", "THUMBNAIL_GEN"]


# ---- upload sessions ----

def _session(c, chunks=3):
    return c.start_session("u1", "docs/a.bin", 250, 100, ["h%d" % i for i in range(chunks)])


def test_v3_upload_progress_and_missing_chunks():
    c = _UPLOADS.UploadSessionCoordinator()
    sid = _session(c)
    c.mark_chunk_uploaded(sid, 0, "h0", "e0")
    c.mark_chunk_uploaded(sid, 2, "h2", "e2")
    assert c.list_missing_chunks(sid) == [1]
    prog = c.get_session_progress(sid)
    assert (prog.uploaded_chunks, prog.total_chunks, prog.uploaded_bytes) == (2, 3, 200)


def test_v3_upload_bytes_are_capped_at_the_total_size():
    c = _UPLOADS.UploadSessionCoordinator()
    sid = _session(c)
    for i in range(3):
        c.mark_chunk_uploaded(sid, i, "h%d" % i, "e%d" % i)
    assert c.get_session_progress(sid).uploaded_bytes == 250


def test_v3_upload_finalize_needs_every_chunk():
    c = _UPLOADS.UploadSessionCoordinator()
    sid = _session(c, chunks=2)
    c.mark_chunk_uploaded(sid, 0, "h0", "e0")
    assert not c.can_finalize(sid)
    with pytest.raises(ValueError):
        c.finalize_session(sid)
    c.mark_chunk_uploaded(sid, 1, "h1", "e1")
    assert c.finalize_session(sid) == "blob://u1/docs/a.bin"


def test_v3_upload_instruction_sets_uploading_and_last_chunk_sets_ready():
    c = _UPLOADS.UploadSessionCoordinator()
    sid = _session(c, chunks=1)
    inst = c.get_chunk_upload_instruction(sid, 0)
    assert inst.upload_url.endswith("/%s/0" % sid)
    assert c._sessions[sid].status == _UPLOADS.UploadSessionStatus.UPLOADING
    c.mark_chunk_uploaded(sid, 0, "h0", "e0")
    assert c._sessions[sid].status == _UPLOADS.UploadSessionStatus.READY_TO_FINALIZE


def test_v3_upload_abort_and_expiry():
    c = _UPLOADS.UploadSessionCoordinator()
    a = _session(c)
    b = _session(c)
    c.abort_session(a, "user cancelled")
    assert c._sessions[a].failure_reason == "user cancelled"
    later = datetime.utcnow() + timedelta(hours=25)
    assert c.expire_sessions(later) == 1
    assert c._sessions[b].status == _UPLOADS.UploadSessionStatus.EXPIRED
    assert c._sessions[a].status == _UPLOADS.UploadSessionStatus.FAILED


def test_v3_unknown_upload_session_raises():
    with pytest.raises(ValueError):
        _UPLOADS.UploadSessionCoordinator().can_finalize("missing")
