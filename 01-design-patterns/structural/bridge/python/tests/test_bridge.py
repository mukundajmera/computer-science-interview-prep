"""
Tests for Bridge Pattern implementations.
"""
import os
import sys
import unittest


sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "v1-basic"))


class TestV1RemoteBridge(unittest.TestCase):
    """Tests for V1 Basic Remote + Device Bridge."""

    def test_remote_controls_device_without_knowing_concrete_type(self):
        """Remote abstraction should operate through the Device bridge."""
        from bridge_demo import AdvancedRemote, Radio

        radio = Radio()
        remote = AdvancedRemote(radio)

        remote.toggle_power()
        remote.mute()

        self.assertTrue(radio.is_on())


if __name__ == "__main__":
    unittest.main()
