"""Tests for Composite Pattern implementations."""
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "v1-basic"))


class TestV1FileSystemComposite(unittest.TestCase):
    """Tests for V1 Basic File System."""

    def test_directory_size_includes_nested_children(self):
        from composite_demo import Directory, File

        root = Directory("root")
        docs = Directory("docs")
        docs.add(File("readme.md", 4))
        docs.add(File("guide.pdf", 16))
        root.add(docs)
        root.add(File("config.yaml", 2))

        self.assertEqual(root.get_size(), 22)


if __name__ == "__main__":
    unittest.main()
