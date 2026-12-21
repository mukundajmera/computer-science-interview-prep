package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class InodeTest {

    @Test
    public void testInodeCreationWithValidParameters() {
        Inode inode = new Inode(1, FileType.FILE, 0644);
        Assertions.assertEquals(1, inode.getInodeId());
        Assertions.assertEquals(FileType.FILE, inode.getFileType());
        Assertions.assertEquals(0644, inode.getPermissions());
        Assertions.assertEquals(1, inode.getLinkCount());
        Assertions.assertArrayEquals(new byte[0], inode.getData());
        Assertions.assertNull(inode.getSymlinkTarget());
        Assertions.assertNotNull(inode.getDirectoryEntries());
    }

    @Test
    public void testInodeWithZeroPermissions() {
        Inode inode = new Inode(42, FileType.DIRECTORY, 0);
        Assertions.assertEquals(42, inode.getInodeId());
        Assertions.assertEquals(FileType.DIRECTORY, inode.getFileType());
        Assertions.assertEquals(0, inode.getPermissions());
    }

    @Test
    public void testSetPermissionsChangesValue() {
        Inode inode = new Inode(1, FileType.FILE, 0644);
        inode.setPermissions(0755);
        Assertions.assertEquals(0755, inode.getPermissions());
    }

    @Test
    public void testSetLinkCountChangesValue() {
        Inode inode = new Inode(1, FileType.FILE, 0644);
        inode.setLinkCount(5);
        Assertions.assertEquals(5, inode.getLinkCount());
    }

    @Test
    public void testSetDataUpdatesDataArray() {
        Inode inode = new Inode(1, FileType.FILE, 0644);
        byte[] newData = new byte[] {1, 2, 3, 4, 5};
        inode.setData(newData);
        Assertions.assertArrayEquals(newData, inode.getData());
    }

    @Test
    public void testSetSymlinkTargetUpdatesValue() {
        Inode inode = new Inode(1, FileType.SYMLINK, 0777);
        inode.setSymlinkTarget("/some/target/path");
        Assertions.assertEquals("/some/target/path", inode.getSymlinkTarget());
    }

    @Test
    public void testDirectoryEntriesInitiallyEmpty() {
        Inode inode = new Inode(1, FileType.DIRECTORY, 0755);
        Assertions.assertTrue(inode.getDirectoryEntries().isEmpty());
    }

    @Test
    public void testDirectoryEntriesCanBeModified() {
        Inode inode = new Inode(1, FileType.DIRECTORY, 0755);
        inode.getDirectoryEntries().put("file1", 100);
        inode.getDirectoryEntries().put("file2", 101);
        Assertions.assertEquals(2, inode.getDirectoryEntries().size());
        Assertions.assertEquals(100, (int) inode.getDirectoryEntries().get("file1"));
        Assertions.assertEquals(101, (int) inode.getDirectoryEntries().get("file2"));
    }
}
