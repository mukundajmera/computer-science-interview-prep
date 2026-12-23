package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ThreadAggregatorTest {

    @Test
    public void testGroupMessagesIntoThreadsNormalCase() {
        EmailMessage root = new EmailMessage("a@test.com", null, null, null, "Subject", "Body", null, null, null);
        EmailMessage reply = new EmailMessage("b@test.com", null, null, null, "Re: Subject", "Body", null, root.getMessageId(), null);
        
        List<EmailMessage> messages = Arrays.asList(root, reply);
        List<List<EmailMessage>> threads = ThreadAggregator.groupMessagesIntoThreads(messages);
        
        Assertions.assertEquals(1, threads.size(), "Should group into one thread");
        Assertions.assertEquals(2, threads.get(0).size(), "Thread should contain both messages");
    }

    @Test
    public void testGroupMessagesIntoThreadsEmptyInput() {
        List<EmailMessage> messages = new ArrayList<>();
        List<List<EmailMessage>> threads = ThreadAggregator.groupMessagesIntoThreads(messages);
        
        Assertions.assertEquals(0, threads.size(), "Empty input should return empty list");
    }

    @Test
    public void testGroupMessagesIntoThreadsHandlesNullReferences() {
        // Testing that the aggregator doesn't throw NullPointerException when references are null
        EmailMessage msg = new EmailMessage("a@test.com", null, null, null, "Subject", "Body", null, null, null);
        List<EmailMessage> messages = Arrays.asList(msg);
        
        List<List<EmailMessage>> threads = Assertions.assertDoesNotThrow(() -> {
            return ThreadAggregator.groupMessagesIntoThreads(messages);
        });
        
        Assertions.assertEquals(1, threads.size());
        Assertions.assertEquals(msg.getMessageId(), threads.get(0).get(0).getMessageId());
    }
}
