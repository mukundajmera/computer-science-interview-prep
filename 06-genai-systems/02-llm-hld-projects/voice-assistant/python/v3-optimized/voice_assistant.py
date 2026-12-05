"""
Real-Time Voice Assistant - v3-optimized: clause-level LLM to TTS streaming.

The smallest in-memory version of the pipeline in DESIGN.md:

    audio chunks -> VAD endpointing -> streaming ASR
                 -> streaming LLM -> streaming TTS -> audio out

    + barge-in: the user interrupting cancels the in-flight response
    + session state: per-session conversation context

The latency budget table is the design's own (TTFA < 500ms across
network, VAD, ASR, LLM TTFT and TTS). Every media/model call sits
behind a small interface and the bundled implementations are
deterministic fakes: audio is represented as text chunks, no network,
no provider SDK, standard library only, Python 3.8-safe. The fakes make
no quality claims; they exist so endpointing, streaming order,
barge-in cancellation and session context are testable offline.
Nothing here processes real audio.

v3 adds ONE capability over v1: clause-level streaming from the LLM to
TTS (APPROACH 3). Tokens are buffered only until a clause boundary
(a token ending in , . ; : ? or !) or ``max_clause_words`` words, and
each clause goes to TTS at once, so the first audio chunk is produced
after the first clause instead of after the whole reply. The stages are
lazy generators, so this is a count of tokens the LLM has produced when
the first audio chunk appears, not a timing claim. v3 does not include
v2's history truncation; it keeps v1's context rule (only completed
turns are stored).
"""

from abc import ABC, abstractmethod
from dataclasses import dataclass, field
from typing import Any, Dict, Iterator, List, Optional

# Latency budget in ms (DESIGN.md table, unchanged).
LATENCY_BUDGET_MS = {
    "network_rtt": 50,
    "vad_endpointing": 50,
    "asr_processing": 100,
    "llm_ttft": 150,
    "tts_synthesis": 150,
}
TTFA_BUDGET_MS = 500


def total_budget_ms() -> int:
    """End-to-end time-to-first-audio budget."""
    return sum(LATENCY_BUDGET_MS.values())


CLAUSE_END = (",", ".", ";", ":", "?", "!")


def clause_chunks(tokens: Iterator[str], max_words: int) -> Iterator[str]:
    """
    Groups a token stream into clauses: a clause ends after a token that
    ends in punctuation from CLAUSE_END or once it holds ``max_words``
    tokens. A trailing partial clause is flushed when the stream ends.
    """
    if max_words < 1:
        raise ValueError("max_words must be at least 1")
    pending: List[str] = []
    for token in tokens:
        pending.append(token)
        if token.endswith(CLAUSE_END) or len(pending) >= max_words:
            yield " ".join(pending)
            pending = []
    if pending:
        yield " ".join(pending)


class AssistantError(Exception):
    """A pipeline stage failed; the session surfaces it and recovers."""


# --- Media/model interfaces (fakes are deterministic, offline) ----------------


class Vad(ABC):
    """Voice activity detection interface."""

    @abstractmethod
    def is_speech_end(self, chunk: Optional[str]) -> bool:
        """True when this chunk ends the user's utterance."""


class AsrModel(ABC):
    """Streaming speech-to-text interface."""

    @abstractmethod
    def transcribe_chunk(self, chunk: str) -> str:
        """Returns the partial transcript for one audio chunk."""


class LlmModel(ABC):
    """Streaming LLM interface."""

    @abstractmethod
    def generate(self, transcript: str, context: List[str]) -> Iterator[str]:
        """Yields response tokens given the transcript and prior turns."""


class TtsModel(ABC):
    """Streaming text-to-speech interface."""

    @abstractmethod
    def synthesize(self, tokens: Iterator[str]) -> Iterator[str]:
        """Yields audio chunks (fake: one chunk per token)."""


class SilenceVad(Vad):
    """Fake VAD: a None chunk marks the 500ms silence threshold."""

    def is_speech_end(self, chunk: Optional[str]) -> bool:
        return chunk is None


class FakeAsrModel(AsrModel):
    """Fake ASR: the chunk IS its transcript (deterministic)."""

    def transcribe_chunk(self, chunk: str) -> str:
        return chunk.strip()


class FakeLlmModel(LlmModel):
    """Fake LLM: a canned deterministic reply, streamed word by word."""

    def generate(self, transcript: str, context: List[str]) -> Iterator[str]:
        turns = len(context)
        reply = "reply %d to: %s" % (turns // 2 + 1, transcript)
        for word in reply.split(" "):
            yield word


class FakeTtsModel(TtsModel):
    """Fake TTS: wraps each token as an audio chunk."""

    def synthesize(self, tokens: Iterator[str]) -> Iterator[str]:
        for token in tokens:
            yield "<audio:%s>" % token


# --- Session state (the in-memory session store) ---------------------------------


class SessionStore:
    """Per-session conversation context (DESIGN: fast in-memory store)."""

    def __init__(self) -> None:
        self._contexts: Dict[str, List[str]] = {}

    def context(self, session_id: str) -> List[str]:
        return list(self._contexts.get(session_id, []))

    def append(self, session_id: str, turn: str) -> None:
        self._contexts.setdefault(session_id, []).append(turn)

    def clear(self, session_id: str) -> None:
        self._contexts.pop(session_id, None)


# --- Orchestrator ------------------------------------------------------------------


@dataclass
class SessionEvent:
    """One event emitted by the session (event-driven architecture)."""
    kind: str  # transcript_partial, transcript_final, audio_chunk,
               # response_done, response_cancelled, error
    data: str = ""


class VoiceSessionOrchestrator:
    """
    Runs one voice session: VAD endpointing, streaming ASR, streaming
    LLM, streaming TTS, barge-in cancellation and session context.
    """

    def __init__(self, vad: Vad, asr: AsrModel, llm: LlmModel, tts: TtsModel,
                 store: Optional[SessionStore] = None,
                 max_clause_words: int = 4):
        if max_clause_words < 1:
            raise ValueError("max_clause_words must be at least 1")
        self._max_clause_words = max_clause_words
        self._vad = vad
        self._asr = asr
        self._llm = llm
        self._tts = tts
        self._store = store if store is not None else SessionStore()
        self._partial: List[str] = []
        # Epoch increments on every barge-in; in-flight generators from an
        # older epoch are cancelled (their events are dropped).
        self._epoch = 0

    def process_audio_chunk(self, session_id: str, chunk: Optional[str],
                            ) -> List[SessionEvent]:
        """
        Feeds one audio chunk (None = silence/endpoint). Returns the
        events produced: partial transcripts as chunks stream in, then
        the full response's audio chunks after the endpoint.
        """
        if not session_id:
            raise ValueError("session_id is required")
        epoch = self._epoch
        if chunk is not None:
            partial = self._asr.transcribe_chunk(chunk)
            if not partial:
                return []
            self._partial.append(partial)
            return [SessionEvent(kind="transcript_partial", data=partial)]

        # Endpoint: finalize the utterance and run LLM -> TTS.
        if not self._partial:
            return []
        transcript = " ".join(self._partial)
        self._partial = []
        events = [SessionEvent(kind="transcript_final", data=transcript)]
        context = self._store.context(session_id)
        try:
            tokens = self._llm.generate(transcript, context)
            reply_words: List[str] = []
            for audio in self._tts.synthesize(
                    clause_chunks(tokens, self._max_clause_words)):
                if self._epoch != epoch:
                    # Barged-in mid-response: drop the rest (DESIGN 1).
                    events.append(SessionEvent(kind="response_cancelled"))
                    return events
                reply_words.append(audio)
                events.append(SessionEvent(kind="audio_chunk", data=audio))
        except AssistantError as exc:
            events.append(SessionEvent(kind="error", data=str(exc)))
            return events
        # Only completed turns enter the conversation context.
        reply_text = " ".join(
            chunk[len("<audio:"):-1] for chunk in reply_words)
        self._store.append(session_id, transcript)
        self._store.append(session_id, reply_text)
        events.append(SessionEvent(kind="response_done"))
        return events

    def barge_in(self, session_id: str) -> SessionEvent:
        """
        The user interrupted the assistant: cancel the in-flight
        response immediately (DESIGN: barge-in capability).
        """
        if not session_id:
            raise ValueError("session_id is required")
        self._epoch += 1
        self._partial = []
        return SessionEvent(kind="response_cancelled")
