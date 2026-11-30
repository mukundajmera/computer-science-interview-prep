import enums.MemberType;
import models.Book;
import models.Loan;
import models.Member;
import java.util.List;

/**
 * LibraryDemo.java - Demonstration of Library Management System v3 (Optimized).
 */
public class LibraryDemo {
    public static void main(String[] args) {
        System.out.println("=== Library Management System v3 - Optimized Demo ===\n");

        Library library = Library.getInstance("Central Library");

        // Add books
        System.out.println("--- Adding Books ---");
        Book book1 = new Book("978-0-13-468599-1", "Clean Code", "Robert Martin");
        Book book2 = new Book("978-0-45-152493-5", "1984", "George Orwell");
        library.addBook(book1);
        library.addBook(book2);
        System.out.println("Added: " + book1);
        System.out.println("Added: " + book2);

        // Register members
        System.out.println("\n--- Registering Members ---");
        Member member1 = new Member("M001", "John Doe", MemberType.STUDENT);
        Member member2 = new Member("M002", "Jane Smith", MemberType.FACULTY);
        library.registerMember(member1);
        library.registerMember(member2);
        System.out.println(member1 + " - active loans: " + member1.getActiveLoans().size());
        System.out.println(member2 + " - active loans: " + member2.getActiveLoans().size());

        // Borrow and verify availability enforcement
        System.out.println("\n--- Borrowing & Return Flow ---");
        Loan loan1 = library.borrowBook("M001", "978-0-13-468599-1");
        System.out.println("Issued: " + loan1);
        Loan blocked = library.borrowBook("M002", "978-0-13-468599-1");
        System.out.println("Unavailable book borrow result: " + (blocked == null ? "Rejected" : blocked));

        // Search catalog
        List<Book> matches = library.searchByTitle("Clean");
        System.out.println("Catalog search 'Clean': " + matches);

        // Return book and re-borrow
        if (loan1 != null) {
            double fine = library.returnBook(loan1.getLoanId());
            System.out.println("Return fine: $" + String.format("%.2f", fine));
        }
        Loan loan2 = library.borrowBook("M002", "978-0-13-468599-1");
        System.out.println("Re-issued to M002: " + loan2);

        System.out.println("\n=== Demo Complete ===");
    }
}
