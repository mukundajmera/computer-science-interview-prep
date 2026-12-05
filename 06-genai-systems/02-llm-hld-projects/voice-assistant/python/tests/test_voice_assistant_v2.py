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


va = _load("voice_assistant_v2", "../v2-extended/voice_assistant.py")


class InterruptAfterTts(va.TtsModel):
    """Plays `played` chunks, then the user barges in before the next one."""

    def __init__(self, ref, played):
        self._ref = ref
        self._played = played

    def synthesize(self, tokens):
        for count, token in enumerate(tokens):
            if count == self._played:
                self._ref["orchestrator"].barge_in("s1")
            yield "<audio:%s>" % token


def make(played=None):
    ref = {}
    tts = va.FakeTtsModel() if played is None else InterruptAfterTts(ref, played)
    ref["orchestrator"] = va.VoiceSessionOrchestrator(
        vad=va.SilenceVad(), asr=va.FakeAsrModel(), llm=va.FakeLlmModel(),
        tts=tts, store=va.SessionStore())
    return ref["orchestrator"]


def say(orchestrator, text):
    orchestrator.process_audio_chunk("s1", text)
    return orchestrator.process_audio_chunk("s1", None)


class TestVoiceAssistantV2(unittest.TestCase):
    def test_interrupted_reply_keeps_only_the_played_words(self):
        orchestrator = make(played=2)
        events = say(orchestrator, "hi there")
        self.assertEqual(["transcript_final", "audio_chunk", "audio_chunk",
                          "response_cancelled"], [e.kind for e in events])
        self.assertEqual(["hi there", "reply 1 [interrupted]"],
                         orchestrator._store.context("s1"))

    def test_interrupted_before_any_audio_keeps_the_marker_only(self):
        orchestrator = make(played=0)
        say(orchestrator, "hi")
        self.assertEqual(["hi", "[interrupted]"], orchestrator._store.context("s1"))

    def test_completed_reply_is_stored_in_full_without_a_marker(self):
        orchestrator = make()
        events = say(orchestrator, "hi")
        self.assertEqual("response_done", events[-1].kind)
        self.assertEqual(["hi", "reply 1 to: hi"], orchestrator._store.context("s1"))

    def test_the_next_turn_after_an_interruption_sees_a_full_pair(self):
        orchestrator = make(played=2)
        say(orchestrator, "first")
        say(orchestrator, "second")
        # The fake model numbers a reply by the stored pairs: 1, then 2.
        self.assertEqual(["first", "reply 1 [interrupted]", "second", "reply 2 [interrupted]"],
                         orchestrator._store.context("s1"))

    def test_a_failed_reply_stores_nothing(self):
        class Failing(va.LlmModel):
            def generate(self, transcript, context):
                raise va.AssistantError("llm backend timeout")
                yield  # pragma: no cover

        orchestrator = va.VoiceSessionOrchestrator(
            vad=va.SilenceVad(), asr=va.FakeAsrModel(), llm=Failing(),
            tts=va.FakeTtsModel(), store=va.SessionStore())
        events = say(orchestrator, "hi")
        self.assertEqual(["transcript_final", "error"], [e.kind for e in events])
        self.assertEqual([], orchestrator._store.context("s1"))


if __name__ == "__main__":
    unittest.main()
