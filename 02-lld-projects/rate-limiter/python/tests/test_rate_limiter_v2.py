"""
Tests for the v2-extended track of rate-limiter (Python).

Pinned as current behavior (DEFECT, reported in the PR body): v2-extended
cannot deliver its own feature. rate_limit_config.py, rate_limiter.py and
token_bucket.py in v2-extended are byte-identical copies of the v1 files
(their docstrings still say "V1 Basic"), while sliding_window_log.py and
rate_limiter_factory.py import names that only exist in the intended v2
config (RateLimitAlgorithm, ClientState, window_size_ms, max_requests) and
call a two-argument RateLimiter constructor the v1 copy does not have. As a
result both v2-specific modules fail to import. These tests pin that state;
when v2 is fixed they fail and should be replaced with real
SlidingWindowLog tests.
"""
import importlib
import os
import sys
import unittest

V2_PATH = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-extended'))
RL_MODULES = ['rate_limit_config', 'token_bucket', 'rate_limiter',
              'sliding_window_log', 'sliding_window_counter',
              'weighted_permit_gate', 'rate_limiter_factory']


def purge_and_path():
    while V2_PATH in sys.path:
        sys.path.remove(V2_PATH)
    sys.path.insert(0, V2_PATH)
    for name in RL_MODULES:
        sys.modules.pop(name, None)


class TestV2BrokenImports(unittest.TestCase):
    def setUp(self):
        purge_and_path()

    def test_sliding_window_log_does_not_import(self):
        # Pinned as current behavior: ImportError because the v1-copied
        # rate_limit_config has no RateLimitAlgorithm.
        with self.assertRaises(ImportError):
            importlib.import_module('sliding_window_log')

    def test_factory_does_not_import(self):
        with self.assertRaises(ImportError):
            importlib.import_module('rate_limiter_factory')

    def test_v1_copied_modules_still_import(self):
        # The v1 copies inside v2-extended import and behave like v1.
        config_mod = importlib.import_module('rate_limit_config')
        limiter_mod = importlib.import_module('rate_limiter')

        config = config_mod.RateLimitConfig.per_second(2)
        limiter = limiter_mod.RateLimiter(config)
        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertFalse(limiter.allow_request("c1").allowed)

    def test_v2_config_has_no_sliding_window_fields(self):
        # Pinned as current behavior: the copied config lacks
        # window_size_ms and max_requests, which SlidingWindowLog needs.
        config_mod = importlib.import_module('rate_limit_config')
        config = config_mod.RateLimitConfig.per_second(1)
        self.assertFalse(hasattr(config, 'window_size_ms'))
        self.assertFalse(hasattr(config, 'max_requests'))
        self.assertFalse(hasattr(config_mod, 'RateLimitAlgorithm'))
        self.assertFalse(hasattr(config_mod, 'ClientState'))


if __name__ == '__main__':
    unittest.main()
