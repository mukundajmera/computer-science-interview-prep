import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import v1_basic.StackOverflowService;
import v1_basic.models.*;
import v1_basic.enums.VoteType;

/**
 * Tests for Stack Overflow v1 Basic (package v1_basic): users, questions,
 * answers, voting and keyword search.
 *
 * This suite replaces an older file of the same name that referenced an API
 * none of the version folders provide (a three-argument registerUser and a
 * resetInstance method), so it never compiled against the production code.
 * These tests exercise the real v1_basic API.
 *
 * v1_basic has no resetInstance(): the service is a process-wide singleton,
 * so every test registers fresh user ids and uses unique keywords.
 */
public class StackOverflowTest {

    private static int uid = 0;

    private StackOverflowService service;

    @BeforeEach
    void setUp() {
        service = StackOverflowService.getInstance();
    }

    private User register(String name) {
        User user = new User("v1u-" + (++uid), name);
        service.registerUser(user);
        return user;
    }

    @Test
    @DisplayName("Users can register and post a question")
    void testPostQuestion() {
        User alice = register("alice");

        Question q = service.postQuestion(
                alice.getId(), "What is Java?", "Explain the basics", "java", "intro");

        assertNotNull(q);
        assertTrue(q.getId().startsWith("Q-"), "question ids carry the Q- prefix");
        assertEquals("What is Java?", q.getTitle());
        assertEquals("alice", q.getAuthor().getUsername());
        assertEquals(0, q.getVotes());
    }

    @Test
    @DisplayName("Posting a question for an unknown user returns null")
    void testPostQuestionUnknownUser() {
        assertNull(service.postQuestion("v1-no-such-user", "T", "C", "t"));
    }

    @Test
    @DisplayName("Answers link the question and the author")
    void testPostAnswer() {
        User alice = register("alice");
        User bob = register("bob");
        Question q = service.postQuestion(alice.getId(), "Q", "Body", "q");

        Answer a = service.postAnswer(bob.getId(), q.getId(), "An answer");

        assertNotNull(a);
        assertTrue(a.getId().startsWith("A-"), "answer ids carry the A- prefix");
        assertEquals(1, q.getAnswers().size());
        assertSame(a, q.getAnswers().get(0));
        assertEquals("bob", a.getAuthor().getUsername());
    }

    @Test
    @DisplayName("Answering an unknown question returns null")
    void testPostAnswerUnknownQuestion() {
        User bob = register("bob");

        assertNull(service.postAnswer(bob.getId(), "Q-999999", "An answer"));
    }

    @Test
    @DisplayName("v1 voting has no per-user tracking: every call moves the count")
    void testVotingAccumulates() {
        User alice = register("alice");
        Question q = service.postQuestion(alice.getId(), "Q", "Body", "q");

        // Current v1 behaviour: votes are not attributed to a voter, so the
        // same caller can vote twice and both votes count. Pinned as-is.
        service.vote(q.getId(), VoteType.UPVOTE);
        service.vote(q.getId(), VoteType.UPVOTE);
        assertEquals(2, q.getVotes());

        service.vote(q.getId(), VoteType.DOWNVOTE);
        assertEquals(1, q.getVotes());
    }

    @Test
    @DisplayName("Voting on an unknown or unprefixed id is a no-op")
    void testVoteUnknownId() {
        User alice = register("alice");
        Question q = service.postQuestion(alice.getId(), "Q", "Body", "q");

        service.vote("Q-999999", VoteType.UPVOTE);   // unknown question id
        service.vote("X-1", VoteType.UPVOTE);        // prefix matches neither branch

        assertEquals(0, q.getVotes());
    }

    @Test
    @DisplayName("Accepting an answer marks it accepted")
    void testAcceptAnswer() {
        User alice = register("alice");
        User bob = register("bob");
        Question q = service.postQuestion(alice.getId(), "Q", "Body", "q");
        Answer a = service.postAnswer(bob.getId(), q.getId(), "An answer");

        assertFalse(a.isAccepted());
        service.acceptAnswer(a.getId());
        assertTrue(a.isAccepted());
    }

    @Test
    @DisplayName("Keyword search matches title and content, case-insensitive")
    void testSearch() {
        User alice = register("alice");
        String marker = "zqkw" + (++uid);
        service.postQuestion(alice.getId(), "Title without the word", "About " + marker + " heaps", "t");
        service.postQuestion(alice.getId(), "Nothing relevant", "Nothing here", "t");

        List<Question> upper = service.search(marker.toUpperCase());
        assertEquals(1, upper.size());
        assertTrue(upper.get(0).getContent().contains(marker));

        assertTrue(service.search(marker + "-absent").isEmpty());
    }
}
