"""
v3 base62 encoding plus key obfuscation (PITFALLS.md #5).

The base62 encoding itself is v2's (re-exported for parity). The v3
addition: KGS-allocated ids pass through a keyed 32-bit Feistel
permutation before encoding. A Feistel network is bijective for ANY
round function, so uniqueness still comes from the KeyBlockAllocator
alone - but consecutive ids produce unrelated-looking links, and the
service can no longer be scraped by incrementing the URL. The
permutation is keyed: changing the key re-shuffles the whole key space.
"""

from base62_v2 import decode, encode  # re-exported; encoding is v2's

MASK32 = 0xFFFFFFFF
MASK16 = 0xFFFF
ROUNDS = 4
DEFAULT_FEISTEL_KEY = 0x5F3759DF


def _round_function(half: int, subkey: int) -> int:
    """Mixing function for one Feistel round. It need not be invertible
    (the network structure provides invertibility). 4 rounds of this
    multiply-xor-shift mix decorrelate consecutive ids: measured over
    100k consecutive pairs, padded links differ in 2 to 6 of their 7
    positions (the test suite pins >= 3 over a fixed 100-id window)."""
    x = (half * 0x9E3779B1 + subkey) & MASK32
    x ^= x >> 13
    x = (x * 0x85EBCA6B) & MASK32
    x ^= x >> 16
    return x & MASK16


def _subkey(key: int, round_index: int) -> int:
    return ((key >> (round_index * 8)) ^ (0x9E3779B1 * (round_index + 1))) & MASK32


def permute_id(paste_id: int, key: int = DEFAULT_FEISTEL_KEY) -> int:
    """Bijection over 32-bit ids (the KGS id space)."""
    if not 0 <= paste_id <= MASK32:
        raise ValueError("paste id out of 32-bit range: %r" % (paste_id,))
    left = (paste_id >> 16) & MASK16
    right = paste_id & MASK16
    for round_index in range(ROUNDS):
        left, right = right, left ^ _round_function(right, _subkey(key, round_index))
    return ((left << 16) | right) & MASK32


def unpermute_id(permuted: int, key: int = DEFAULT_FEISTEL_KEY) -> int:
    """Exact inverse of permute_id (rounds in reverse order)."""
    if not 0 <= permuted <= MASK32:
        raise ValueError("permuted id out of 32-bit range: %r" % (permuted,))
    left = (permuted >> 16) & MASK16
    right = permuted & MASK16
    for round_index in reversed(range(ROUNDS)):
        left, right = right ^ _round_function(left, _subkey(key, round_index)), left
    return ((left << 16) | right) & MASK32
