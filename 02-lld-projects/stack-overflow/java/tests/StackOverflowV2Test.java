import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import v2_extended.StackOverflowService;
import v2_extended.models.*;
import v2_extended.enums.VoteType;

/**
 * Tests for Stack Overflow v2 Extended (package v2_extended).
 *
 * v2_extended is currently an exact copy of v1_basic apart from the package
 * rename (verified with a package-normalized diff of every file), so these
 * tests pin the behaviour the two folders share. The copy is listed under
 * follow-ups in the pull request.
 *
 * Like v1, v2_extended has no resetInstance(): the service is a process-wide
 * singleton, so every test registers fresh user ids and unique keywords.
 */
public class StackOverflowV2Test {

    private static int uid = 0;

    private StackOverflowService service;

    @BeforeEach
    void setUp() {
        service = StackOverflowService.getInstance();
    }

    private User register(String name) {
        User user = new User("v2u-" + (++uid), name);
        service.registerUser(user);
        return user;
    }

    @Test
    @DisplayName("Users can register, post a question and answer it")
    void testQuestionAnswerFlow() {
        User alice = register("alice");
        User bob = register("bob");

        Question q = service.postQuestion(
                alice.getId(), "What is Python?", "Explain the basics", "python");
        assertNotNull(q);
        assertTrue(q.getId().startsWith("Q-"));
        assertEquals("What is Python?", q.getTitle());

        Answer a = service.postAnswer(bob.getId(), q.getId(), "An answer");
        assertNotNull(a);
        assertTrue(a.getId().startsWith("A-"));
        assertEquals(1, q.getAnswers().size());
        assertEquals("bob", a.getAuthor().getUsername());
    }

    @Test
    @DisplayName("Unknown user or question ids return null instead of posting")
    void testUnknownIdsReturnNull() {
        User bob = register("bob");

        assertNull(service.postQuestion("v2-no-such-user", "T", "C", "t"));
        assertNull(service.postAnswer(bob.getId(), "Q-999999", "An answer"));
    }

    @Test
    @DisplayName("v2 voting matches v1: every vote call moves the count")
    void testVotingAccumulates() {
        User alice = register("alice");
        Question q = service.postQuestion(alice.getId(), "Q", "Body", "q");

        service.vote(q.getId(), VoteType.UPVOTE);
        service.vote(q.getId(), VoteType.UPVOTE);
        assertEquals(2, q.getVotes());

        service.vote(q.getId(), VoteType.DOWNVOTE);
        assertEquals(1, q.getVotes());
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
        service.postQuestion(alice.getId(), "Title " + marker, "Body", "t");
        service.postQuestion(alice.getId(), "Nothing relevant", "Nothing here", "t");

        List<Question> results = service.search(marker.toUpperCase());
        assertEquals(1, results.size());
        assertTrue(results.get(0).getTitle().contains(marker));
        assertTrue(service.search(marker + "-absent").isEmpty());
    }
}
