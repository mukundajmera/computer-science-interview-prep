package v3_optimized;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import v3_optimized.UnixVfs;
import v3_optimized.UnixVfs.FileDescriptor;
import v3_optimized.UnixVfs.Inode;
public class UnixVfsV3Test {

    @Test
    public void testNormalUseCase() {
        UnixVfs vfs = new UnixVfs();
        vfs.mkdir("/dir1", 0755);
        vfs.create("/dir1/file1", 0755);

        FileDescriptor fd = vfs.open("/dir1/file1", "w");
        vfs.write(fd, "test data".getBytes());
        

        FileDescriptor fd2 = vfs.open("/dir1/file1", "r");
        byte[] data = vfs.read(fd2, 9);
        

        assertArrayEquals("test data".getBytes(), data);
    }

    @Test
    public void testEmptyInvalidInput() {
        UnixVfs vfs = new UnixVfs();
        assertFalse(vfs.create("", 0755));
        assertFalse(vfs.create(null, 0755));
        assertFalse(vfs.create("invalid", 0755));
        assertFalse(vfs.mkdir("", 0755));
    }

    @Test
    public void testDuplicateOperation() {
        UnixVfs vfs = new UnixVfs();
        vfs.mkdir("/dir1", 0755);
        assertTrue(vfs.create("/dir1/file1", 0755));
        assertFalse(vfs.create("/dir1/file1", 0755));
    }

    @Test
    public void testCapacityBoundary() {
        UnixVfs vfs = new UnixVfs();
        vfs.symlink("/link2", "/link1");
        vfs.symlink("/link1", "/link2");

        assertThrows(RuntimeException.class, () -> {
            vfs.stat("/link1");
        });
    }

    @Test
    public void testFailureRollback() {
        UnixVfs vfs = new UnixVfs();
        vfs.mkdir("/dir1", 0755);
        vfs.create("/dir1/file1", 0755);
        
        // Link to non-existent directory shouldn't leave partial state
        assertFalse(vfs.link("/dir1/file1", "/missing/file2"));
        Inode inode = vfs.stat("/dir1/file1");
        assertEquals(1, inode.getLinkCount());
    }

    @Test
    public void testInodeIdReusedAfterUnlink() {
        UnixVfs vfs = new UnixVfs();
        vfs.create("/a", 0755);
        vfs.create("/b", 0755);
        int idA = vfs.stat("/a").getInodeId();
        assertTrue(vfs.unlink("/a"));
        vfs.create("/c", 0755);
        assertEquals(idA, vfs.stat("/c").getInodeId());
    }

    @Test
    public void testInodeIdNotReusedWhileFileOpen() {
        UnixVfs vfs = new UnixVfs();
        vfs.create("/a", 0755);
        FileDescriptor fd = vfs.open("/a", "w");
        int idA = vfs.stat("/a").getInodeId();
        assertTrue(vfs.unlink("/a"));
        vfs.create("/b", 0755);
        assertFalse(idA == vfs.stat("/b").getInodeId());
        vfs.close(fd);
        vfs.create("/c", 0755);
        assertEquals(idA, vfs.stat("/c").getInodeId());
    }

    @Test
    public void testFreedInodeIdReused() {
        UnixVfs vfs = new UnixVfs();
        vfs.create("/a", 0755);
        vfs.create("/b", 0755);
        vfs.create("/c", 0755);
        int idB = vfs.stat("/b").getInodeId();
        assertTrue(vfs.unlink("/b"));
        vfs.create("/d", 0755);
        assertEquals(idB, vfs.stat("/d").getInodeId());
    }

    @Test
    public void testLowestFreeIdReusedFirst() {
        UnixVfs vfs = new UnixVfs();
        vfs.create("/a", 0755);
        vfs.create("/b", 0755);
        vfs.create("/c", 0755);
        vfs.create("/d", 0755);
        int idB = vfs.stat("/b").getInodeId();
        int idC = vfs.stat("/c").getInodeId();
        assertTrue(vfs.unlink("/b"));
        assertTrue(vfs.unlink("/c"));
        vfs.create("/e", 0755);
        // two ids are free; the allocator must hand out the lower one
        assertEquals(Math.min(idB, idC), vfs.stat("/e").getInodeId());
    }

    @Test
    public void testLinkedInodeSurvivesWithZeroOpens() {
        UnixVfs vfs = new UnixVfs();
        vfs.create("/a", 0755);
        assertTrue(vfs.link("/a", "/b"));
        Inode inode = vfs.stat("/a");
        assertEquals(2, inode.getLinkCount());

        FileDescriptor fd = vfs.open("/a", "r");
        assertNotNull(fd);
        vfs.close(fd);
        // linkCount 2, openCount 0: the inode must NOT be freed
        assertNotNull(vfs.stat("/b"));
        assertTrue(vfs.getInodes().containsKey(inode.getInodeId()));
    }

    @Test
    public void testInodeLeavesMapAfterLastUnlink() {
        UnixVfs vfs = new UnixVfs();
        vfs.create("/a", 0755);
        int idA = vfs.stat("/a").getInodeId();
        assertTrue(vfs.unlink("/a"));
        assertNull(vfs.stat("/a"));
        assertFalse(vfs.getInodes().containsKey(idA));
    }

    @Test
    public void testBitmapGrowsBeyondInitialCapacity() {
        UnixVfs vfs = new UnixVfs();
        // the initial bitmap holds 1000 slots (id 0 unused); this forces the
        // doubling growth path
        for (int i = 0; i < 1001; i++) {
            assertTrue(vfs.create("/f" + i, 0755));
        }
        Inode last = vfs.stat("/f1000");
        assertNotNull(last);
        assertTrue(last.getInodeId() > 1000);
    }
}
