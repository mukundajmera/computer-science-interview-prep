import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..', 'v1-basic')))

from video_service import (  # noqa: E402
    InMemoryVideoService, InitUploadCommand, UploadStatus,
)


class VideoServiceTest(unittest.TestCase):
    """Tests the REAL v1 core in python/v1-basic (no local fakes)."""

    def new_service(self):
        return InMemoryVideoService()

    def ready_video(self, svc):
        session = svc.init_upload(InitUploadCommand("owner1", "title", 1_000_000, 3))
        svc.upload_part(session.session_id, 1, "etag-1")
        svc.upload_part(session.session_id, 2, "etag-2")
        svc.upload_part(session.session_id, 3, "etag-3")
        return svc.complete_upload(session.session_id, "complete-1")

    def test_chunked_upload_tracks_parts(self):
        svc = self.new_service()
        session = svc.init_upload(InitUploadCommand("owner1", "t", 100, 2))
        self.assertEqual(session.status, UploadStatus.INITIATED)
        self.assertEqual(session.uploaded_parts, 0)
        session = svc.upload_part(session.session_id, 1, "etag-a")
        self.assertEqual(session.status, UploadStatus.PARTIAL)
        self.assertEqual(session.uploaded_parts, 1)
        session = svc.upload_part(session.session_id, 1, "etag-b")  # replaces
        self.assertEqual(session.uploaded_parts, 1)

    def test_upload_part_validation(self):
        svc = self.new_service()
        session = svc.init_upload(InitUploadCommand("owner1", "t", 100, 2))
        for bad in (0, 3):
            with self.assertRaises(ValueError):
                svc.upload_part(session.session_id, bad, "e")
        with self.assertRaises(ValueError):
            svc.upload_part(session.session_id, 1, "")
        with self.assertRaises(ValueError):
            svc.upload_part("nope", 1, "e")

    def test_complete_requires_all_parts(self):
        svc = self.new_service()
        session = svc.init_upload(InitUploadCommand("owner1", "t", 100, 2))
        svc.upload_part(session.session_id, 1, "etag-1")
        with self.assertRaises(RuntimeError):
            svc.complete_upload(session.session_id, "k1")
        self.assertIsNone(svc.get_manifest(session.video_id))

    def test_complete_is_idempotent_per_key(self):
        svc = self.new_service()
        video = self.ready_video(svc)
        self.assertEqual(video.status, UploadStatus.READY)
        replay = svc.complete_upload("any-session", "complete-1")
        self.assertEqual(replay.video_id, video.video_id)

    def test_manifest_and_rendition_ladder(self):
        svc = self.new_service()
        video = self.ready_video(svc)
        manifest = svc.get_manifest(video.video_id)
        self.assertIsNotNone(manifest)
        self.assertEqual(manifest.state, "ready")
        self.assertEqual(manifest.path, f"/videos/{video.video_id}/master.m3u8")
        renditions = svc.list_renditions(video.video_id)
        self.assertEqual(len(renditions), 5)
        self.assertEqual(renditions[0].name, "240p")
        self.assertEqual(renditions[0].bitrate_kbps, 400)
        self.assertEqual(renditions[4].name, "1080p")

    def test_adaptive_bitrate_selection(self):
        svc = self.new_service()
        video = self.ready_video(svc)
        self.assertEqual(svc.select_rendition(video.video_id, 100).name, "240p")
        self.assertEqual(svc.select_rendition(video.video_id, 400).name, "240p")
        self.assertEqual(svc.select_rendition(video.video_id, 2000).name, "480p")
        self.assertEqual(svc.select_rendition(video.video_id, 50_000).name, "1080p")

    def test_unknown_video(self):
        svc = self.new_service()
        self.assertIsNone(svc.get_manifest("nope"))
        self.assertEqual(svc.list_renditions("nope"), [])
        self.assertIsNone(svc.select_rendition("nope", 10_000))

    def test_init_upload_validation(self):
        svc = self.new_service()
        with self.assertRaises(ValueError):
            svc.init_upload(InitUploadCommand("o", "t", 0, 1))
        with self.assertRaises(ValueError):
            svc.init_upload(InitUploadCommand("o", "t", 100, 0))


if __name__ == "__main__":
    unittest.main()
