import hashlib
import time
import uuid
from typing import Callable
from typing import Dict, List, Optional


class UploadSession:
    def __init__(self, session_id: str, blob_id: str, total_chunks: int, total_size: int, expected_sha256: str,
                 created_at: float = 0.0):
        self.session_id = session_id
        self.blob_id = blob_id
        self.total_chunks = total_chunks
        self.total_size = total_size
        self.expected_sha256 = expected_sha256
        self.chunks: Dict[int, bytes] = {}
        self.is_completed = False
        self.last_activity = created_at

    def add_chunk(self, chunk_index: int, data: bytes):
        if self.is_completed:
            raise ValueError("Session already completed")
        if chunk_index < 0 or chunk_index >= self.total_chunks:
            raise ValueError("Invalid chunk index")
        self.chunks[chunk_index] = data

    def get_missing_chunks(self) -> List[int]:
        return [i for i in range(self.total_chunks) if i not in self.chunks]

    def has_all_chunks(self) -> bool:
        return len(self.chunks) == self.total_chunks

    def assemble(self) -> bytes:
        if not self.has_all_chunks():
            raise ValueError("Cannot assemble, missing chunks")
        assembled = bytearray()
        for i in range(self.total_chunks):
            assembled.extend(self.chunks[i])
        self.is_completed = True
        return bytes(assembled)


class ChunkedBlobUploader:
    def __init__(self, session_ttl_seconds: float = 3600.0, clock: Callable[[], float] = time.time):
        self.session_ttl_seconds = session_ttl_seconds
        self._clock = clock
        self.sessions: Dict[str, UploadSession] = {}
        self.completed_blobs: Dict[str, bytes] = {}

    def initiate_session(self, blob_id: str, total_chunks: int, total_size: int, expected_sha256: str) -> str:
        session_id = str(uuid.uuid4())
        session = UploadSession(session_id, blob_id, total_chunks, total_size, expected_sha256, self._clock())
        self.sessions[session_id] = session
        return session_id

    def _live_session(self, session_id: str) -> UploadSession:
        """Return the session, or drop it and raise ValueError when it was idle longer than the TTL."""
        session = self.sessions.get(session_id)
        if not session:
            raise ValueError("Invalid session ID")
        if self._clock() - session.last_activity > self.session_ttl_seconds:
            del self.sessions[session_id]
            raise ValueError("Session expired")
        return session

    def cleanup(self) -> int:
        """Drop every session idle longer than the TTL and return how many were dropped."""
        now = self._clock()
        expired = [sid for sid, s in self.sessions.items() if now - s.last_activity > self.session_ttl_seconds]
        for sid in expired:
            del self.sessions[sid]
        return len(expired)

    def upload_chunk(self, session_id: str, chunk_index: int, data: bytes, chunk_sha256: Optional[str] = None):
        """Store one chunk. When chunk_sha256 is given, the chunk is checked before it is stored;
        a mismatch raises ValueError and leaves the session unchanged."""
        session = self._live_session(session_id)
        if chunk_sha256 is not None and self.compute_sha256(data) != chunk_sha256:
            raise ValueError("Chunk checksum mismatch")
        session.add_chunk(chunk_index, data)
        session.last_activity = self._clock()

    def get_missing_chunks(self, session_id: str) -> List[int]:
        session = self._live_session(session_id)
        return session.get_missing_chunks()

    def complete_session(self, session_id: str) -> bool:
        session = self._live_session(session_id)
        if not session.has_all_chunks():
            return False

        assembled = session.assemble()
        actual_sha256 = self.compute_sha256(assembled)

        if actual_sha256 != session.expected_sha256:
            raise ValueError("Checksum mismatch")

        self.completed_blobs[session.blob_id] = assembled
        del self.sessions[session_id]
        return True

    def get_blob(self, blob_id: str) -> Optional[bytes]:
        return self.completed_blobs.get(blob_id)

    @staticmethod
    def compute_sha256(data: bytes) -> str:
        sha256 = hashlib.sha256()
        sha256.update(data)
        return sha256.hexdigest()
