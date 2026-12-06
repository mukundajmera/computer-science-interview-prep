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


va = _load("voice_assistant_v1", "../v1-basic/voice_assistant.py")


def make_orchestrator(llm=None, store=None, tts=None):
    return va.VoiceSessionOrchestrator(
        vad=va.SilenceVad(),
        asr=va.FakeAsrModel(),
        llm=llm if llm is not None else va.FakeLlmModel(),
        tts=tts if tts is not None else va.FakeTtsModel(),
        store=store)


class InterruptingTts(va.TtsModel):
    """Emits one chunk, then simulates the user barging in (once)."""

    def __init__(self, orchestrator_ref):
        self._ref = orchestrator_ref
        self._interrupted = False

    def synthesize(self, tokens):
        for token in tokens:
            yield "<audio:%s>" % token
            if not self._interrupted:
                self._interrupted = True
                self._ref["orchestrator"].barge_in("s1")


class FailingLlm(va.LlmModel):
    def generate(self, transcript, context):
        raise va.AssistantError("llm backend timeout")
        yield  # pragma: no cover - keeps this a generator function


class TestVoiceAssistantV1(unittest.TestCase):
    def test_main_path_utterance_to_streamed_audio(self):
        orchestrator = make_orchestrator()
        events = []
        events += orchestrator.process_audio_chunk("s1", "what time")
        events += orchestrator.process_audio_chunk("s1", "is it")
        self.assertEqual(["transcript_partial", "transcript_partial"],
                         [e.kind for e in events])
        events += orchestrator.process_audio_chunk("s1", None)  # endpoint
        kinds = [e.kind for e in events]
        self.assertEqual("transcript_final", kinds[2])
        self.assertEqual("what time is it", events[2].data)
        self.assertIn("audio_chunk", kinds)
        self.assertEqual("response_done", kinds[-1])
        audio = [e.data for e in events if e.kind == "audio_chunk"]
        self.assertEqual(["<audio:reply>", "<audio:1>", "<audio:to:>",
                          "<audio:what>", "<audio:time>", "<audio:is>",
                          "<audio:it>"], audio)

    def test_session_context_accumulates_completed_turns(self):
        store = va.SessionStore()
        orchestrator = make_orchestrator(store=store)
        orchestrator.process_audio_chunk("s1", "hello there")
        orchestrator.process_audio_chunk("s1", None)
        context = store.context("s1")
        self.assertEqual(2, len(context))  # user turn + assistant reply
        self.assertEqual("hello there", context[0])
        # Second turn: the fake LLM sees the prior context (reply 2).
        events = orchestrator.process_audio_chunk("s1", "next question")
        events += orchestrator.process_audio_chunk("s1", None)
        audio = [e.data for e in events if e.kind == "audio_chunk"]
        self.assertEqual("<audio:reply>", audio[0])
        self.assertEqual("<audio:2>", audio[1])

    def test_barge_in_cancels_inflight_response(self):
        ref = {}
        orchestrator = make_orchestrator(tts=InterruptingTts(ref))
        ref["orchestrator"] = orchestrator
        orchestrator.process_audio_chunk("s1", "tell me a story")
        events = orchestrator.process_audio_chunk("s1", None)
        kinds = [e.kind for e in events]
        self.assertEqual("response_cancelled", kinds[-1])
        # Exactly one audio chunk played before the interruption landed.
        self.assertEqual(1, kinds.count("audio_chunk"))
        # The cancelled turn never enters the conversation context.
        self.assertEqual([], orchestrator._store.context("s1"))
        # The session still answers the next utterance.
        orchestrator.process_audio_chunk("s1", "are you there")
        events = orchestrator.process_audio_chunk("s1", None)
        self.assertEqual("response_done", [e.kind for e in events][-1])

    def test_barge_in_between_utterances(self):
        orchestrator = make_orchestrator()
        event = orchestrator.barge_in("s1")
        self.assertEqual("response_cancelled", event.kind)

    def test_failure_path_llm_error_surfaces_and_session_recovers(self):
        orchestrator = make_orchestrator(llm=FailingLlm())
        orchestrator.process_audio_chunk("s1", "hello")
        events = orchestrator.process_audio_chunk("s1", None)
        errors = [e for e in events if e.kind == "error"]
        self.assertEqual(1, len(errors))
        self.assertIn("llm backend timeout", errors[0].data)
        self.assertNotIn("response_done", [e.kind for e in events])
        # The failed turn is not recorded; the session recovers.
        self.assertEqual([], orchestrator._store.context("s1"))
        healthy = make_orchestrator(store=orchestrator._store)
        healthy.process_audio_chunk("s1", "again")
        events = healthy.process_audio_chunk("s1", None)
        self.assertEqual("response_done", [e.kind for e in events][-1])

    def test_latency_budget_totals_500ms(self):
        # The design's table must add up to its TTFA budget.
        self.assertEqual(va.TTFA_BUDGET_MS, va.total_budget_ms())
        self.assertEqual(500, va.total_budget_ms())

    def test_endpoint_without_speech_emits_nothing(self):
        orchestrator = make_orchestrator()
        self.assertEqual([], orchestrator.process_audio_chunk("s1", None))

    def test_validation(self):
        orchestrator = make_orchestrator()
        with self.assertRaises(ValueError):
            orchestrator.process_audio_chunk("", "hello")
        with self.assertRaises(ValueError):
            orchestrator.barge_in("")


class LateInterruptingTts(va.TtsModel):
    """Barges in right after the LAST audio chunk was emitted."""

    def __init__(self, orchestrator_ref, session_id):
        self._ref = orchestrator_ref
        self._session_id = session_id

    def synthesize(self, tokens):
        for token in tokens:
            yield "<audio:%s>" % token
        self._ref["orchestrator"].barge_in(self._session_id)


class TestVoiceAssistantV1Sessions(unittest.TestCase):
    def test_partial_transcripts_are_per_session(self):
        orchestrator = make_orchestrator()
        orchestrator.process_audio_chunk("a", "hello")
        orchestrator.process_audio_chunk("b", "world")
        events = orchestrator.process_audio_chunk("a", None)
        self.assertEqual("hello", events[0].data)
        events = orchestrator.process_audio_chunk("b", None)
        self.assertEqual("world", events[0].data)

    def test_own_barge_in_and_own_endpoint_clear_that_sessions_partials(self):
        orchestrator = make_orchestrator()
        orchestrator.process_audio_chunk("a", "stale words")
        orchestrator.barge_in("a")
        self.assertEqual([], orchestrator.process_audio_chunk("a", None))
        orchestrator.process_audio_chunk("a", "fresh")
        events = orchestrator.process_audio_chunk("a", None)
        self.assertEqual("fresh", events[0].data)
        self.assertEqual([], orchestrator.process_audio_chunk("a", None))

    def test_barge_in_of_one_session_does_not_clear_or_cancel_another(self):
        orchestrator = make_orchestrator()
        orchestrator.process_audio_chunk("a", "keep this")
        orchestrator.barge_in("b")
        events = orchestrator.process_audio_chunk("a", None)
        self.assertEqual(("transcript_final", "keep this"), (events[0].kind, events[0].data))
        self.assertEqual("response_done", events[-1].kind)

    def test_barge_in_of_another_session_mid_response_does_not_cancel(self):
        ref = {}

        class OtherSessionInterrupts(va.TtsModel):
            def synthesize(self, tokens):
                for token in tokens:
                    yield "<audio:%s>" % token
                    ref["orchestrator"].barge_in("b")

        orchestrator = make_orchestrator(tts=OtherSessionInterrupts())
        ref["orchestrator"] = orchestrator
        orchestrator.process_audio_chunk("a", "hi")
        events = orchestrator.process_audio_chunk("a", None)
        self.assertEqual("response_done", events[-1].kind)
        self.assertEqual(2, len(orchestrator._store.context("a")))

    def test_barge_in_of_another_session_does_not_move_a_known_sessions_epoch(self):
        ref = {}

        class OtherSessionInterrupts(va.TtsModel):
            def synthesize(self, tokens):
                for token in tokens:
                    yield "<audio:%s>" % token
                    ref["orchestrator"].barge_in("b")

        orchestrator = make_orchestrator(tts=OtherSessionInterrupts())
        ref["orchestrator"] = orchestrator
        orchestrator.barge_in("a")
        orchestrator.barge_in("b")
        orchestrator.process_audio_chunk("a", "hi")
        events = orchestrator.process_audio_chunk("a", None)
        self.assertEqual("response_done", events[-1].kind)
        self.assertEqual(2, len(orchestrator._store.context("a")))

    def test_a_second_barge_in_of_the_same_session_still_cancels_the_response(self):
        ref = {}
        orchestrator = make_orchestrator(tts=InterruptingTts(ref))
        ref["orchestrator"] = orchestrator
        orchestrator.barge_in("s1")
        orchestrator.process_audio_chunk("s1", "hi")
        events = orchestrator.process_audio_chunk("s1", None)
        self.assertEqual("response_cancelled", events[-1].kind)
        self.assertEqual([], orchestrator._store.context("s1"))

    def test_barge_in_after_the_last_chunk_cancels_the_response(self):
        ref = {}
        orchestrator = make_orchestrator(tts=LateInterruptingTts(ref, "s1"))
        ref["orchestrator"] = orchestrator
        orchestrator.process_audio_chunk("s1", "hi")
        events = orchestrator.process_audio_chunk("s1", None)
        self.assertEqual("response_cancelled", events[-1].kind)
        self.assertNotIn("response_done", [e.kind for e in events])
        # Fake reply is "reply 1 to: hi" = 4 chunks, all emitted before the cancel is seen.
        self.assertEqual(4, [e.kind for e in events].count("audio_chunk"))
        self.assertEqual([], orchestrator._store.context("s1"))


if __name__ == '__main__':
    unittest.main()
