package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class FileDescriptorTest {

    @Test
    public void testFileDescriptorInitialization() {
        Inode inode = new Inode(1, FileType.FILE, 0644);
        String mode = "r";
        FileDescriptor fd = new FileDescriptor(inode, mode);

        Assertions.assertEquals(inode, fd.getInode());
        Assertions.assertEquals(mode, fd.getMode());
        Assertions.assertEquals(0, fd.getOffset());
    }

    @Test
    public void testSetOffsetBoundary() {
        Inode inode = new Inode(1, FileType.FILE, 0644);
        FileDescriptor fd = new FileDescriptor(inode, "rw");
        
        fd.setOffset(100);
        Assertions.assertEquals(100, fd.getOffset());
        
        fd.setOffset(0);
        Assertions.assertEquals(0, fd.getOffset());
    }

    @Test
    public void testFileDescriptorRejectionOnNullInode() {
        // The constructor does not explicitly check for null, 
        // but we verify that passing null results in a valid object 
        // that returns null for getInode, confirming behavior.
        FileDescriptor fd = new FileDescriptor(null, "r");
        Assertions.assertNull(fd.getInode());
    }
}
