import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

class CloudServicesFacadeV3Test {

    private ComputeService compute;
    private CloudDeploymentFacade facade;

    @BeforeEach
    void setUp() {
        compute = new ComputeService();
        facade = new CloudDeploymentFacade(new ObjectStorageService(), compute,
            new QueueService(), new MonitoringService());
    }

    @Test
    @DisplayName("deployService coordinates all four subsystems")
    void testDeploy() {
        DeploymentSummary summary = facade.deployService("feed-api", "build/feed-api.zip", 2);
        assertEquals("s3://deployments/feed-api/feed-api.zip", summary.getArtifactUri());
        assertEquals(List.of("vm-feed-api-1", "vm-feed-api-2"), summary.getInstanceIds());
        assertEquals("queue-feed-api", summary.getQueueName());
        assertEquals("/dashboards/feed-api", summary.getDashboardUrl());
        assertEquals(summary.getInstanceIds(), compute.getRunningInstances());
    }

    @Test
    @DisplayName("Artifact URI uses only the file name")
    void testArtifactName() {
        assertEquals("s3://deployments/svc/app.tar",
            facade.deployService("svc", "a/b/c/app.tar", 1).getArtifactUri());
        assertEquals("s3://deployments/svc2/app.tar",
            facade.deployService("svc2", "app.tar", 1).getArtifactUri());
    }

    @Test
    @DisplayName("Rollback stops only that deployment's instances")
    void testRollbackScope() {
        DeploymentSummary first = facade.deployService("feed-api", "feed.zip", 2);
        facade.deployService("search-api", "search.zip", 1);
        assertEquals(List.of("vm-feed-api-1", "vm-feed-api-2"), facade.rollback(first));
        assertEquals(List.of("vm-search-api-1"), compute.getRunningInstances());
    }

    @Test
    @DisplayName("Rolling back twice is harmless")
    void testRollbackTwice() {
        DeploymentSummary summary = facade.deployService("svc", "a.zip", 1);
        facade.rollback(summary);
        assertEquals(List.of("vm-svc-1"), facade.rollback(summary));
        assertTrue(compute.getRunningInstances().isEmpty());
    }

    @Test
    @DisplayName("Blank service name is rejected before any subsystem runs")
    void testBlankName() {
        assertThrows(IllegalArgumentException.class, () -> facade.deployService(" ", "a.zip", 1));
        assertTrue(compute.getRunningInstances().isEmpty());
    }

    @Test
    @DisplayName("Missing artifact path is rejected before instances start")
    void testMissingArtifact() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> facade.deployService("svc", null, 1));
        assertTrue(error.getMessage().contains("artifactPath is required"));
        assertTrue(compute.getRunningInstances().isEmpty());
    }

    @Test
    @DisplayName("Non-positive worker count is rejected")
    void testBadWorkerCount() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> facade.deployService("svc", "a.zip", 0));
        assertTrue(error.getMessage().contains("workerCount must be positive"));
        assertTrue(compute.getRunningInstances().isEmpty());
    }

    @Test
    @DisplayName("Summary instance list and running list are read-only copies")
    void testReadOnlyLists() {
        DeploymentSummary summary = facade.deployService("svc", "a.zip", 1);
        assertThrows(UnsupportedOperationException.class, () -> summary.getInstanceIds().add("x"));
        assertThrows(UnsupportedOperationException.class, () -> compute.getRunningInstances().clear());
    }
}
