import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import abstractfactory.v3.CloudResourceFactoryDemo.*;

public class CloudResourceFactoryV3Test {

    @Test
    @DisplayName("AWS family creates working resources")
    void testAwsFamily() {
        CloudFactory aws = CloudProviderRegistry.getFactory("aws");
        assertEquals("AWS", aws.getCloudProvider());
        ComputeInstance vm = aws.createCompute();
        assertEquals("STOPPED", vm.getStatus());
        assertEquals("aws-ec2-m5.large-launched", vm.launch("m5.large"));
        assertEquals("RUNNING", vm.getStatus());
        ObjectStorage storage = aws.createStorage();
        storage.putObject("bucket", "k", new byte[] {1, 2, 3});
        assertArrayEquals(new byte[] {1, 2, 3}, storage.getObject("bucket", "k"));
        KeyVault vault = aws.createKeyVault();
        vault.setSecret("db_pass", "s3cret");
        assertEquals("s3cret", vault.getSecret("db_pass"));
    }

    @Test
    @DisplayName("GCP family uses its own status vocabulary")
    void testGcpFamily() {
        CloudFactory gcp = CloudProviderRegistry.getFactory("gcp");
        assertEquals("GCP", gcp.getCloudProvider());
        ComputeInstance vm = gcp.createCompute();
        assertEquals("TERMINATED", vm.getStatus());
        assertEquals("gcp-gce-n2-standard-provisioned", vm.launch("n2-standard"));
        assertEquals("ACTIVE", vm.getStatus());
    }

    @Test
    @DisplayName("Missing keys return null and buckets are separate")
    void testMissingKeysAndBuckets() {
        CloudFactory aws = CloudProviderRegistry.getFactory("aws");
        ObjectStorage storage = aws.createStorage();
        storage.putObject("a", "k", new byte[] {1});
        assertNull(storage.getObject("b", "k"));
        assertNull(aws.createKeyVault().getSecret("nope"));
    }

    @Test
    @DisplayName("Registry is case-insensitive and rejects unknown names")
    void testRegistryLookup() {
        assertEquals("AWS", CloudProviderRegistry.getFactory("AWS").getCloudProvider());
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> CloudProviderRegistry.getFactory("azure_not_registered"));
        assertTrue(error.getMessage().contains("Unknown cloud provider"));
    }

    @Test
    @DisplayName("register adds a provider under a lower-cased name")
    void testRegister() {
        // The registry has no unregister, so use a name no other test reads.
        CloudProviderRegistry.register("Edge-V3-Test", new GcpCloudFactory());
        assertEquals("GCP", CloudProviderRegistry.getFactory("edge-v3-test").getCloudProvider());
    }

    @Test
    @DisplayName("Each create call returns an independent resource")
    void testIndependentResources() {
        CloudFactory aws = CloudProviderRegistry.getFactory("aws");
        ComputeInstance first = aws.createCompute();
        ComputeInstance second = aws.createCompute();
        first.launch("t3.micro");
        assertEquals("STOPPED", second.getStatus());
    }
}
