package mediator.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class ChatUserTest {

    @Test
    public void testGetNameReturnsCorrectName() {
        ChatMediator mediator = new ChatRoom();
        ChatUser user = new ChatUser(mediator, "Alice");
        Assertions.assertEquals("Alice", user.getName(), "The user name should match the constructor input.");
    }

    @Test
    public void testSendWithEmptyMessage() {
        ChatMediator mediator = new ChatRoom();
        ChatUser user = new ChatUser(mediator, "Bob");
        // The ChatRoom implementation uses Objects.requireNonNull for the message.
        // Sending an empty string is valid, but null would throw.
        Assertions.assertDoesNotThrow(() -> user.send(""), "Sending an empty string should be allowed.");
    }

    @Test
    public void testConstructorRejectsNullMediator() {
        Assertions.assertThrows(NullPointerException.class, () -> {
            new ChatUser(null, "Charlie");
        }, "Constructor should throw NullPointerException when mediator is null.");
    }
}
