import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SubscriberDAGTest {

    @Test
    public void testIsEligibleWithoutDependenciesReturnsTrue() {
        SubscriberDAG dag = new SubscriberDAG("test-topic");
        Message msg = new Message("m1", "payload");
        
        // No dependencies added, should be eligible by default
        boolean eligible = dag.isEligible("group1", msg);
        
        Assertions.assertTrue(eligible, "Message should be eligible when no dependencies exist");
    }

    @Test
    public void testIsEligibleWithDependencyRequiresAck() {
        SubscriberDAG dag = new SubscriberDAG("test-topic");
        Message msg = new Message("m1", "payload");
        
        // group2 depends on group1
        dag.addDependency("group1", "group2");
        
        // Should not be eligible for group2 because group1 hasn't acked
        boolean eligible = dag.isEligible("group2", msg);
        
        Assertions.assertFalse(eligible, "Message should not be eligible for child group before parent acks");
    }

    @Test
    public void testRecordAckEnablesEligibility() {
        SubscriberDAG dag = new SubscriberDAG("test-topic");
        Message msg = new Message("m1", "payload");
        
        dag.addDependency("group1", "group2");
        
        // Record ack for parent
        dag.recordAck("group1", msg);
        
        // Now it should be eligible
        boolean eligible = dag.isEligible("group2", msg);
        
        Assertions.assertTrue(eligible, "Message should be eligible after parent group acks");
    }
}
