"""Tests for Proxy Pattern implementations."""
import unittest
import sys
import os

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v1-basic'))


class TestV1VirtualProxy(unittest.TestCase):
    """Tests for V1 Basic Virtual Proxy."""

    def test_virtual_proxy_defers_loading(self):
        from proxy_demo import ProxyImage

        proxy = ProxyImage("test.jpg")

        self.assertIsNone(proxy._real)

    def test_real_image_loads_on_first_display_only(self):
        import io
        from contextlib import redirect_stdout
        from unittest import mock
        from proxy_demo import ProxyImage

        proxy = ProxyImage("a.jpg")
        buffer = io.StringIO()
        with mock.patch("time.sleep"), redirect_stdout(buffer):
            proxy.display()
            proxy.display()

        output = buffer.getvalue().splitlines()
        self.assertEqual(output.count("Loading image: a.jpg"), 1)
        self.assertEqual(output.count("Displaying: a.jpg"), 2)
        self.assertIsNotNone(proxy._real)

    def test_dimensions_trigger_load(self):
        import io
        from contextlib import redirect_stdout
        from unittest import mock
        from proxy_demo import ProxyImage

        proxy = ProxyImage("b.jpg")
        with mock.patch("time.sleep"), redirect_stdout(io.StringIO()):
            dims = proxy.get_dimensions()

        self.assertEqual(dims, (1920, 1080))
        self.assertIsNotNone(proxy._real)

if __name__ == "__main__":
    unittest.main()
