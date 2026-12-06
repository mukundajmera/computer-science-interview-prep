"""
Real-Time Voice Assistant - v1-basic.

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
                 store: Optional[SessionStore] = None):
        self._vad = vad
        self._asr = asr
        self._llm = llm
        self._tts = tts
        self._store = store if store is not None else SessionStore()
        # Per-session partial transcript and barge-in epoch, so one session's
        # audio or interruption never touches another's. The epoch increments
        # on every barge-in of that session; an in-flight response from an
        # older epoch is cancelled (its events are dropped).
        self._partials: Dict[str, List[str]] = {}
        self._epochs: Dict[str, int] = {}

    def process_audio_chunk(self, session_id: str, chunk: Optional[str],
                            ) -> List[SessionEvent]:
        """
        Feeds one audio chunk (None = silence/endpoint). Returns the
        events produced: partial transcripts as chunks stream in, then
        the full response's audio chunks after the endpoint.
        """
        if not session_id:
            raise ValueError("session_id is required")
        epoch = self._epochs.get(session_id, 0)
        if chunk is not None:
            partial = self._asr.transcribe_chunk(chunk)
            if not partial:
                return []
            self._partials.setdefault(session_id, []).append(partial)
            return [SessionEvent(kind="transcript_partial", data=partial)]

        # Endpoint: finalize the utterance and run LLM -> TTS.
        parts = self._partials.get(session_id)
        if not parts:
            return []
        transcript = " ".join(parts)
        self._partials[session_id] = []
        events = [SessionEvent(kind="transcript_final", data=transcript)]
        context = self._store.context(session_id)
        try:
            tokens = self._llm.generate(transcript, context)
            reply_words: List[str] = []
            for audio in self._tts.synthesize(tokens):
                if self._epochs.get(session_id, 0) != epoch:
                    # Barged-in mid-response: drop the rest (DESIGN 1).
                    events.append(SessionEvent(kind="response_cancelled"))
                    return events
                reply_words.append(audio)
                events.append(SessionEvent(kind="audio_chunk", data=audio))
        except AssistantError as exc:
            events.append(SessionEvent(kind="error", data=str(exc)))
            return events
        if self._epochs.get(session_id, 0) != epoch:
            # Barged-in while the last chunk was being produced: still cancelled.
            events.append(SessionEvent(kind="response_cancelled"))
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
        self._epochs[session_id] = self._epochs.get(session_id, 0) + 1
        self._partials[session_id] = []
        return SessionEvent(kind="response_cancelled")
