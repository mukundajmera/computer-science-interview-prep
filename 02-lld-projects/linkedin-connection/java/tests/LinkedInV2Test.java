package v2_extended;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Tests for the v2-extended track of the LinkedIn connection example.
 * v2 User and NetworkService match v1 apart from the package; v2 adds RecommendationStrategy.java.
 */
class LinkedInV2Test {

    private NetworkService net;

    @BeforeEach
    void setUp() {
        NetworkService.resetInstance();
        net = NetworkService.getInstance();
    }

    @AfterEach
    void tearDown() {
        NetworkService.resetInstance();
    }

    private User make(String id) {
        User u = new User(id, "Name " + id, id.toLowerCase() + "@x.org");
        assertTrue(net.registerUser(u));
        return u;
    }

    private ConnectionRequest connect(String a, String b) {
        ConnectionRequest r = net.sendConnectionRequest(a, b);
        assertNotNull(r);
        assertTrue(net.acceptRequest(r.getRequestId()));
        return r;
    }

    private static String capture(Runnable r) {
        PrintStream old = System.out;
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buf));
        try {
            r.run();
        } finally {
            System.setOut(old);
        }
        return buf.toString();
    }

    private static void backdate(ConnectionRequest r, LocalDateTime when) throws Exception {
        Field f = ConnectionRequest.class.getDeclaredField("createdAt");
        f.setAccessible(true);
        f.set(r, when);
    }

    // ---- User ----

    @Test
    @DisplayName("empty or null user id is rejected")
    void emptyUserIdRejected() {
        assertThrows(IllegalArgumentException.class, () -> new User("", "N", "e@x.org"));
        assertThrows(IllegalArgumentException.class, () -> new User(null, "N", "e@x.org"));
    }

    @Test
    @DisplayName("short constructor gives empty headline and company, long one maps null to empty")
    void userDefaults() {
        User a = new User("U1", "Ann", "a@x.org");
        assertEquals("", a.getHeadline());
        assertEquals("", a.getCompany());
        User b = new User("U2", "Bob", "b@x.org", null, null);
        assertEquals("", b.getHeadline());
        assertEquals("", b.getCompany());
        User c = new User("U3", "Cy", "c@x.org", "Dev", "Acme");
        assertEquals("Dev", c.getHeadline());
        assertEquals("Acme", c.getCompany());
        c.setCompany("Beta");
        c.setName("Cyrus");
        c.setHeadline("Lead");
        c.setEmail("cy@x.org");
        assertEquals("Beta", c.getCompany());
        assertEquals("Cyrus", c.getName());
        assertEquals("Lead", c.getHeadline());
        assertEquals("cy@x.org", c.getEmail());
    }

    @Test
    @DisplayName("equality and hash use the id only")
    void equalityUsesId() {
        User a1 = new User("U1", "Ann", "a@x.org");
        User a2 = new User("U1", "Other", "o@x.org");
        User b = new User("U2", "Ann", "a@x.org");
        assertEquals(a1, a2);
        assertEquals(a1.hashCode(), a2.hashCode());
        assertNotEquals(a1, b);
        assertNotEquals(a1.hashCode(), b.hashCode());
        assertNotEquals(a1, "U1");
        assertEquals(2, new HashSet<>(Arrays.asList(a1, a2, b)).size());
    }

    @Test
    @DisplayName("User.toString")
    void userToString() {
        assertEquals("User{id=U1, name=Ann, connections=0}", new User("U1", "Ann", "a@x.org").toString());
    }

    @Test
    @DisplayName("addConnection ignores self and null, is one-directional, and does not duplicate")
    void addConnectionRules() {
        User a = new User("U1", "A", "a@x.org");
        User b = new User("U2", "B", "b@x.org");
        a.addConnection(a);
        a.addConnection(null);
        assertEquals(0, a.getConnectionCount());
        a.addConnection(b);
        a.addConnection(b);
        assertEquals(1, a.getConnectionCount());
        assertTrue(a.isConnectedTo(b));
        assertFalse(b.isConnectedTo(a));
    }

    @Test
    @DisplayName("removeConnection of a stranger is a no-op and getConnections is a copy")
    void removeAndCopy() {
        User a = new User("U1", "A", "a@x.org");
        User b = new User("U2", "B", "b@x.org");
        a.removeConnection(b);
        a.addConnection(b);
        a.getConnections().clear();
        assertEquals(1, a.getConnectionCount());
        a.removeConnection(b);
        assertFalse(a.isConnectedTo(b));
    }

    @Test
    @DisplayName("mutual connections")
    void mutualConnections() {
        User a = new User("A", "A", "a@x.org");
        User b = new User("B", "B", "b@x.org");
        User c = new User("C", "C", "c@x.org");
        User d = new User("D", "D", "d@x.org");
        a.addConnection(c);
        a.addConnection(d);
        b.addConnection(c);
        assertEquals(Collections.singleton(c), a.getMutualConnections(b));
        assertTrue(a.getMutualConnections(null).isEmpty());
        assertTrue(b.getMutualConnections(d).isEmpty());
    }

    // ---- ConnectionRequest ----

    @Test
    @DisplayName("a new request is pending and carries its parties and message")
    void newRequest() {
        User a = new User("A", "A", "a@x.org");
        User b = new User("B", "B", "b@x.org");
        ConnectionRequest r = new ConnectionRequest(a, b, "hi");
        assertTrue(r.isPending());
        assertEquals(RequestStatus.PENDING, r.getStatus());
        assertEquals("hi", r.getMessage());
        assertSame(a, r.getSender());
        assertSame(b, r.getReceiver());
        assertNull(new ConnectionRequest(a, b).getMessage());
        assertEquals("ConnectionRequest{id=" + r.getRequestId() + ", from=A, to=B, status=PENDING}", r.toString());
    }

    @Test
    @DisplayName("request ids rise by one")
    void requestIdsRise() {
        User a = new User("A", "A", "a@x.org");
        User b = new User("B", "B", "b@x.org");
        ConnectionRequest r1 = new ConnectionRequest(a, b);
        ConnectionRequest r2 = new ConnectionRequest(a, b);
        assertEquals(Integer.parseInt(r1.getRequestId().substring(4)) + 1,
                Integer.parseInt(r2.getRequestId().substring(4)));
    }

    @Test
    @DisplayName("self or null parties are rejected")
    void badParties() {
        User a = new User("A", "A", "a@x.org");
        User b = new User("B", "B", "b@x.org");
        assertThrows(IllegalArgumentException.class, () -> new ConnectionRequest(a, a));
        assertThrows(IllegalArgumentException.class, () -> new ConnectionRequest(null, b));
        assertThrows(IllegalArgumentException.class, () -> new ConnectionRequest(a, null));
    }

    @Test
    @DisplayName("accept connects both sides, other transitions then fail")
    void acceptAndTransitions() {
        User a = new User("A", "A", "a@x.org");
        User b = new User("B", "B", "b@x.org");
        ConnectionRequest r = new ConnectionRequest(a, b);
        assertTrue(r.accept());
        assertEquals(RequestStatus.ACCEPTED, r.getStatus());
        assertTrue(a.isConnectedTo(b));
        assertTrue(b.isConnectedTo(a));
        assertFalse(r.accept());
        assertFalse(r.reject());
        assertFalse(r.withdraw());
    }

    @Test
    @DisplayName("reject and withdraw set their status and block the other transitions")
    void rejectAndWithdraw() {
        User a = new User("A", "A", "a@x.org");
        User b = new User("B", "B", "b@x.org");
        ConnectionRequest r1 = new ConnectionRequest(a, b);
        assertTrue(r1.reject());
        assertEquals(RequestStatus.REJECTED, r1.getStatus());
        assertFalse(r1.accept());
        assertFalse(a.isConnectedTo(b));
        ConnectionRequest r2 = new ConnectionRequest(a, b);
        assertTrue(r2.withdraw());
        assertEquals(RequestStatus.WITHDRAWN, r2.getStatus());
        assertFalse(r2.reject());
        assertFalse(r2.accept());
    }

    @Test
    @DisplayName("a request expires after 30 days and accept marks it EXPIRED")
    void expiry() throws Exception {
        User a = new User("A", "A", "a@x.org");
        User b = new User("B", "B", "b@x.org");
        ConnectionRequest r = new ConnectionRequest(a, b);
        backdate(r, LocalDateTime.now().minusDays(29).minusHours(23));
        assertFalse(r.isExpired());
        backdate(r, LocalDateTime.now().minusDays(30).minusMinutes(1));
        assertTrue(r.isExpired());
        assertFalse(r.accept());
        assertEquals(RequestStatus.EXPIRED, r.getStatus());
        assertFalse(a.isConnectedTo(b));
    }

    // ---- NetworkService ----

    @Test
    @DisplayName("singleton and reset")
    void singletonAndReset() {
        assertSame(net, NetworkService.getInstance());
        NetworkService.resetInstance();
        assertNotSame(net, NetworkService.getInstance());
    }

    @Test
    @DisplayName("registerUser rejects duplicates and null")
    void registerRules() {
        User a = make("U1");
        assertFalse(net.registerUser(new User("U1", "Dup", "d@x.org")));
        assertFalse(net.registerUser(null));
        assertSame(a, net.getUser("U1"));
        assertNull(net.getUser("nope"));
        assertEquals(1, net.getUserCount());
        assertEquals(1, net.getAllUsers().size());
    }

    @Test
    @DisplayName("send records the request on both users and prints a line")
    void sendRecords() {
        User a = make("U1");
        User b = make("U2");
        final ConnectionRequest[] box = new ConnectionRequest[1];
        String out = capture(() -> box[0] = net.sendConnectionRequest("U1", "U2", "hello"));
        assertTrue(out.contains("Name U1 sent connection request to Name U2"));
        assertEquals(Collections.singletonList(box[0]), a.getSentRequests());
        assertEquals(Collections.singletonList(box[0]), b.getReceivedRequests());
        assertEquals(Collections.singletonList(box[0]), net.getPendingRequests("U2"));
        assertEquals("hello", box[0].getMessage());
    }

    @Test
    @DisplayName("send refusals: unknown, self, duplicate pending, already connected")
    void sendRefusals() {
        make("U1");
        make("U2");
        assertNull(net.sendConnectionRequest("U1", "ZZ"));
        assertNull(net.sendConnectionRequest("ZZ", "U1"));
        assertNull(net.sendConnectionRequest("U1", "U1"));
        assertNotNull(net.sendConnectionRequest("U1", "U2"));
        assertNull(net.sendConnectionRequest("U1", "U2"));
        net.acceptRequest(net.getPendingRequests("U2").get(0).getRequestId());
        assertNull(net.sendConnectionRequest("U2", "U1"));
    }

    @Test
    @DisplayName("accept connects both users and clears the pending entry")
    void acceptClears() {
        make("U1");
        make("U2");
        ConnectionRequest r = net.sendConnectionRequest("U1", "U2");
        assertTrue(net.acceptRequest(r.getRequestId()));
        assertTrue(net.areConnected("U1", "U2"));
        assertTrue(net.areConnected("U2", "U1"));
        assertFalse(net.acceptRequest(r.getRequestId()));
        assertFalse(net.acceptRequest("REQ-none"));
    }

    @Test
    @DisplayName("reject and withdraw through the service clear the entry and allow a new request")
    void rejectAndWithdrawThroughService() {
        make("U1");
        make("U2");
        ConnectionRequest r = net.sendConnectionRequest("U1", "U2");
        assertTrue(net.rejectRequest(r.getRequestId()));
        assertFalse(net.rejectRequest(r.getRequestId()));
        assertFalse(net.areConnected("U1", "U2"));
        ConnectionRequest r2 = net.sendConnectionRequest("U1", "U2");
        assertNotNull(r2);
        assertTrue(net.withdrawRequest(r2.getRequestId()));
        assertFalse(net.withdrawRequest(r2.getRequestId()));
        assertFalse(net.withdrawRequest("REQ-none"));
        assertFalse(net.acceptRequest(r2.getRequestId()));
        assertNotNull(net.sendConnectionRequest("U1", "U2"));
    }

    @Test
    @DisplayName("rejected request stays in the receiver's history but not in pending")
    void rejectedHistory() {
        User b = make("U2");
        make("U1");
        ConnectionRequest r = net.sendConnectionRequest("U1", "U2");
        net.rejectRequest(r.getRequestId());
        assertEquals(1, b.getReceivedRequests().size());
        assertTrue(net.getPendingRequests("U2").isEmpty());
        assertTrue(net.getPendingRequests("ZZ").isEmpty());
    }

    @Test
    @DisplayName("an expired request cannot be accepted and stays in the pending map")
    void expiredStaysInMap() throws Exception {
        // Pinned as current behavior: acceptRequest removes the entry only when
        // accept() succeeds, so an expired request is left in pendingRequests.
        make("U1");
        make("U2");
        ConnectionRequest r = net.sendConnectionRequest("U1", "U2");
        backdate(r, LocalDateTime.now().minusDays(31));
        assertTrue(net.getPendingRequests("U2").isEmpty());
        assertFalse(net.acceptRequest(r.getRequestId()));
        assertEquals(RequestStatus.EXPIRED, r.getStatus());
        assertFalse(net.withdrawRequest(r.getRequestId()));
        assertFalse(net.areConnected("U1", "U2"));
    }

    @Test
    @DisplayName("removeConnection removes both sides")
    void removeBothSides() {
        make("U1");
        make("U2");
        connect("U1", "U2");
        assertTrue(net.removeConnection("U1", "U2"));
        assertFalse(net.areConnected("U1", "U2"));
        assertFalse(net.areConnected("U2", "U1"));
        assertFalse(net.removeConnection("U1", "ZZ"));
    }

    @Test
    @DisplayName("connections, mutual connections and areConnected with unknown users")
    void queries() {
        for (String id : new String[] {"A", "B", "C", "D"}) {
            make(id);
        }
        connect("A", "C");
        connect("B", "C");
        connect("A", "D");
        assertEquals(2, net.getConnections("A").size());
        assertTrue(net.getConnections("ZZ").isEmpty());
        assertEquals(1, net.getMutualConnections("A", "B").size());
        assertTrue(net.getMutualConnections("A", "ZZ").isEmpty());
        assertFalse(net.areConnected("A", "ZZ"));
        assertFalse(net.areConnected("ZZ", "A"));
    }

    @Test
    @DisplayName("total connection count counts each pair once and floors one-sided links")
    void totalCount() {
        User a = make("A");
        User b = make("B");
        make("C");
        connect("A", "B");
        connect("B", "C");
        assertEquals(2, net.getTotalConnectionCount());
        // Pinned as current behavior: the total is the sum of counts / 2, so a
        // link stored on one side only adds nothing.
        User d = make("D");
        d.addConnection(a);
        assertEquals(2, net.getTotalConnectionCount());
    }

    // ---- skills, endorsement and degree ----

    @Test
    @DisplayName("addSkill ignores blank names, keeps the first Skill and is case sensitive")
    void skills() {
        User u = make("U1");
        u.addSkill("Java");
        u.addSkill("  ");
        u.addSkill(null);
        u.addSkill("");
        Skill first = u.getSkill("Java");
        u.addSkill("Java");
        assertSame(first, u.getSkill("Java"));
        assertEquals("Java", first.getName());
        // Pinned as current behavior: keys are exact strings, so "java" is a different skill.
        assertNull(u.getSkill("java"));
        assertNull(u.getSkill("  "));
    }

    @Test
    @DisplayName("common skills are the names both users have")
    void commonSkills() {
        User a = make("A");
        User b = make("B");
        a.addSkill("Java");
        a.addSkill("Go");
        b.addSkill("Go");
        b.addSkill("Rust");
        assertEquals(Collections.singleton("Go"), a.getCommonSkills(b));
        assertTrue(a.getCommonSkills(null).isEmpty());
    }

    @Test
    @DisplayName("Skill endorsements count each endorser once")
    void skillEndorsements() {
        Skill s = new Skill("Java");
        User a = new User("A", "A", "a@x.org");
        assertEquals(0, s.getEndorsementCount());
        s.addEndorsement(a);
        s.addEndorsement(a);
        s.addEndorsement(null);
        assertEquals(1, s.getEndorsementCount());
        assertTrue(s.isEndorsedBy(a));
        assertFalse(s.isEndorsedBy(new User("B", "B", "b@x.org")));
    }

    @Test
    @DisplayName("endorseSkill needs a connection and an existing skill")
    void endorseRules() {
        User alice = make("ALICE");
        make("BOB");
        alice.addSkill("Java");
        assertFalse(net.endorseSkill("BOB", "ALICE", "Java"));
        connect("ALICE", "BOB");
        assertFalse(net.endorseSkill("BOB", "ALICE", "Rust"));
        assertFalse(net.endorseSkill("ZZ", "ALICE", "Java"));
        assertFalse(net.endorseSkill("BOB", "ZZ", "Java"));
        assertFalse(net.endorseSkill("ALICE", "ALICE", "Java"));
        assertTrue(net.endorseSkill("BOB", "ALICE", "Java"));
        assertEquals(1, alice.getSkill("Java").getEndorsementCount());
    }

    @Test
    @DisplayName("endorsing twice returns true both times but counts once")
    void endorseTwice() {
        // Pinned as current behavior: Skill.addEndorsement is a set add and
        // endorseSkill returns true whenever the skill exists.
        User alice = make("ALICE");
        make("BOB");
        alice.addSkill("Java");
        connect("ALICE", "BOB");
        assertTrue(net.endorseSkill("BOB", "ALICE", "Java"));
        assertTrue(net.endorseSkill("BOB", "ALICE", "Java"));
        assertEquals(1, alice.getSkill("Java").getEndorsementCount());
    }

    private void chain(String... ids) {
        for (String id : ids) {
            make(id);
        }
        for (int i = 0; i + 1 < ids.length; i++) {
            connect(ids[i], ids[i + 1]);
        }
    }

    @Test
    @DisplayName("degrees along a chain")
    void degrees() {
        chain("A", "B", "C", "D");
        assertEquals(1, net.getConnectionDegree("A", "B"));
        assertEquals(2, net.getConnectionDegree("A", "C"));
        assertEquals(3, net.getConnectionDegree("A", "D"));
        assertEquals(3, net.getConnectionDegree("D", "A"));
    }

    @Test
    @DisplayName("degree edge cases: same user, unknown, no path")
    void degreeEdges() {
        chain("A", "B");
        make("X");
        assertEquals(0, net.getConnectionDegree("A", "A"));
        assertEquals(0, net.getConnectionDegree("ZZ", "ZZ"));
        assertEquals(-1, net.getConnectionDegree("A", "ZZ"));
        assertEquals(-1, net.getConnectionDegree("ZZ", "A"));
        assertEquals(-1, net.getConnectionDegree("A", "X"));
    }

    @Test
    @DisplayName("shortest path wins and cycles terminate")
    void shortestAndCycles() {
        chain("A", "B", "C", "D");
        make("E");
        connect("A", "E");
        connect("E", "D");
        assertEquals(2, net.getConnectionDegree("A", "D"));
        connect("C", "A");
        make("X");
        assertEquals(-1, net.getConnectionDegree("A", "X"));
        assertEquals(1, net.getConnectionDegree("A", "C"));
    }

    @Test
    @DisplayName("null ids throw NullPointerException in getConnectionDegree")
    void degreeNullId() {
        // Pinned as current behavior: the first line calls userId1.equals(...).
        assertThrows(NullPointerException.class, () -> net.getConnectionDegree(null, "A"));
    }

    // ---- recommendations (v2 only) ----

    private List<String> ids(List<User> users) {
        List<String> out = new ArrayList<>();
        for (User u : users) {
            out.add(u.getUserId());
        }
        return out;
    }

    private void recSetup() {
        // ANN knows B and C. D shares both, E shares only B, F shares none.
        for (String id : new String[] {"ANN", "B", "C", "D", "E", "F"}) {
            make(id);
        }
        connect("ANN", "B");
        connect("ANN", "C");
        connect("D", "B");
        connect("D", "C");
        connect("E", "B");
    }

    @Test
    @DisplayName("mutual strategy orders by mutual count and respects count")
    void mutualStrategy() {
        recSetup();
        User ann = net.getUser("ANN");
        RecommendationStrategy s = new MutualConnectionsStrategy();
        assertEquals(Arrays.asList("D", "E"), ids(s.getRecommendations(ann, net.getAllUsers(), 5)));
        assertEquals(Arrays.asList("D"), ids(s.getRecommendations(ann, net.getAllUsers(), 1)));
        assertTrue(s.getRecommendations(ann, net.getAllUsers(), 0).isEmpty());
        assertTrue(s.getRecommendations(ann, new ArrayList<User>(), 3).isEmpty());
        assertTrue(s.getRecommendations(net.getUser("F"), net.getAllUsers(), 3).isEmpty());
    }

    @Test
    @DisplayName("shared skills strategy ranks by common skill count and skips connections")
    void sharedSkillsStrategy() {
        for (String id : new String[] {"ANN", "B", "C", "D"}) {
            make(id);
        }
        net.getUser("ANN").addSkill("Java");
        net.getUser("ANN").addSkill("Go");
        net.getUser("B").addSkill("Java");
        net.getUser("C").addSkill("Java");
        net.getUser("C").addSkill("Go");
        net.getUser("D").addSkill("Rust");
        connect("ANN", "B");
        RecommendationStrategy s = new SharedSkillsStrategy();
        assertEquals(Arrays.asList("C"), ids(s.getRecommendations(net.getUser("ANN"), net.getAllUsers(), 5)));
        net.removeConnection("ANN", "B");
        assertEquals(Arrays.asList("C", "B"), ids(s.getRecommendations(net.getUser("ANN"), net.getAllUsers(), 5)));
        assertEquals(Arrays.asList("C"), ids(s.getRecommendations(net.getUser("ANN"), net.getAllUsers(), 1)));
    }

    @Test
    @DisplayName("same company strategy ignores case, keeps input order and stops at count")
    void sameCompanyStrategy() {
        User ann = new User("ANN", "Ann", "a@x.org", "", "Acme");
        User b = new User("B", "B", "b@x.org", "", "ACME");
        User c = new User("C", "C", "c@x.org", "", "Other");
        User d = new User("D", "D", "d@x.org", "", "acme");
        List<User> all = Arrays.asList(ann, b, c, d);
        RecommendationStrategy s = new SameCompanyStrategy();
        assertEquals(Arrays.asList("B", "D"), ids(s.getRecommendations(ann, all, 5)));
        assertEquals(Arrays.asList("B"), ids(s.getRecommendations(ann, all, 1)));
        User loner = new User("L", "L", "l@x.org");
        assertTrue(s.getRecommendations(loner, all, 5).isEmpty());
        ann.addConnection(b);
        assertEquals(Arrays.asList("D"), ids(s.getRecommendations(ann, all, 5)));
    }

    @Test
    @DisplayName("same company strategy with count 0 still returns one user")
    void sameCompanyCountZero() {
        // Pinned as current behavior: the size >= count check runs after the add, so count 0 gives one result.
        User ann = new User("ANN", "Ann", "a@x.org", "", "Acme");
        User b = new User("B", "B", "b@x.org", "", "Acme");
        User c = new User("C", "C", "c@x.org", "", "Acme");
        List<User> got = new SameCompanyStrategy().getRecommendations(ann, Arrays.asList(ann, b, c), 0);
        assertEquals(1, got.size());
    }

    @Test
    @DisplayName("combined strategy scores 3 per mutual, 2 per shared skill and 2 for the same company")
    void combinedStrategy() {
        User ann = new User("ANN", "Ann", "a@x.org", "", "Acme");
        User m = new User("M", "M", "m@x.org", "", "Zed");      // 1 mutual = 3
        User sk = new User("SK", "SK", "s@x.org", "", "Zed");   // 2 skills = 4
        User co = new User("CO", "CO", "c@x.org", "", "ACME");  // company = 2
        User all3 = new User("ALL", "ALL", "t@x.org", "", "acme"); // 3 + 2 + 2 = 7
        User none = new User("NONE", "NONE", "n@x.org", "", "Zed"); // 0, excluded
        User link = new User("LINK", "LINK", "l@x.org");
        for (User u : Arrays.asList(ann, m, sk, co, all3, none, link)) {
            net.registerUser(u);
        }
        connect("ANN", "LINK");
        connect("M", "LINK");
        connect("ALL", "LINK");
        ann.addSkill("Java");
        ann.addSkill("Go");
        sk.addSkill("Java");
        sk.addSkill("Go");
        all3.addSkill("Go");
        RecommendationStrategy s = new CombinedStrategy();
        List<User> got = s.getRecommendations(ann, net.getAllUsers(), 10);
        assertEquals(Arrays.asList("ALL", "SK", "M", "CO"), ids(got));
        assertEquals(Arrays.asList("ALL", "SK"), ids(s.getRecommendations(ann, net.getAllUsers(), 2)));
    }

    @Test
    @DisplayName("combined weights: 1 skill + same company (4) beats 1 mutual (3) beats 1 skill (2)")
    void combinedWeightsAreDistinct() {
        User ann = new User("ANN", "Ann", "a@x.org", "", "Acme");
        User top = new User("K", "K", "k@x.org", "", "acme");   // 1 skill + company = 2 + 2
        User mid = new User("T", "T", "t@x.org", "", "Zed");    // 1 mutual = 3
        User low = new User("B", "B", "b@x.org", "", "Zed");    // 1 skill = 2
        User link = new User("LINK", "LINK", "l@x.org");
        for (User u : Arrays.asList(ann, top, mid, low, link)) {
            net.registerUser(u);
        }
        connect("ANN", "LINK");
        connect("T", "LINK");
        ann.addSkill("Java");
        top.addSkill("Java");
        low.addSkill("Java");
        List<User> got = new CombinedStrategy().getRecommendations(ann, net.getAllUsers(), 10);
        assertEquals(Arrays.asList("K", "T", "B"), ids(got));
    }

}
