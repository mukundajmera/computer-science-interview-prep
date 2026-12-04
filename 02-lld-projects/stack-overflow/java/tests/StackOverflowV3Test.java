package v3_optimized;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

/**
 * Tests for Stack Overflow v3 Optimized (package v3_optimized).
 *
 * The live v3 classes are the package-private ones declared in Post.java
 * (User, Question, Answer, Comment, Post, Vote, VoteType, Tag): the service
 * resolves those, and the public classes under models/ and enums/ are unused
 * duplicates. This test sits in the v3_optimized package so it can exercise
 * the live API, which is not visible outside the package.
 *
 * v3 adds comments, per-user votes with change support, accepted answers
 * restricted to the question author, tag and keyword search, top questions
 * and top users, and sorted answers (accepted first, then by score).
 */
public class StackOverflowV3Test {

    private StackOverflowService service;

    @BeforeEach
    void setUp() {
        StackOverflowService.resetInstance();
        service = StackOverflowService.getInstance();
    }

    private User register(String id, String name) {
        User user = new User(id, name, id + "@test.com");
        assertTrue(service.registerUser(user), "registration of " + id + " should succeed");
        return user;
    }

    private static int postNumber(String postId) {
        return Integer.parseInt(postId.substring("POST-".length()));
    }

    @Test
    @DisplayName("Registration returns true and rejects duplicates and null")
    void testRegistration() {
        User alice = new User("U1", "Alice", "alice@test.com");
        assertTrue(service.registerUser(alice));
        assertFalse(service.registerUser(new User("U1", "Alice Again", "x@test.com")));
        assertFalse(service.registerUser(null));
        assertSame(alice, service.getUser("U1"));
        assertEquals(1, service.getUserCount());
    }

    @Test
    @DisplayName("Questions and answers are stored and counted")
    void testPostFlow() {
        User alice = register("U1", "Alice");
        User bob = register("U2", "Bob");

        Question q = service.postQuestion("U1", "What is Java?", "Basics", Arrays.asList("java"));
        assertNotNull(q);
        assertTrue(q.getPostId().startsWith("POST-"));
        assertTrue(q.hasTag("JAVA"), "tags match case-insensitively");
        assertEquals(1, service.getQuestionCount());

        Answer a = service.postAnswer("U2", q.getPostId(), "An answer");
        assertNotNull(a);
        assertEquals(1, q.getAnswers().size());
        assertEquals(1, bob.getAnswers().size());
        assertSame(q, service.getQuestion(q.getPostId()));
        assertSame(a, service.getPost(a.getPostId()));

        assertNull(service.postQuestion("NOPE", "T", "C", new ArrayList<String>()));
        assertNull(service.postAnswer("U2", "POST-999999", "nope"));
    }

    @Test
    @DisplayName("Votes are per-user: duplicates rejected, changes reverse the old vote")
    void testVoteLifecycle() {
        User alice = register("U1", "Alice");
        User bob = register("U2", "Bob");
        for (int i = 0; i < 5; i++) alice.updateReputation(10); // headroom: 51
        Question q = service.postQuestion("U1", "Q", "Body", new ArrayList<String>());

        assertTrue(service.vote("U2", q.getPostId(), VoteType.UPVOTE));
        assertEquals(1, q.getScore());
        assertEquals(61, alice.getReputation()); // +10 for the upvote

        // a repeated vote of the same type is rejected
        assertFalse(service.vote("U2", q.getPostId(), VoteType.UPVOTE));
        assertEquals(1, q.getScore());

        // switching vote type is allowed
        assertTrue(service.vote("U2", q.getPostId(), VoteType.DOWNVOTE));
        assertEquals(-1, q.getScore());
        assertEquals(49, alice.getReputation()); // 61 - 10 reversed - 2 applied
    }

    @Test
    @DisplayName("Voting on your own post is rejected")
    void testSelfVoteRejected() {
        User alice = register("U1", "Alice");
        Question q = service.postQuestion("U1", "Q", "Body", new ArrayList<String>());

        assertFalse(service.vote("U1", q.getPostId(), VoteType.UPVOTE));
        assertEquals(0, q.getScore());
    }

    @Test
    @DisplayName("Reputation gates exist on User but are not enforced by the service")
    void testReputationGatesNotEnforced() {
        User alice = register("U1", "Alice");
        User bob = register("U2", "Bob");
        Question q = service.postQuestion("U1", "Q", "Body", new ArrayList<String>());

        // Current v3 behaviour: canVote()/canComment() return false at
        // reputation 1, yet the service accepts the vote and the comment
        // anyway. Pinned as-is; see follow-ups.
        assertFalse(bob.canVote());
        assertFalse(bob.canComment());
        assertTrue(service.vote("U2", q.getPostId(), VoteType.UPVOTE));
        assertNotNull(service.addComment("U2", q.getPostId(), "low rep comment"));
        assertEquals(1, q.getComments().size());
    }

    @Test
    @DisplayName("Comments attach to questions and answers in order")
    void testComments() {
        User alice = register("U1", "Alice");
        User bob = register("U2", "Bob");
        Question q = service.postQuestion("U1", "Q", "Body", new ArrayList<String>());
        Answer a = service.postAnswer("U2", q.getPostId(), "An answer");

        Comment first = service.addComment("U1", q.getPostId(), "first");
        Comment second = service.addComment("U2", q.getPostId(), "second");
        Comment onAnswer = service.addComment("U1", a.getPostId(), "on the answer");

        assertTrue(first.getCommentId().startsWith("CMT-"));
        assertEquals(Arrays.asList(first, second), q.getComments());
        assertEquals(1, a.getComments().size());
        assertSame(onAnswer, a.getComments().get(0));
        assertEquals("on the answer", onAnswer.getText());

        // commenting on an unknown post returns null
        assertNull(service.addComment("U1", "POST-999999", "nowhere"));
        // commenting as an unknown user returns null
        assertNull(service.addComment("NOPE", q.getPostId(), "ghost"));
    }

    @Test
    @DisplayName("Only the question author can accept an answer")
    void testAcceptAnswerAuthorization() {
        User alice = register("U1", "Alice");
        User bob = register("U2", "Bob");
        Question q = service.postQuestion("U1", "Q", "Body", new ArrayList<String>());
        Answer a = service.postAnswer("U2", q.getPostId(), "An answer");

        // the answer author cannot accept their own answer
        assertFalse(service.acceptAnswer("U2", a.getPostId()));
        assertFalse(a.isAccepted());

        assertTrue(service.acceptAnswer("U1", a.getPostId()));
        assertTrue(a.isAccepted());
        assertSame(a, q.getAcceptedAnswer());
        assertEquals(16, bob.getReputation()); // 1 + 15 acceptance bonus
    }

    @Test
    @DisplayName("Re-accepting moves the checkmark but never reclaims the old bonus")
    void testReAcceptKeepsOldBonus() {
        User alice = register("U1", "Alice");
        User bob = register("U2", "Bob");
        User carol = register("U3", "Carol");
        Question q = service.postQuestion("U1", "Q", "Body", new ArrayList<String>());
        Answer first = service.postAnswer("U2", q.getPostId(), "First");
        Answer second = service.postAnswer("U3", q.getPostId(), "Second");

        service.acceptAnswer("U1", first.getPostId());
        service.acceptAnswer("U1", second.getPostId());

        assertFalse(first.isAccepted());
        assertTrue(second.isAccepted());
        // Current v3 behaviour: the +15 bonus is granted on every acceptance
        // and never revoked from the previously accepted answer's author.
        assertEquals(16, bob.getReputation());
        assertEquals(16, carol.getReputation());
    }

    @Test
    @DisplayName("Tag and keyword search are case-insensitive")
    void testSearch() {
        User alice = register("U1", "Alice");
        service.postQuestion("U1", "Java Memory", "About heap dumps", Arrays.asList("Java"));
        service.postQuestion("U1", "Python Lists", "About lists", Arrays.asList("python"));

        assertEquals(1, service.searchByTag("JAVA").size());
        assertEquals(1, service.searchByKeyword("MEMORY").size());
        // keyword search also matches question content
        assertEquals(1, service.searchByKeyword("heap").size());
        assertTrue(service.searchByTag("cobol").isEmpty());
        assertTrue(service.searchByKeyword("cobol").isEmpty());
    }

    @Test
    @DisplayName("A sixth tag is dropped from the question but still indexed for search")
    void testSixthTagDivergence() {
        User alice = register("U1", "Alice");
        Question q = service.postQuestion("U1", "Q", "Body",
                Arrays.asList("t1", "t2", "t3", "t4", "t5", "t6"));

        // Current v3 behaviour: Question.addTag silently refuses the sixth
        // tag, but the service indexes every posted tag name anyway, so tag
        // search and the question's own tag list disagree. Pinned as-is.
        assertEquals(5, q.getTags().size());
        assertFalse(q.hasTag("t6"));
        assertTrue(service.searchByTag("t6").contains(q));
    }

    @Test
    @DisplayName("Top questions and top users come back in descending order")
    void testTopLists() {
        User alice = register("U1", "Alice");
        User bob = register("U2", "Bob");
        User carol = register("U3", "Carol");
        Question low = service.postQuestion("U1", "Low", "Body", new ArrayList<String>());
        Question high = service.postQuestion("U1", "High", "Body", new ArrayList<String>());
        Question mid = service.postQuestion("U1", "Mid", "Body", new ArrayList<String>());

        service.vote("U2", low.getPostId(), VoteType.UPVOTE);
        service.vote("U2", high.getPostId(), VoteType.UPVOTE);
        service.vote("U3", high.getPostId(), VoteType.UPVOTE);
        service.vote("U2", mid.getPostId(), VoteType.UPVOTE);
        service.vote("U3", mid.getPostId(), VoteType.DOWNVOTE);

        // scores: high 2, low 1, mid 0
        List<Question> top2 = service.getTopQuestions(2);
        assertEquals(Arrays.asList(high, low), top2);
        // asking for more than exists returns everything
        assertEquals(3, service.getTopQuestions(10).size());

        bob.updateReputation(100);
        carol.updateReputation(50);
        List<User> topUsers = service.getTopUsers(2);
        assertEquals(bob.getUserId(), topUsers.get(0).getUserId());
        assertEquals(carol.getUserId(), topUsers.get(1).getUserId());
    }

    @Test
    @DisplayName("Sorted answers put the accepted answer first, then by score")
    void testSortedAnswers() {
        User alice = register("U1", "Alice");
        User bob = register("U2", "Bob");
        User carol = register("U3", "Carol");
        User dan = register("U4", "Dan");
        Question q = service.postQuestion("U1", "Q", "Body", new ArrayList<String>());
        Answer popular = service.postAnswer("U2", q.getPostId(), "Popular");
        Answer accepted = service.postAnswer("U3", q.getPostId(), "Accepted");
        Answer quiet = service.postAnswer("U4", q.getPostId(), "Quiet");

        service.vote("U3", popular.getPostId(), VoteType.UPVOTE);
        service.vote("U4", popular.getPostId(), VoteType.UPVOTE);
        service.acceptAnswer("U1", accepted.getPostId());

        List<Answer> sorted = q.getSortedAnswers();
        // accepted answer first despite lower score
        assertSame(accepted, sorted.get(0));
        assertSame(popular, sorted.get(1));
        assertSame(quiet, sorted.get(2));
    }

    @Test
    @DisplayName("resetInstance clears users and questions but post ids keep climbing")
    void testResetKeepsCounterRunning() {
        User alice = register("U1", "Alice");
        Question before = service.postQuestion("U1", "Before", "Body", new ArrayList<String>());

        StackOverflowService.resetInstance();
        StackOverflowService fresh = StackOverflowService.getInstance();
        assertEquals(0, fresh.getUserCount());
        assertEquals(0, fresh.getQuestionCount());

        assertTrue(fresh.registerUser(new User("N1", "New", "new@test.com")));
        Question after = fresh.postQuestion("N1", "After", "Body", new ArrayList<String>());

        // Current v3 behaviour: the static post counter in Post is not part
        // of the singleton, so ids do not restart at POST-1 after a reset
        // (the Python v3 module resets its counter; this one does not).
        assertTrue(postNumber(after.getPostId()) > postNumber(before.getPostId()));
    }
}
