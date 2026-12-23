package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class MultipartUploadManagerTest {

    @Test
    public void testInitiateAndUploadPartSuccess() {
        S3StorageService service = new S3StorageService();
        MultipartUploadManager manager = new MultipartUploadManager(service);
        
        String uploadId = manager.initiateMultipartUpload("bucket", "key");
        byte[] data = "hello".getBytes();
        String etag = manager.uploadPart(uploadId, 1, data);
        
        Assertions.assertNotNull(uploadId);
        Assertions.assertNotNull(etag);
        Assertions.assertEquals(1, manager.uploads.get(uploadId).parts.size());
        Assertions.assertEquals(5, manager.uploads.get(uploadId).storedBytes());
    }

    @Test
    public void testUploadPartInvalidPartNumberThrowsException() {
        S3StorageService service = new S3StorageService();
        MultipartUploadManager manager = new MultipartUploadManager(service);
        
        String uploadId = manager.initiateMultipartUpload("bucket", "key");
        byte[] data = "data".getBytes();
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            manager.uploadPart(uploadId, 0, data);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            manager.uploadPart(uploadId, 10001, data);
        });
    }

    @Test
    public void testCompleteMultipartUploadRequiresOrderedParts() {
        S3StorageService service = new S3StorageService();
        MultipartUploadManager manager = new MultipartUploadManager(service);
        
        String uploadId = manager.initiateMultipartUpload("bucket", "key");
        manager.uploadPart(uploadId, 1, "part1".getBytes());
        manager.uploadPart(uploadId, 2, "part2".getBytes());
        
        List<MultipartUploadManager.CompletedPart> parts = new ArrayList<>();
        parts.add(new MultipartUploadManager.CompletedPart(2, S3StorageService.md5Hex("part2".getBytes())));
        parts.add(new MultipartUploadManager.CompletedPart(1, S3StorageService.md5Hex("part1".getBytes())));
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            manager.completeMultipartUpload(uploadId, parts);
        });
    }
}
