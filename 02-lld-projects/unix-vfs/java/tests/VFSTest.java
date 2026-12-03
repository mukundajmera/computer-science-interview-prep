import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import v1_basic.VFS;
import v1_basic.Inode;
import v1_basic.FileDescriptor;
import v1_basic.FileType;

public class VFSTest {

    @Test
    public void testBasicFileLifecycle() {
        VFS vfs = new VFS();
        assertTrue(vfs.mkdir("/dir1"));
        assertTrue(vfs.create("/dir1/file1"));
        Inode inode = vfs.stat("/dir1/file1");
        assertNotNull(inode);
        assertEquals(FileType.FILE, inode.getFileType());

        FileDescriptor fd = vfs.open("/dir1/file1", "w");
        assertNotNull(fd);
        vfs.write(fd, "hello".getBytes());

        FileDescriptor fd2 = vfs.open("/dir1/file1", "r");
        assertNotNull(fd2);
        assertArrayEquals("hello".getBytes(), vfs.read(fd2, 5));
    }

    @Test
    public void testHardLinkCounts() {
        VFS vfs = new VFS();
        vfs.create("/a");
        Inode inode = vfs.stat("/a");
        assertNotNull(inode);
        assertEquals(1, inode.getLinkCount());
        assertTrue(vfs.link("/a", "/b"));
        assertEquals(2, inode.getLinkCount());
        assertTrue(vfs.unlink("/a"));
        assertEquals(1, inode.getLinkCount());
        assertEquals(inode, vfs.stat("/b"));
    }

    @Test
    public void testMissingPathFails() {
        VFS vfs = new VFS();
        assertNull(vfs.stat("/missing"));
        assertNull(vfs.open("/missing", "r"));
        assertFalse(vfs.unlink("/missing"));
    }
}
