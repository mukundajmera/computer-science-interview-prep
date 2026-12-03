import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.List;

import mediator.v1.*;

public class MediatorTest {

    private static class TestUser extends User {
        List<String> receivedMessages = new ArrayList<>();
        List<String> receivedSenders = new ArrayList<>();

        public TestUser(ChatMediator mediator, String name) {
            super(mediator, name);
        }

        @Override
        public void send(String message) {
            mediator.sendMessage(message, this);
        }

        @Override
        public void receive(String message, String from) {
            receivedMessages.add(message);
            receivedSenders.add(from);
        }
    }

    @Test
    @DisplayName("User broadcasts message to other users via ChatRoom")
    void testUserBroadcastsMessageToOtherUsers() {
        ChatRoom chatRoom = new ChatRoom();
        TestUser alice = new TestUser(chatRoom, "Alice");
        TestUser bob = new TestUser(chatRoom, "Bob");

        chatRoom.addUser(alice);
        chatRoom.addUser(bob);

        alice.send("Hello Bob!");

        assertEquals(1, bob.receivedMessages.size());
        assertEquals("Hello Bob!", bob.receivedMessages.get(0));
        assertEquals("Alice", bob.receivedSenders.get(0));

        assertEquals(0, alice.receivedMessages.size());
    }

    @Test
    @DisplayName("Adding multiple users distributes messages to all other participants")
    void testAddingUsersIncreasesChatParticipants() {
        ChatRoom chatRoom = new ChatRoom();
        TestUser u1 = new TestUser(chatRoom, "U1");
        TestUser u2 = new TestUser(chatRoom, "U2");
        TestUser u3 = new TestUser(chatRoom, "U3");

        chatRoom.addUser(u1);
        chatRoom.addUser(u2);
        chatRoom.addUser(u3);

        u1.send("Group announcement");

        assertEquals(0, u1.receivedMessages.size());
        assertEquals(1, u2.receivedMessages.size());
        assertEquals(1, u3.receivedMessages.size());
    }

    @Test
    @DisplayName("Concrete ChatUser interactions complete without throwing exceptions")
    void testDirectSendDoesNotThrow() {
        ChatMediator mediator = new ChatRoom();
        ChatUser user1 = new ChatUser(mediator, "John");
        ChatUser user2 = new ChatUser(mediator, "Jane");

        mediator.addUser(user1);
        mediator.addUser(user2);

        assertDoesNotThrow(() -> user1.send("Hi Jane"));
        assertDoesNotThrow(() -> user2.send("Hi John"));
    }
}
