import threading
import time
import os
import sys

import pytest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-extended')))

from base62_v3 import encode, decode, permute_id, unpermute_id, DEFAULT_FEISTEL_KEY
from pastebin_service_v3 import AliasConflict, KeyBlockAllocator, PastebinService


def _padded_link(paste_id, key=DEFAULT_FEISTEL_KEY):
    link = encode(permute_id(paste_id, key))
    return "0" * (7 - len(link)) + link


# ---------------------------------------------------------------------------
# v2 parity tests: same scenarios as tests/test_pastebin_service_v2.py
# (which includes the v1 scenarios), run against v3.
# ---------------------------------------------------------------------------

def test_base62_encoding_integrity():
    assert encode(0) == '0'
    assert encode(1) == '1'
    assert encode(10) == 'a'
    assert encode(36) == 'A'
    assert encode(61) == 'Z'
    assert encode(62) == '10'

    # Bijective check
    test_nums = [0, 1, 62, 1000, 1000000000]
    for num in test_nums:
        assert decode(encode(num)) == num

def test_create_and_get_paste():
    service = PastebinService()
    content = "Hello, Pastebin!"
    ip = "127.0.0.1"

    short_link = service.create_paste(content, ip)
    assert short_link is not None
    assert len(short_link) >= 7

    retrieved = service.get_paste(short_link)
    assert retrieved == content

def test_expiration_ttl_handling():
    service = PastebinService()
    content = "Ephemeral content"
    ip = "127.0.0.2"

    short_link = service.create_paste(content, ip, ttl_seconds=1)
    assert short_link is not None

    # Immediately accessible
    assert service.get_paste(short_link) == content

    # Wait for expiration
    time.sleep(1.1)

    # Passive expiration on read
    assert service.get_paste(short_link) is None

def test_rate_limiter_exceeded():
    # Capacity 2, fill rate 0.5/sec
    service = PastebinService(capacity=2, fill_rate=0.5)
    ip = "127.0.0.3"

    link1 = service.create_paste("1", ip)
    link2 = service.create_paste("2", ip)
    link3 = service.create_paste("3", ip)

    assert link1 is not None
    assert link2 is not None
    assert link3 is None  # Should be rate limited

def test_batch_ttl_cleanup_sweep():
    service = PastebinService()
    ip = "127.0.0.4"

    link1 = service.create_paste("Persist", ip)
    link2 = service.create_paste("Die1", ip, ttl_seconds=1)
    link3 = service.create_paste("Die2", ip, ttl_seconds=1)

    assert link1 is not None
    assert link2 is not None
    assert link3 is not None

    # Before expiration
    assert service.sweep_expired_pastes() == 0

    time.sleep(1.1)

    # Sweeper should clean up expired pastes
    assert service.sweep_expired_pastes() == 2

    # Links should be gone
    assert service.get_paste(link2) is None
    assert service.get_paste(link3) is None
    # Persistent link remains
    assert service.get_paste(link1) == "Persist"

def test_burn_after_reading_single_read():
    service = PastebinService()
    link = service.create_paste("secret", "127.0.0.10", burn_after_reading=True)
    assert link is not None

    assert service.get_paste(link) == "secret", "first reader receives the content"
    assert service.get_paste(link) is None, "paste is gone after one read"

def test_burn_after_reading_concurrent_single_winner():
    service = PastebinService()
    link = service.create_paste("one-time", "127.0.0.11", burn_after_reading=True)

    barrier = threading.Barrier(8)
    results = []

    def reader():
        barrier.wait()
        results.append(service.get_paste(link))

    threads = [threading.Thread(target=reader) for _ in range(8)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()

    assert results.count("one-time") == 1, "exactly one concurrent reader wins"
    assert results.count(None) == 7

def test_burn_after_reading_never_cached():
    service = PastebinService()
    link = service.create_paste("no-cache", "127.0.0.12", burn_after_reading=True)
    service.get_paste(link)

    assert link not in service.read_cache, "burned pastes must not linger in the cache"

def test_read_cache_absorbs_repeat_reads():
    service = PastebinService()
    link = service.create_paste("viral", "127.0.0.13")

    assert service.get_paste(link) == "viral"   # miss, fills cache
    assert service.get_paste(link) == "viral"   # hit
    assert service.get_paste(link) == "viral"   # hit

    assert service.read_cache_misses == 1
    assert service.read_cache_hits == 2

def test_read_cache_entries_expire():
    service = PastebinService(read_cache_ttl_seconds=0.1)
    link = service.create_paste("brief", "127.0.0.14")

    service.get_paste(link)  # miss
    time.sleep(0.15)
    service.get_paste(link)  # stale cache entry -> miss again

    assert service.read_cache_misses == 2
    assert service.read_cache_hits == 0

def test_sweep_purges_read_cache():
    service = PastebinService()
    link = service.create_paste("cached-die", "127.0.0.15", ttl_seconds=1)
    service.get_paste(link)  # fills cache
    assert link in service.read_cache

    time.sleep(1.1)
    assert service.sweep_expired_pastes() == 1
    assert link not in service.read_cache, "swept pastes leave no cache residue"

def test_key_block_allocator_hands_out_unique_ids():
    allocator = KeyBlockAllocator(start_id=1000, block_size=4)
    ids = [allocator.next_id() for _ in range(9)]

    assert len(set(ids)) == 9, "every id is unique across blocks"
    assert allocator.blocks_allocated == 3, "4+4+1 ids span three blocks"
    assert min(ids) >= 1000

def test_key_block_allocator_exhaustion_is_loud():
    allocator = KeyBlockAllocator(start_id=5000, block_size=2, max_blocks=1)
    service = PastebinService(key_allocator=allocator)

    link1 = service.create_paste("a", "127.0.0.16")
    link2 = service.create_paste("b", "127.0.0.16")
    assert link1 is not None and link2 is not None
    assert link1 != link2

    try:
        service.create_paste("c", "127.0.0.16")
        raised = False
    except RuntimeError as e:
        raised = "KeyPoolExhausted" in str(e)
    assert raised, "exhausted key pool must raise, never silently collide"

# ---------------------------------------------------------------------------
# v3-only tests: one or more per improvement.
# ---------------------------------------------------------------------------

# Improvement #1: unpredictable short links (PITFALLS.md #5).

def test_feistel_permutation_roundtrip():
    for paste_id in [0, 1, 2, 62, 1000, 1000000000, 2147483647, 4294967295]:
        assert unpermute_id(permute_id(paste_id)) == paste_id
    # A different key re-shuffles the space.
    assert permute_id(1000000000, key=0xDEADBEEF) != permute_id(1000000000)

def test_generated_links_unique_over_sequence():
    service = PastebinService(capacity=1000, fill_rate=1000.0)
    links = set()
    for i in range(200):
        link = service.create_paste("paste %d" % i, "127.0.0.20")
        assert link is not None
        links.add(link)
    assert len(links) == 200, "obfuscation preserves KGS uniqueness"

def test_consecutive_ids_produce_unrelated_links():
    links = [_padded_link(1000000000 + i) for i in range(100)]
    assert len(set(links)) == 100
    for a, b in zip(links, links[1:]):
        differing = sum(1 for x, y in zip(a, b) if x != y)
        assert differing >= 3, "consecutive ids do not produce adjacent links"
    # And none of them is the trivially predictable base62 of the raw id.
    assert _padded_link(1000000000) != "0" * (7 - len(encode(1000000000))) + encode(1000000000)

# Improvement #2: paste size cap (PITFALLS.md #4).

def test_oversized_rejected_before_token_or_key_spent():
    service = PastebinService(capacity=1, fill_rate=0.001, max_paste_bytes=16)
    with pytest.raises(ValueError):
        service.create_paste("x" * 17, "127.0.0.21")

    assert service.rejected_oversized == 1
    assert not service.metadata_store, "oversized paste never stored"
    # The rate-limit token was NOT spent on the rejected paste.
    assert service.create_paste("ok", "127.0.0.21") is not None

def test_size_cap_is_byte_exact():
    service = PastebinService(max_paste_bytes=16)
    # 16 bytes of multibyte content pass; 18 bytes fail (bytes, not chars).
    assert service.create_paste("é" * 8, "127.0.0.22") is not None
    with pytest.raises(ValueError):
        service.create_paste("é" * 9, "127.0.0.22")
    assert service.rejected_oversized == 1

# Improvement #3: custom aliases (FOLLOW-UPS.md Variant B).

def test_custom_alias_roundtrip():
    service = PastebinService()
    link = service.create_paste("aliased content", "127.0.0.23", custom_alias="my-paste")
    assert link == "my-paste"
    assert service.get_paste("my-paste") == "aliased content"

def test_duplicate_alias_conflict_keeps_original():
    service = PastebinService()
    service.create_paste("first", "127.0.0.24", custom_alias="taken")
    with pytest.raises(AliasConflict):
        service.create_paste("second", "127.0.0.24", custom_alias="taken")
    assert service.get_paste("taken") == "first", "conflict never overwrites"

def test_alias_colliding_with_generated_link_is_skipped():
    service = PastebinService()
    # The alias create consumes id 1000000000 for bookkeeping, so the
    # first generated draw is 1000000001: squat on exactly its link.
    blocked = _padded_link(1000000001)
    service.create_paste("squatter", "127.0.0.25", custom_alias=blocked)
    generated = service.create_paste("generated", "127.0.0.25")
    assert generated is not None
    assert generated == _padded_link(1000000002), "allocator skips links taken by aliases"
    assert service.get_paste(blocked) == "squatter"
    assert service.get_paste(generated) == "generated"

def test_invalid_alias_rejected_without_storing():
    service = PastebinService()
    for bad in ["", "a", "has space", "x" * 65, "unicode-é"]:
        with pytest.raises(ValueError):
            service.create_paste("content", "127.0.0.26", custom_alias=bad)
    assert not service.metadata_store

def test_alias_with_trailing_newline_rejected():
    # Round-2 review fix: "$"-anchored matching would let "abc\n"
    # through and disagree with the Java suite; fullmatch rejects it.
    service = PastebinService()
    with pytest.raises(ValueError):
        service.create_paste("content", "127.0.0.28", custom_alias="abc\n")
    assert not service.metadata_store
    # The clean alias still works as its own key.
    assert service.create_paste("content", "127.0.0.28", custom_alias="abc") == "abc"
    assert service.get_paste("abc") == "content"

def test_alias_pastes_keep_ttl_and_burn_semantics():
    service = PastebinService()
    link = service.create_paste("one-time-alias", "127.0.0.27",
                                burn_after_reading=True, custom_alias="burn-me")
    assert service.get_paste(link) == "one-time-alias"
    assert service.get_paste(link) is None, "burned alias paste is gone after one read"
