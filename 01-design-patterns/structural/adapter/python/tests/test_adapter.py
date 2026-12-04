"""
Tests for Adapter Pattern implementations
"""
import unittest
import sys
import os

# Add parent directories to path for imports
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v1-basic'))


class TestV1BasicAdapter(unittest.TestCase):
    """Tests for V1 Basic Media Player Adapter"""
    
    def test_vlc_adapter_implements_interface(self):
        """VLC Adapter should implement MediaPlayer interface"""
        from adapter_demo import VLCPlayer, VLCPlayerAdapter, MediaPlayer
        
        vlc = VLCPlayer()
        adapter = VLCPlayerAdapter(vlc)
        
        # Should implement MediaPlayer
        self.assertTrue(isinstance(adapter, MediaPlayer))
        self.assertEqual(adapter.get_player_type(), "VLC")
    
    def test_mp4_adapter_translates_calls(self):
        """MP4 Adapter should translate method calls correctly"""
        from adapter_demo import MP4PlayerAdapter
        
        adapter = MP4PlayerAdapter()
        
        # Should not raise
        adapter.play("video.mp4")
        adapter.stop()
        self.assertEqual(adapter.get_player_type(), "MP4")
    
    def test_client_works_with_any_adapter(self):
        """Client should work with any adapter"""
        from adapter_demo import AudioPlayerClient, VLCPlayerAdapter, MP4PlayerAdapter
        
        client = AudioPlayerClient()
        
        # Test with VLC
        client.set_player(VLCPlayerAdapter())
        client.play_file("movie.vlc")  # Should not raise
        
        # Test with MP4
        client.set_player(MP4PlayerAdapter())
        client.play_file("video.mp4")  # Should not raise


if __name__ == "__main__":
    unittest.main()
