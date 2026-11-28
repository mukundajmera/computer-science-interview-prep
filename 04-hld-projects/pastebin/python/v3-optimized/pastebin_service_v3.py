"""
v3-optimized pastebin service.

Improvements over v2-extended (each has dedicated tests):

1. Unpredictable short links (PITFALLS.md #5 sequential/predictable
   ids): KGS-allocated ids pass through the keyed 32-bit Feistel
   permutation in base62_v3 before encoding. The permutation is
   bijective, so uniqueness still comes from the KeyBlockAllocator
   alone - but consecutive ids produce unrelated-looking links and the
   service cannot be scraped by incrementing the URL. If a generated
   link ever collides with a taken custom alias (improvement #3), the
   allocator advances to the next id instead of failing or
   overwriting.

2. Paste size cap (PITFALLS.md #4 unbounded paste sizes): create_paste
   rejects content larger than max_paste_bytes (default 10 MB, the
   doc's gateway limit) with ValueError BEFORE a rate-limit token or a
   key is spent, counted in rejected_oversized; oversized pastes never
   reach the stores.

3. Custom aliases (FOLLOW-UPS.md Variant B): create_paste accepts
   custom_alias. Aliases are validated (2-64 chars of [0-9A-Za-z_-])
   and must be unique across aliases AND generated links - a collision
   raises AliasConflict (409-style) instead of silently overwriting.
   Aliases live in the same metadata store, so the read path, TTL,
   burn-after-reading and the hot-key cache all work unchanged.

Notes: the Feistel domain is 32-bit, so KGS ids must stay below 2^32
(about 3.29 billion pastes past the allocator's 1e9 start); an id past
the ceiling raises ValueError from permute_id. An AliasConflict is
raised after the request's rate-limit token is consumed - conflicts
are client errors, but they still cost the request.
"""

import re
import time
from typing import Optional

from base62_v3 import DEFAULT_FEISTEL_KEY, encode, permute_id
from pastebin_service_v2 import KeyBlockAllocator, PasteMetadata
from pastebin_service_v2 import PastebinService as PastebinServiceV2

DEFAULT_MAX_PASTE_BYTES = 10 * 1024 * 1024  # PITFALLS.md #4 gateway limit
ALIAS_PATTERN = re.compile(r"^[0-9A-Za-z_-]{2,64}$")
MAX_LINK_ALLOCATION_ATTEMPTS = 100


class AliasConflict(ValueError):
    """409-style: the requested custom alias is already taken."""


class PastebinService(PastebinServiceV2):
    """v2 behavior plus link obfuscation (1), a size cap (2) and custom
    aliases (3)."""

    def __init__(self, *args, max_paste_bytes: int = DEFAULT_MAX_PASTE_BYTES,
                 feistel_key: int = DEFAULT_FEISTEL_KEY, **kwargs):
        super().__init__(*args, **kwargs)
        if max_paste_bytes < 1:
            raise ValueError("max_paste_bytes must be positive")
        self.max_paste_bytes = max_paste_bytes
        self.feistel_key = feistel_key
        self.rejected_oversized = 0

    def _allocate_short_link_locked(self):
        """Draw the next KGS id, permute it (improvement #1) and encode;
        skip the rare link that collides with a taken alias. Caller must
        hold self.lock."""
        for _ in range(MAX_LINK_ALLOCATION_ATTEMPTS):
            paste_id = self.key_allocator.next_id()  # raises KeyPoolExhausted when dry
            short_link = encode(permute_id(paste_id, self.feistel_key))
            while len(short_link) < 7:
                short_link = "0" + short_link
            if short_link not in self.metadata_store:
                return paste_id, short_link
        raise RuntimeError("could not allocate a free short link")

    def create_paste(self, content: str, ip_address: str, ttl_seconds: Optional[int] = None,
                     burn_after_reading: bool = False, custom_alias: Optional[str] = None) -> Optional[str]:
        # Improvement #2: reject oversized BEFORE a token or key is spent
        # (the doc's 413-at-the-gateway behavior).
        if len(content.encode("utf-8")) > self.max_paste_bytes:
            self.rejected_oversized += 1
            raise ValueError("paste exceeds max_paste_bytes (%d)" % self.max_paste_bytes)
        # Improvement #3: alias format is deterministic, so validate it
        # before spending a token too.
        # fullmatch, not match: "$" would still allow a trailing "\n".
        if custom_alias is not None and not ALIAS_PATTERN.fullmatch(custom_alias):
            raise ValueError("invalid custom alias: %r" % (custom_alias,))

        limiter = self._get_limiter(ip_address)
        if not limiter.consume():
            return None  # Rate limit exceeded

        with self.lock:
            if custom_alias is not None:
                if custom_alias in self.metadata_store:
                    raise AliasConflict("custom alias already taken: %r" % (custom_alias,))
                paste_id = self.key_allocator.next_id()  # ids stay KGS-issued for bookkeeping
                short_link = custom_alias
            else:
                paste_id, short_link = self._allocate_short_link_locked()

            now = time.time()
            expires_at = now + ttl_seconds if ttl_seconds is not None else None
            metadata = PasteMetadata(
                id=paste_id,
                short_link=short_link,
                created_at=now,
                expires_at=expires_at,
                burn_after_reading=burn_after_reading,
            )
            self.metadata_store[short_link] = metadata
            self.blob_store[short_link] = content
            return short_link
