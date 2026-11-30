import importlib.util
import os
import sys
import unittest


def _load(name, relpath):
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(os.path.dirname(__file__), relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v3 = _load("copilot_v3", "../v3-optimized/copilot_v3.py")


def typing_run(client, text, start_ms, interval_ms):
    """Type `text` one char per interval, flushing after each keystroke."""
    shown = []
    for index, char in enumerate(text):
        now = start_ms + index * interval_ms
        client.keystroke(char, now)
        ghost = client.flush(now)
        if ghost is not None:
            shown.append(ghost)
    return shown


class TestCopilotV3(unittest.TestCase):
    def test_debouncer_suppresses_keystroke_bursts(self):
        # Measurable difference, exact counts: a 5-keystroke burst within
        # the window costs one server call, not five.
        calls = []

        def server(prefix):
            calls.append(prefix)
            return "completion-for:" + prefix[-1]

        client = v3.CopilotClient(server)
        typing_run(client, "abcde", start_ms=0, interval_ms=10)
        self.assertEqual(0, client.server_calls)  # still inside the window
        ghost = client.flush(10 * 4 + v3.DEBOUNCE_MIN_MS)  # quiet period
        self.assertEqual("completion-for:e", ghost)
        self.assertEqual(1, client.server_calls)
        self.assertEqual(["abcde"], calls)
        self.assertEqual(4, client.debouncer.suppressed)

    def test_debounce_window_must_stay_within_design_range(self):
        v3.Debouncer(30)
        v3.Debouncer(50)
        with self.assertRaises(ValueError):
            v3.Debouncer(300)  # the trade-off table's rejected alternative

    def test_prefix_tree_cache_answers_continued_typing(self):
        # Cache holds completion for "def f():\n    " = "return True".
        # Typing "r", "re", "ret" continues through it: zero roundtrips,
        # while an exact-hash cache (v1) would miss on every keystroke.
        calls = []

        def server(prefix):
            calls.append(prefix)
            return "return True"

        client = v3.CopilotClient(server)
        base = "def f():\n    "
        for index, char in enumerate(base):
            client.keystroke(char, index * 10)
        ghost = client.flush(len(base) * 10 + v3.DEBOUNCE_MIN_MS)
        self.assertEqual("return True", ghost)
        self.assertEqual(1, client.server_calls)

        for index, char in enumerate("ret"):
            client.keystroke(char, 1000 + index * 10)
            ghost = client.flush(1000 + index * 10 + v3.DEBOUNCE_MIN_MS)
            self.assertIsNotNone(ghost)
        self.assertEqual(1, client.server_calls)  # unchanged
        self.assertEqual(3, client.cache.hits)

    def test_cache_miss_when_typing_diverges_from_completion(self):
        cache = v3.PrefixTreeCache()
        cache.put("ab", "xyz")
        self.assertIsNone(cache.lookup("abq"))  # diverged from "xyz"
        self.assertEqual(0, cache.hits)
        self.assertEqual("yz", cache.lookup("abx"))  # still on "xyz"
        self.assertEqual(1, cache.hits)
        self.assertEqual("xyz", cache.lookup("ab"))  # exact prefix

    def test_cache_is_bounded_with_lru_eviction(self):
        cache = v3.PrefixTreeCache(capacity=2)
        cache.put("a", "1")
        cache.put("b", "2")
        cache.lookup("a")  # touch "a"; "b" is now oldest
        cache.put("c", "3")
        self.assertIsNone(cache.lookup("b"))
        self.assertEqual("1", cache.lookup("a"))

    def test_graceful_degradation_when_server_has_nothing(self):
        client = v3.CopilotClient(lambda prefix: None)
        client.keystroke("x", 0)
        self.assertIsNone(client.flush(v3.DEBOUNCE_MIN_MS))
        self.assertEqual(1, client.server_calls)


if __name__ == '__main__':
    unittest.main()
