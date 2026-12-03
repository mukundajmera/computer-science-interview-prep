import unittest
import sys
import os

# dynamic import to avoid ImportErrors with hyphenated directories
# unix_vfs shares its module name across versions, so evict any cached copy
# (the v2 suite may have imported it first) before loading v3-optimized.
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))
sys.modules.pop('unix_vfs', None)

from unix_vfs import UnixVfs, FileType

class TestUnixVfs(unittest.TestCase):
    def test_open_files_are_not_freed_on_unlink(self):
        vfs = UnixVfs()
        vfs.mkdir("/dir1", 0o755)
        vfs.create("/dir1/file1", 0o755)
        
        fd = vfs.open("/dir1/file1", "w")
        self.assertIsNotNone(fd)
        
        inode = vfs.stat("/dir1/file1")
        self.assertIsNotNone(inode)
        self.assertEqual(inode.link_count, 1)
        self.assertEqual(inode.open_count, 1)
        
        self.assertTrue(vfs.unlink("/dir1/file1"))
        self.assertEqual(inode.link_count, 0)
        self.assertEqual(inode.open_count, 1)
        
        self.assertIn(inode.inode_id, vfs.inodes)
        
        vfs.close(fd)
        self.assertEqual(inode.open_count, 0)
        self.assertNotIn(inode.inode_id, vfs.inodes)

    def test_normal_use_case(self):
        vfs = UnixVfs()
        vfs.mkdir("/dir1", 0o755)
        vfs.create("/dir1/file1", 0o755)
        
        fd = vfs.open("/dir1/file1", "w")
        vfs.write(fd, b"test data")
        vfs.close(fd)
        
        fd2 = vfs.open("/dir1/file1", "r")
        data = vfs.read(fd2, 9)
        vfs.close(fd2)
        
        self.assertEqual(data, b"test data")

    def test_empty_invalid_input(self):
        vfs = UnixVfs()
        self.assertFalse(vfs.create("", 0o755))
        self.assertFalse(vfs.create(None, 0o755))
        self.assertFalse(vfs.create("invalid", 0o755))
        self.assertFalse(vfs.mkdir("", 0o755))

    def test_duplicate_operation(self):
        vfs = UnixVfs()
        vfs.mkdir("/dir1", 0o755)
        self.assertTrue(vfs.create("/dir1/file1", 0o755))
        self.assertFalse(vfs.create("/dir1/file1", 0o755))

    def test_capacity_boundary(self):
        vfs = UnixVfs()
        vfs.symlink("/link2", "/link1")
        vfs.symlink("/link1", "/link2")
        
        with self.assertRaises(RecursionError):
            vfs.stat("/link1")

    def test_failure_rollback(self):
        vfs = UnixVfs()
        vfs.mkdir("/dir1", 0o755)
        vfs.create("/dir1/file1", 0o755)
        
        self.assertFalse(vfs.link("/dir1/file1", "/missing/file2"))
        inode = vfs.stat("/dir1/file1")
        self.assertEqual(inode.link_count, 1)

    def test_inode_id_reused_after_unlink(self):
        vfs = UnixVfs()
        vfs.create("/a", 0o755)
        vfs.create("/b", 0o755)
        id_a = vfs.stat("/a").inode_id
        self.assertTrue(vfs.unlink("/a"))
        vfs.create("/c", 0o755)
        self.assertEqual(vfs.stat("/c").inode_id, id_a)

    def test_inode_id_not_reused_while_file_open(self):
        vfs = UnixVfs()
        vfs.create("/a", 0o755)
        fd = vfs.open("/a", "w")
        id_a = vfs.stat("/a").inode_id
        self.assertTrue(vfs.unlink("/a"))
        vfs.create("/b", 0o755)
        self.assertNotEqual(vfs.stat("/b").inode_id, id_a)
        vfs.close(fd)
        vfs.create("/c", 0o755)
        self.assertEqual(vfs.stat("/c").inode_id, id_a)

    def test_lowest_free_inode_id_reused(self):
        vfs = UnixVfs()
        vfs.create("/a", 0o755)
        vfs.create("/b", 0o755)
        vfs.create("/c", 0o755)
        id_b = vfs.stat("/b").inode_id
        self.assertTrue(vfs.unlink("/b"))
        vfs.create("/d", 0o755)
        self.assertEqual(vfs.stat("/d").inode_id, id_b)

if __name__ == '__main__':
    unittest.main()
