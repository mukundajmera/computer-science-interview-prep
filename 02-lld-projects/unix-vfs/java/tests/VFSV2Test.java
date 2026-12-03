import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import v2_extended.UnixVfs;
import v2_extended.UnixVfs.FileDescriptor;
import v2_extended.UnixVfs.Inode;
import v2_extended.UnixVfs.FileType;

/**
 * Tests for v2_extended.UnixVfs, compiled against the v2 sources only -
 * a missing v2 folder fails compilation instead of silently testing
 * something else. v2's observable contract matches v1 (the v2 change is a
 * single-file rewrite plus dropping freed inodes from the map), so most
 * of this suite is a same-contract suite; the v2-specific pins are the
 * map-free behaviour and the monotonic inode counter (which v3 breaks by
 * reusing freed ids).
 */
public class VFSV2Test {

    @Test
    public void testHardLinksAndRefCounting() {
        UnixVfs vfs = new UnixVfs();
        vfs.mkdir("/dir1");
        vfs.create("/dir1/file1");

        Inode inode = vfs.stat("/dir1/file1");
        assertNotNull(inode);
        assertEquals(1, inode.getLinkCount());

        vfs.mkdir("/dir2");
        assertTrue(vfs.link("/dir1/file1", "/dir2/file2"));

        assertEquals(2, inode.getLinkCount());

        assertTrue(vfs.unlink("/dir1/file1"));
        assertEquals(1, inode.getLinkCount());
        assertEquals(inode, vfs.stat("/dir2/file2"));

        assertTrue(vfs.unlink("/dir2/file2"));
        assertEquals(0, inode.getLinkCount());
        assertFalse(vfs.getInodes().containsKey(inode.getInodeId()));
    }

    @Test
    public void testSymlinkCycleDetection() {
        UnixVfs vfs = new UnixVfs();
        vfs.symlink("/link2", "/link1");
        vfs.symlink("/link1", "/link2");

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            vfs.stat("/link1");
        });
        assertEquals("Too many levels of symbolic links", exception.getMessage());
    }

    @Test
    public void testFileDescriptorIndependentCursor() {
        UnixVfs vfs = new UnixVfs();
        vfs.create("/testfile");

        FileDescriptor fd1 = vfs.open("/testfile", "w");
        assertNotNull(fd1);
        vfs.write(fd1, "Hello, World!".getBytes());

        FileDescriptor fd2 = vfs.open("/testfile", "r");
        assertNotNull(fd2);
        assertEquals(0, fd2.getOffset());

        byte[] data = vfs.read(fd2, 5);
        assertArrayEquals("Hello".getBytes(), data);
        assertEquals(5, fd2.getOffset());

        FileDescriptor fd3 = vfs.open("/testfile", "r");
        assertNotNull(fd3);
        assertEquals(0, fd3.getOffset());
        byte[] data2 = vfs.read(fd3, 5);
        assertArrayEquals("Hello".getBytes(), data2);

        vfs.lseek(fd2, 7, 0); // SEEK_SET
        byte[] data3 = vfs.read(fd2, 6);
        assertArrayEquals("World!".getBytes(), data3);
        assertEquals(13, fd2.getOffset());
    }

    @Test
    public void testOctalPermissionBitmask() {
        UnixVfs vfs = new UnixVfs();
        vfs.create("/file1", 0644);
        Inode inode = vfs.stat("/file1");
        assertNotNull(inode);
        assertEquals(0644, inode.getPermissions());

        assertTrue(vfs.chmod("/file1", 0755));
        assertEquals(0755, inode.getPermissions());
    }

    @Test
    public void testErrorCasesAndHierarchy() {
        UnixVfs vfs = new UnixVfs();

        // 1. Directory recursion and path parsing
        assertTrue(vfs.mkdir("/a"));
        assertTrue(vfs.mkdir("/a/b"));
        assertTrue(vfs.mkdir("/a/b/c"));
        assertTrue(vfs.create("/a/b/c/file.txt"));

        Inode inode = vfs.stat("/a/b/c/file.txt");
        assertNotNull(inode);
        assertNotEquals(FileType.DIRECTORY, inode.getFileType());

        // 2. File not found
        assertNull(vfs.stat("/a/b/c/missing.txt"));
        assertNull(vfs.open("/a/b/c/missing.txt", "r"));

        // 3. Not a directory error
        assertFalse(vfs.create("/a/b/c/file.txt/nested.txt"));
        assertFalse(vfs.mkdir("/a/b/c/file.txt/dir"));

        // 4. Opening a directory as a file should fail
        assertNull(vfs.open("/a/b", "r"));
    }

    @Test
    public void testOpenFilesAreNotFreedOnUnlink() {
        UnixVfs vfs = new UnixVfs();
        vfs.mkdir("/dir1");
        vfs.create("/dir1/file1");

        FileDescriptor fd = vfs.open("/dir1/file1", "w");
        assertNotNull(fd);

        Inode inode = vfs.stat("/dir1/file1");
        assertNotNull(inode);
        assertEquals(1, inode.getLinkCount());
        assertEquals(1, inode.getOpenCount());

        assertTrue(vfs.unlink("/dir1/file1"));
        assertEquals(0, inode.getLinkCount());
        assertEquals(1, inode.getOpenCount());
        assertTrue(vfs.getInodes().containsKey(inode.getInodeId()));

        vfs.close(fd);
        assertEquals(0, inode.getOpenCount());
        assertFalse(vfs.getInodes().containsKey(inode.getInodeId()));
    }

    @Test
    public void testInodeIdsNotReusedAfterUnlink() {
        UnixVfs vfs = new UnixVfs();
        vfs.mkdir("/dir1");
        vfs.create("/dir1/file1");
        vfs.create("/dir1/file2");

        Inode inode1 = vfs.stat("/dir1/file1");
        Inode inode2 = vfs.stat("/dir1/file2");
        int id1 = inode1.getInodeId();
        int id2 = inode2.getInodeId();

        assertTrue(vfs.unlink("/dir1/file1"));
        assertFalse(vfs.getInodes().containsKey(id1));

        vfs.create("/dir1/file3");
        Inode inode3 = vfs.stat("/dir1/file3");
        assertNotNull(inode3);
        // v2 keeps a monotonic counter: the freed id is not reused
        assertEquals(id2 + 1, inode3.getInodeId());
    }
}
