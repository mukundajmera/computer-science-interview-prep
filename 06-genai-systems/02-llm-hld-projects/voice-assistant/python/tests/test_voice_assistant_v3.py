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


va = _load("voice_assistant_v3", "../v3-optimized/voice_assistant.py")


class CountingLlm(va.LlmModel):
    """Streams fixed tokens and counts how many it has produced."""

    def __init__(self, tokens):
        self._tokens = tokens
        self.produced = 0

    def generate(self, transcript, context):
        for token in self._tokens:
            self.produced += 1
            yield token


class MarkingTts(va.TtsModel):
    """Fake TTS that records the LLM's token count at each audio chunk."""

    def __init__(self, llm):
        self._llm = llm
        self.seen = []

    def synthesize(self, tokens):
        for clause in tokens:
            self.seen.append(self._llm.produced)
            yield "<audio:%s>" % clause


def run(tokens, max_words=4):
    llm = CountingLlm(tokens)
    tts = MarkingTts(llm)
    orchestrator = va.VoiceSessionOrchestrator(
        vad=va.SilenceVad(), asr=va.FakeAsrModel(), llm=llm, tts=tts,
        max_clause_words=max_words)
    orchestrator.process_audio_chunk("s1", "q")
    events = orchestrator.process_audio_chunk("s1", None)
    return events, tts, orchestrator


class TestVoiceAssistantV3(unittest.TestCase):
    def test_clause_chunks_split_on_punctuation_and_the_word_cap(self):
        self.assertEqual(["Sure,", "I can help.", "What next?"],
                         list(va.clause_chunks(iter(["Sure,", "I", "can", "help.", "What", "next?"]), 4)))
        self.assertEqual(["a b", "c d", "e"],
                         list(va.clause_chunks(iter(["a", "b", "c", "d", "e"]), 2)))
        self.assertEqual([], list(va.clause_chunks(iter([]), 3)))

    def test_first_audio_comes_after_the_first_clause_not_the_whole_reply(self):
        events, tts, _ = run(["Sure,", "I", "can", "help.", "Anything", "else?"])
        self.assertEqual(["<audio:Sure,>", "<audio:I can help.>", "<audio:Anything else?>"],
                         [e.data for e in events if e.kind == "audio_chunk"])
        self.assertEqual([1, 4, 6], tts.seen)

    def test_the_completed_reply_is_stored_as_the_joined_clauses(self):
        _, _, orchestrator = run(["Sure,", "I", "can", "help."])
        self.assertEqual(["q", "Sure, I can help."], orchestrator._store.context("s1"))

    def test_a_failure_mid_stream_surfaces_and_stores_nothing(self):
        class Breaking(va.LlmModel):
            def generate(self, transcript, context):
                yield "Sure,"
                raise va.AssistantError("llm stream dropped")

        orchestrator = va.VoiceSessionOrchestrator(
            vad=va.SilenceVad(), asr=va.FakeAsrModel(), llm=Breaking(), tts=va.FakeTtsModel())
        orchestrator.process_audio_chunk("s1", "q")
        events = orchestrator.process_audio_chunk("s1", None)
        self.assertEqual(["transcript_final", "audio_chunk", "error"], [e.kind for e in events])
        self.assertEqual([], orchestrator._store.context("s1"))

    def test_clause_size_validation_and_default(self):
        with self.assertRaises(ValueError):
            list(va.clause_chunks(iter(["a"]), 0))
        with self.assertRaises(ValueError):
            va.VoiceSessionOrchestrator(va.SilenceVad(), va.FakeAsrModel(),
                                        va.FakeLlmModel(), va.FakeTtsModel(), max_clause_words=0)
        events, tts, _ = run(["a", "b", "c", "d", "e"], max_words=4)
        self.assertEqual([4, 5], tts.seen)
        self.assertEqual(["a", "b", "c"], list(va.clause_chunks(iter(["a", "b", "c"]), 1)))
        _, tts, _ = run(["a", "b"], max_words=1)
        self.assertEqual([1, 2], tts.seen)

    def test_the_default_clause_size_is_four_words(self):
        orchestrator = va.VoiceSessionOrchestrator(
            vad=va.SilenceVad(), asr=va.FakeAsrModel(),
            llm=CountingLlm(["a", "b", "c", "d", "e"]), tts=va.FakeTtsModel())
        orchestrator.process_audio_chunk("s1", "q")
        events = orchestrator.process_audio_chunk("s1", None)
        self.assertEqual(["<audio:a b c d>", "<audio:e>"],
                         [e.data for e in events if e.kind == "audio_chunk"])

    def test_every_boundary_mark_ends_a_clause(self):
        for mark in (",", ".", ";", ":", "?", "!"):
            tokens = ["a" + mark, "b", "c"]
            self.assertEqual(["a" + mark, "b c"], list(va.clause_chunks(iter(tokens), 9)), mark)
        self.assertEqual(["a-b c"], [" ".join(["a-b", "c"])])
        self.assertEqual(["a-b c d"], list(va.clause_chunks(iter(["a-b", "c", "d"]), 9)))


if __name__ == "__main__":
    unittest.main()
