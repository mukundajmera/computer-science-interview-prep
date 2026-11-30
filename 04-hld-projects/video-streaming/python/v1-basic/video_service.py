from dataclasses import dataclass
from enum import Enum
from typing import Optional, Protocol


class UploadStatus(str, Enum):
    INITIATED = "initiated"
    PARTIAL = "partial"
    COMPLETING = "completing"
    PROCESSING = "processing"
    READY = "ready"
    FAILED = "failed"


@dataclass(frozen=True)
class InitUploadCommand:
    owner_id: str
    title: str
    total_bytes: int
    expected_parts: int


@dataclass(frozen=True)
class UploadSession:
    session_id: str
    video_id: str
    status: UploadStatus
    expected_parts: int
    uploaded_parts: int


@dataclass(frozen=True)
class Video:
    video_id: str
    owner_id: str
    status: UploadStatus


@dataclass(frozen=True)
class Manifest:
    video_id: str
    path: str
    state: str


class VideoService(Protocol):
    def init_upload(self, command: InitUploadCommand) -> UploadSession: ...
    def upload_part(self, session_id: str, part_number: int, etag: str) -> UploadSession: ...
    def complete_upload(self, session_id: str, idempotency_key: str) -> Video: ...
    def get_manifest(self, video_id: str) -> Optional[Manifest]: ...


import threading
import uuid
from typing import Dict, List


@dataclass(frozen=True)
class Rendition:
    """One transcoded bitrate rendition of a video."""
    name: str           # e.g. "720p"
    bitrate_kbps: int
    playlist_path: str  # per-rendition playlist


# Standard rendition ladder: bitrate in kbps -> name, ascending.
_LADDER = [(400, "240p"), (800, "360p"), (1500, "480p"), (3000, "720p"), (6000, "1080p")]


class _SessionState:
    def __init__(self, session_id: str, video_id: str, owner_id: str, expected_parts: int):
        self.session_id = session_id
        self.video_id = video_id
        self.owner_id = owner_id
        self.expected_parts = expected_parts
        self.parts: Dict[int, str] = {}  # part_number -> etag
        self.status = UploadStatus.INITIATED


class InMemoryVideoService:
    """In-memory v1 core for video streaming: chunked upload metadata with a
    session state machine, rendition manifests generated at completion, and
    an adaptive bitrate selector.

    Semantics (same as the Java v1):
    - Upload parts are tracked per session; re-uploading a part number
      replaces its etag. complete_upload requires every expected part.
    - complete_upload is idempotent per idempotency key: a replay returns
      the already-completed video without re-processing.
    - On completion the video goes COMPLETING -> PROCESSING -> READY
      synchronously (in-memory stand-in for the transcode pipeline) and a
      fixed rendition ladder is produced (240p..1080p).
    - Adaptive selection: the highest rendition at or below the available
      bandwidth; if the bandwidth is below the lowest rung, the lowest
      rung is returned (graceful degradation).
    - get_manifest returns the master manifest only once the video is READY.
    """

    def __init__(self) -> None:
        self._sessions: Dict[str, _SessionState] = {}
        self._videos: Dict[str, Video] = {}
        self._manifests: Dict[str, Manifest] = {}
        self._renditions_by_video: Dict[str, List[Rendition]] = {}
        self._completed_by_idempotency_key: Dict[str, str] = {}  # key -> video_id
        self._lock = threading.Lock()

    @staticmethod
    def _view(state: _SessionState) -> UploadSession:
        return UploadSession(state.session_id, state.video_id, state.status,
                             state.expected_parts, len(state.parts))

    def init_upload(self, command: InitUploadCommand) -> UploadSession:
        if command.expected_parts <= 0 or command.total_bytes <= 0:
            raise ValueError("expected_parts and total_bytes must be > 0")
        with self._lock:
            session_id = str(uuid.uuid4())
            video_id = str(uuid.uuid4())
            state = _SessionState(session_id, video_id, command.owner_id,
                                  command.expected_parts)
            self._sessions[session_id] = state
            self._videos[video_id] = Video(video_id, command.owner_id, UploadStatus.INITIATED)
            return self._view(state)

    def upload_part(self, session_id: str, part_number: int, etag: str) -> UploadSession:
        with self._lock:
            state = self._sessions.get(session_id)
            if state is None:
                raise ValueError(f"unknown upload session: {session_id}")
            if state.status in (UploadStatus.READY, UploadStatus.COMPLETING,
                                UploadStatus.PROCESSING):
                raise RuntimeError(f"upload already completed for session {session_id}")
            if part_number < 1 or part_number > state.expected_parts:
                raise ValueError(f"part number out of range: {part_number}")
            if not etag:
                raise ValueError("etag must be non-empty")
            state.parts[part_number] = etag  # re-upload of a part replaces its etag
            state.status = UploadStatus.PARTIAL
            self._videos[state.video_id] = Video(state.video_id, state.owner_id,
                                                 UploadStatus.PARTIAL)
            return self._view(state)

    def complete_upload(self, session_id: str, idempotency_key: str) -> Video:
        with self._lock:
            prior_video_id = self._completed_by_idempotency_key.get(idempotency_key)
            if prior_video_id is not None:
                return self._videos[prior_video_id]  # idempotent replay
            state = self._sessions.get(session_id)
            if state is None:
                raise ValueError(f"unknown upload session: {session_id}")
            state.status = UploadStatus.COMPLETING
            if len(state.parts) != state.expected_parts:
                state.status = UploadStatus.PARTIAL
                raise RuntimeError(f"missing parts: got {len(state.parts)} "
                                   f"of {state.expected_parts}")
            if set(state.parts) != set(range(1, state.expected_parts + 1)):
                state.status = UploadStatus.PARTIAL
                raise RuntimeError(f"part numbers are not exactly 1..{state.expected_parts}")

            # In-memory stand-in for the transcode pipeline.
            state.status = UploadStatus.PROCESSING
            self._renditions_by_video[state.video_id] = [
                Rendition(name, bitrate, f"/videos/{state.video_id}/{name}.m3u8")
                for bitrate, name in _LADDER
            ]
            self._manifests[state.video_id] = Manifest(
                state.video_id, f"/videos/{state.video_id}/master.m3u8", "ready")

            state.status = UploadStatus.READY
            video = Video(state.video_id, state.owner_id, UploadStatus.READY)
            self._videos[state.video_id] = video
            self._completed_by_idempotency_key[idempotency_key] = state.video_id
            return video

    def get_manifest(self, video_id: str) -> Optional[Manifest]:
        with self._lock:
            video = self._videos.get(video_id)
            if video is None or video.status != UploadStatus.READY:
                return None
            return self._manifests.get(video_id)

    def list_renditions(self, video_id: str) -> List[Rendition]:
        """Renditions for a READY video, ascending bitrate. Empty otherwise."""
        with self._lock:
            video = self._videos.get(video_id)
            if video is None or video.status != UploadStatus.READY:
                return []
            return list(self._renditions_by_video.get(video_id, []))

    def select_rendition(self, video_id: str, bandwidth_kbps: int) -> Optional[Rendition]:
        """Adaptive bitrate selection: the highest rendition at or below
        bandwidth_kbps; the lowest rung when bandwidth is below it."""
        renditions = self.list_renditions(video_id)
        if not renditions:
            return None
        best = renditions[0]  # lowest rung: graceful floor
        for rendition in renditions:
            if rendition.bitrate_kbps <= bandwidth_kbps:
                best = rendition
            else:
                break
        return best
