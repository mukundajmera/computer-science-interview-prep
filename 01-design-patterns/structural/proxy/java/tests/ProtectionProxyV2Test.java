import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

class ProtectionProxyV2Test {

    private String capture(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer));
        try {
            action.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString().replace("\r", "");
    }

    private RealDocument doc;

    @BeforeEach
    void setUp() {
        doc = new RealDocument("a.txt");
    }

    private Document proxyFor(String... roles) {
        return new ProtectedDocumentProxy(doc, new User("u", roles));
    }

    @Test
    @DisplayName("Reader reads but cannot write or delete")
    void testReader() {
        Document proxy = proxyFor("reader");
        assertEquals("Document content for: a.txt", proxy.read());
        assertThrows(SecurityException.class, () -> proxy.write("x"));
        assertThrows(SecurityException.class, () -> proxy.delete());
        assertEquals("Document content for: a.txt", doc.read());
    }

    @Test
    @DisplayName("Writer writes but cannot read or delete")
    void testWriter() {
        Document proxy = proxyFor("writer");
        capture(() -> proxy.write("new"));
        assertEquals("new", doc.read());
        assertThrows(SecurityException.class, () -> proxy.read());
        assertThrows(SecurityException.class, () -> proxy.delete());
    }

    @Test
    @DisplayName("Admin can read, write and delete")
    void testAdmin() {
        Document proxy = proxyFor("admin");
        String output = capture(() -> {
            proxy.write("admin text");
            assertEquals("admin text", proxy.read());
            proxy.delete();
        });
        assertTrue(output.contains("[ACCESS] u writing to document"));
        assertTrue(output.contains("[ACCESS] u deleting document"));
        assertTrue(output.contains("Document deleted: a.txt"));
    }

    @Test
    @DisplayName("User without roles is denied everything")
    void testNoRoles() {
        Document proxy = proxyFor();
        assertThrows(SecurityException.class, () -> proxy.read());
        assertThrows(SecurityException.class, () -> proxy.write("x"));
        assertThrows(SecurityException.class, () -> proxy.delete());
    }

    @Test
    @DisplayName("Denied calls explain the missing permission")
    void testMessages() {
        Document proxy = proxyFor();
        assertEquals("Access denied: No read permission",
            assertThrows(SecurityException.class, () -> proxy.read()).getMessage());
        assertEquals("Access denied: No write permission",
            assertThrows(SecurityException.class, () -> proxy.write("x")).getMessage());
        assertEquals("Access denied: Admin role required",
            assertThrows(SecurityException.class, () -> proxy.delete()).getMessage());
    }

    @Test
    @DisplayName("getName is not guarded")
    void testGetName() {
        assertEquals("a.txt", proxyFor().getName());
    }
}
