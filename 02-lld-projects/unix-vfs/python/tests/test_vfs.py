import pytest
import sys
import os

# dynamic import to avoid ImportErrors with hyphenated directories
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic')))

from vfs import VFS, FileType

def test_basic_file_lifecycle():
    vfs = VFS()
    assert vfs.mkdir("/dir1") is True
    assert vfs.create("/dir1/file1") is True
    inode = vfs.stat("/dir1/file1")
    assert inode is not None
    assert inode.file_type == FileType.FILE

    fd = vfs.open("/dir1/file1", "w")
    assert fd is not None
    vfs.write(fd, b"hello")
    vfs.close(fd)

    fd2 = vfs.open("/dir1/file1", "r")
    assert fd2 is not None
    assert vfs.read(fd2, 5) == b"hello"

def test_hard_link_counts():
    vfs = VFS()
    vfs.create("/a")
    inode = vfs.stat("/a")
    assert inode is not None
    assert inode.link_count == 1
    assert vfs.link("/a", "/b") is True
    assert inode.link_count == 2
    assert vfs.unlink("/a") is True
    assert inode.link_count == 1
    assert vfs.stat("/b") == inode

def test_missing_path_fails():
    vfs = VFS()
    assert vfs.stat("/missing") is None
    assert vfs.open("/missing", "r") is None
    assert vfs.unlink("/missing") is False
