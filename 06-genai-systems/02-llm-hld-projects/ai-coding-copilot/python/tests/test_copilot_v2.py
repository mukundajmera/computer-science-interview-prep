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


v2 = _load("copilot_v2", "../v2-extended/copilot_v2.py")


def make_service(fast_models=None, rich_models=None, safety=None):
    ranker = v2.ContextRanker()
    safety = safety if safety is not None else v2.SafetyPipeline()
    store = v2.ConversationStore()
    feedback = v2.FeedbackService()
    service = v2.DualPathCopilotService(
        fast_models=[v2.FakeCompletionModel("codestral")] if fast_models is None
        else fast_models,
        rich_models=[v2.FakeChatModel("gpt-4o")] if rich_models is None
        else rich_models,
        ranker=ranker, safety=safety, store=store, feedback=feedback)
    return service, feedback, store


class TestCopilotV2(unittest.TestCase):
    def test_latency_budget_table_sums_to_300ms(self):
        self.assertEqual(v2.LATENCY_BUDGET_MS, v2.total_latency_budget_ms())
        self.assertEqual(300, v2.total_latency_budget_ms())

    def test_inline_completion_main_path(self):
        service, feedback, _ = make_service()
        completion = service.inline_completion(
            "def is_ready(x):\n    ", "\n", chunks=[])
        self.assertEqual("    return True", completion)
        self.assertEqual(1, feedback.shown)
        service.feedback.record_accepted(completion)
        self.assertEqual(len(completion), feedback.keystrokes_saved)
        self.assertEqual(1.0, feedback.acceptance_rate())

    def test_context_ranker_weights_and_budget_split(self):
        ranker = v2.ContextRanker()
        chunk = v2.ContextChunk("models.py", "class User: pass",
                                import_distance=1.0, edit_recency=0.5,
                                type_overlap=0.0, path_similarity=0.5)
        self.assertAlmostEqual(0.4 * 1.0 + 0.3 * 0.5 + 0.2 * 0.0 + 0.1 * 0.5,
                               ranker.score(chunk))
        # Related budget is 30% of 4000 = 1200 estimated tokens.
        big = v2.ContextChunk("big.py", "x " * 1300, import_distance=1.0)
        fits = v2.ContextChunk("small.py", "y " * 100, import_distance=0.9)
        selected = ranker.select([big, fits])
        self.assertEqual(["small.py"], [c.path for c in selected])

    def test_fast_fallback_chain_then_show_nothing(self):
        down = v2.FakeCompletionModel("codestral", available=False)
        backup = v2.FakeCompletionModel("gpt-4o-mini", output="    return 1")
        service, _, _ = make_service(fast_models=[down, backup])
        self.assertEqual("    return 1", service.inline_completion("p", "s"))
        self.assertEqual(1, backup.calls)
        # DESIGN: "Codestral -> GPT-4o-mini -> timeout (show nothing)".
        both_down = make_service(fast_models=[
            v2.FakeCompletionModel("codestral", available=False),
            v2.FakeCompletionModel("gpt-4o-mini", available=False)])[0]
        self.assertIsNone(both_down.inline_completion("p", "s"))

    def test_pre_send_sanitization_redacts_secrets(self):
        model = v2.FakeCompletionModel("codestral")
        service, _, _ = make_service(fast_models=[model])
        service.inline_completion(
            'key = "sk-abc12345"  # password = "hunter2"\n', "")
        self.assertNotIn("sk-abc12345", model.last_context)
        self.assertNotIn("hunter2", model.last_context)
        self.assertIn("<redacted>", model.last_context)

    def test_post_generation_safety_blocks_eval(self):
        model = v2.FakeCompletionModel("codestral", output="eval(user_input)")
        service, feedback, _ = make_service(fast_models=[model])
        self.assertIsNone(service.inline_completion("p", "s"))
        self.assertEqual(0, feedback.shown)  # blocked suggestions never shown
        self.assertEqual(1, service.safety.blocked)

    def test_license_check_blocks_verbatim_snippet(self):
        snippet = "def copyrighted(x):\n" + "    x += 1\n" * 60
        safety = v2.SafetyPipeline(licensed_snippets=[snippet])
        model = v2.FakeCompletionModel("codestral", output=snippet)
        service, _, _ = make_service(fast_models=[model], safety=safety)
        self.assertIsNone(service.inline_completion("p", "s"))

    def test_chat_streams_and_saves_history(self):
        service, _, store = make_service()
        chunks = list(service.chat("c1", "how do I sort a list?"))
        self.assertEqual(4, len(chunks))
        self.assertFalse(chunks[0]["degraded"])
        self.assertEqual(["how do I sort a list?", "Here is the answer."],
                         store.load("c1"))

    def test_rich_fallback_marks_degraded(self):
        primary = v2.FakeChatModel("gpt-4o", available=False)
        backup = v2.FakeChatModel("claude-3.5")
        service, _, _ = make_service(rich_models=[primary, backup])
        chunks = list(service.chat("c1", "question"))
        self.assertTrue(chunks[0]["degraded"])
        self.assertEqual(1, backup.calls)

    def test_chat_context_budget_enforced(self):
        service, _, _ = make_service()
        with self.assertRaises(ValueError):
            service.chat("c1", "word " * (v2.CHAT_CONTEXT_TOKEN_BUDGET + 1))


if __name__ == '__main__':
    unittest.main()
