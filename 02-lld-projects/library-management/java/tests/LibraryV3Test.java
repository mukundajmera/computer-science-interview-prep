import enums.BookStatus;
import enums.MemberType;
import models.Book;
import models.Loan;
import models.Member;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for the v3-optimized track of the library management example.
 *
 * The Java Library, Book, Member, Loan and enum files in v3 are the same as v1 and v2. Only LibraryDemo.java
 * differs, so these tests pin the shared behavior, run the v3 demo and check the singleton under threads.
 *
 * Library has no reset method, so the singleton keeps its state for the whole
 * run. Every test builds its own book and member ids with next() so tests do
 * not see each other's data.
 */
class LibraryV3Test {

    private static final AtomicInteger SEQ = new AtomicInteger();

    private static String next(String prefix) {
        return prefix + "-3-" + SEQ.incrementAndGet();
    }

    private Library library;

    @BeforeEach
    void setUp() {
        library = Library.getInstance("Test Library");
    }

    private Book book(String title) {
        Book b = new Book(next("ISBN"), title, "Author");
        library.addBook(b);
        return b;
    }

    private Member member(MemberType type) {
        Member m = new Member(next("M"), "Name", type);
        library.registerMember(m);
        return m;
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

    private static void setDueDate(Loan loan, LocalDate due) throws Exception {
        Field f = Loan.class.getDeclaredField("dueDate");
        f.setAccessible(true);
        f.set(loan, due);
    }

    @Test
    @DisplayName("getInstance returns one shared library and keeps the first name")
    void singletonKeepsFirstName() {
        Library again = Library.getInstance("Some Other Name");
        assertSame(library, again);
        assertEquals(library.getName(), again.getName());
        assertNotEquals("Some Other Name", again.getName());
    }

    @Test
    @DisplayName("borrow then return flips the book status and the member's loans")
    void borrowAndReturn() {
        Book b = book("Dune");
        Member m = member(MemberType.STUDENT);
        Loan loan = library.borrowBook(m.getMemberId(), b.getIsbn());
        assertNotNull(loan);
        assertSame(b, loan.getBook());
        assertSame(m, loan.getMember());
        assertEquals(BookStatus.BORROWED, b.getStatus());
        assertEquals(1, m.getActiveLoans().size());
        assertEquals(LocalDate.now().plusDays(14), loan.getDueDate());

        assertEquals(0, library.returnBook(loan.getLoanId()), 0.0001);
        assertEquals(BookStatus.AVAILABLE, b.getStatus());
        assertEquals(0, m.getActiveLoans().size());
        assertTrue(loan.isReturned());
    }

    @Test
    @DisplayName("a borrowed book cannot be borrowed again until it is returned")
    void unavailableBookIsRefused() {
        Book b = book("Emma");
        Member first = member(MemberType.STUDENT);
        Member second = member(MemberType.STUDENT);
        Loan loan = library.borrowBook(first.getMemberId(), b.getIsbn());
        assertNotNull(loan);
        assertNull(library.borrowBook(second.getMemberId(), b.getIsbn()));
        assertEquals(0, second.getActiveLoans().size());
        library.returnBook(loan.getLoanId());
        assertNotNull(library.borrowBook(second.getMemberId(), b.getIsbn()));
    }

    @Test
    @DisplayName("unknown member or unknown book gives null")
    void unknownIdsAreRefused() {
        Book b = book("Ulysses");
        Member m = member(MemberType.PUBLIC);
        assertNull(library.borrowBook("no-such-member", b.getIsbn()));
        assertNull(library.borrowBook(m.getMemberId(), "no-such-isbn"));
        assertEquals(BookStatus.AVAILABLE, b.getStatus());
    }

    @Test
    @DisplayName("PUBLIC members may hold 3 loans, the 4th is refused")
    void publicLimitIsThree() {
        Member m = member(MemberType.PUBLIC);
        assertEquals(3, m.getBorrowLimit());
        assertEquals(7, m.getLoanDays());
        for (int i = 0; i < 3; i++) {
            assertNotNull(library.borrowBook(m.getMemberId(), book("T" + i).getIsbn()));
        }
        Book fourth = book("T3");
        assertNull(library.borrowBook(m.getMemberId(), fourth.getIsbn()));
        assertEquals(BookStatus.AVAILABLE, fourth.getStatus());
    }

    @Test
    @DisplayName("STUDENT limit is 5 and FACULTY limit is 10")
    void studentAndFacultyLimits() {
        Member s = member(MemberType.STUDENT);
        for (int i = 0; i < 5; i++) {
            assertNotNull(library.borrowBook(s.getMemberId(), book("S" + i).getIsbn()));
        }
        assertNull(library.borrowBook(s.getMemberId(), book("S5").getIsbn()));

        Member f = member(MemberType.FACULTY);
        for (int i = 0; i < 10; i++) {
            assertNotNull(library.borrowBook(f.getMemberId(), book("F" + i).getIsbn()));
        }
        assertNull(library.borrowBook(f.getMemberId(), book("F10").getIsbn()));
        assertEquals(30, f.getLoanDays());
    }

    @Test
    @DisplayName("returning frees a slot under the member's limit")
    void returnFreesASlot() {
        Member m = member(MemberType.PUBLIC);
        Loan first = library.borrowBook(m.getMemberId(), book("A").getIsbn());
        library.borrowBook(m.getMemberId(), book("B").getIsbn());
        library.borrowBook(m.getMemberId(), book("C").getIsbn());
        assertFalse(m.canBorrow());
        library.returnBook(first.getLoanId());
        assertTrue(m.canBorrow());
    }

    @Test
    @DisplayName("unknown loan id and a second return both give 0")
    void badReturns() {
        assertEquals(0, library.returnBook("LOAN-does-not-exist"), 0.0001);
        Member m = member(MemberType.STUDENT);
        Loan loan = library.borrowBook(m.getMemberId(), book("X").getIsbn());
        library.returnBook(loan.getLoanId());
        assertEquals(0, library.returnBook(loan.getLoanId()), 0.0001);
        assertEquals(BookStatus.AVAILABLE, loan.getBook().getStatus());
    }

    @Test
    @DisplayName("a second return of an old loan leaves the book with its new borrower")
    void doubleReturnDoesNotFreeANewLoan() {
        Book b = book("Shared");
        Member first = member(MemberType.STUDENT);
        Member second = member(MemberType.STUDENT);
        Loan old = library.borrowBook(first.getMemberId(), b.getIsbn());
        library.returnBook(old.getLoanId());
        assertNotNull(library.borrowBook(second.getMemberId(), b.getIsbn()));
        assertEquals(0, library.returnBook(old.getLoanId()), 0.0001);
        assertEquals(BookStatus.BORROWED, b.getStatus());
        assertEquals(1, second.getActiveLoans().size());
    }

    @Test
    @DisplayName("a late return is fined 0.50 a day")
    void lateFine() throws Exception {
        Member m = member(MemberType.STUDENT);
        Loan loan = library.borrowBook(m.getMemberId(), book("Late").getIsbn());
        setDueDate(loan, LocalDate.now().minusDays(4));
        assertEquals(2.0, library.returnBook(loan.getLoanId()), 0.0001);
    }

    @Test
    @DisplayName("returning on the due date costs nothing")
    void dueDateIsFree() throws Exception {
        Member m = member(MemberType.STUDENT);
        Loan loan = library.borrowBook(m.getMemberId(), book("OnTime").getIsbn());
        setDueDate(loan, LocalDate.now());
        assertEquals(0.0, library.returnBook(loan.getLoanId()), 0.0001);
    }

    @Test
    @DisplayName("loan ids are LOAN- plus a rising counter")
    void loanIdsRise() {
        Member m = member(MemberType.FACULTY);
        Loan a = library.borrowBook(m.getMemberId(), book("L1").getIsbn());
        Loan b = library.borrowBook(m.getMemberId(), book("L2").getIsbn());
        assertTrue(a.getLoanId().startsWith("LOAN-"));
        int na = Integer.parseInt(a.getLoanId().substring(5));
        int nb = Integer.parseInt(b.getLoanId().substring(5));
        assertEquals(na + 1, nb);
    }

    @Test
    @DisplayName("search by title ignores case and matches substrings")
    void searchByTitle() {
        String tag = next("zq");
        library.addBook(new Book(next("ISBN"), "Alpha " + tag, "A"));
        library.addBook(new Book(next("ISBN"), "beta " + tag.toUpperCase(), "A"));
        library.addBook(new Book(next("ISBN"), "Gamma", "A"));
        List<Book> hits = library.searchByTitle(tag);
        assertEquals(2, hits.size());
        assertTrue(library.searchByTitle(next("nomatch")).isEmpty());
    }

    @Test
    @DisplayName("adding a book with an existing ISBN replaces it")
    void sameIsbnReplaces() {
        String isbn = next("ISBN");
        library.addBook(new Book(isbn, "Old Title " + isbn, "A"));
        library.addBook(new Book(isbn, "New Title " + isbn, "A"));
        assertEquals(0, library.searchByTitle("Old Title " + isbn).size());
        assertEquals(1, library.searchByTitle("New Title " + isbn).size());
    }

    @Test
    @DisplayName("the v3 demo runs and shows active loans and the catalog search")
    void demoRuns() {
        String out = capture(() -> LibraryDemo.main(new String[0]));
        assertTrue(out.contains("v3 - Optimized Demo"));
        assertTrue(out.contains("John Doe (STUDENT)] - active loans: 0"));
        assertTrue(out.contains("Unavailable book borrow result: Rejected"));
        assertTrue(out.contains("Catalog search 'Clean': [Book[978-0-13-468599-1: Clean Code by Robert Martin - BORROWED]]"));
        assertTrue(out.contains("Re-issued to M002"));
    }

    @Test
    @DisplayName("many threads get the same singleton")
    void singletonUnderThreads() throws Exception {
        final Library[] seen = new Library[16];
        Thread[] threads = new Thread[16];
        final java.util.concurrent.CyclicBarrier start = new java.util.concurrent.CyclicBarrier(16);
        for (int i = 0; i < 16; i++) {
            final int idx = i;
            threads[i] = new Thread(() -> {
                try {
                    start.await();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                seen[idx] = Library.getInstance("Thread " + idx);
            });
            threads[i].start();
        }
        for (Thread t : threads) {
            t.join(10000);
            assertFalse(t.isAlive());
        }
        for (int i = 0; i < 16; i++) {
            assertSame(library, seen[i]);
        }
    }

    @Test
    @DisplayName("only getInstance is synchronized")
    void onlyGetInstanceIsSynchronized() throws Exception {
        // Pinned as current behavior: despite the "Optimized" name, Library in v3 is
        // the same code as v1 and v2. borrowBook and returnBook take no lock,
        // so two threads can both pass the status check on one book.
        assertTrue(Modifier.isSynchronized(Library.class.getMethod("getInstance", String.class).getModifiers()));
        assertFalse(Modifier.isSynchronized(Library.class.getMethod("borrowBook", String.class, String.class).getModifiers()));
        assertFalse(Modifier.isSynchronized(Library.class.getMethod("returnBook", String.class).getModifiers()));
    }

}
