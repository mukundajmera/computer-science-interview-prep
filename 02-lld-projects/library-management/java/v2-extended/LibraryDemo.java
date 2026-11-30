import enums.MemberType;
import models.Book;
import models.Loan;
import models.Member;
import java.util.List;

/**
 * LibraryDemo.java - Demonstration of Library Management System v2 (Extended).
 */
public class LibraryDemo {
    public static void main(String[] args) {
        System.out.println("=== Library Management System v2 - Extended Demo ===\n");

        Library library = Library.getInstance("Central Library");

        // Add books
        System.out.println("--- Adding Books ---");
        Book book1 = new Book("978-0-13-468599-1", "Clean Code", "Robert Martin");
        Book book2 = new Book("978-0-45-152493-5", "1984", "George Orwell");
        library.addBook(book1);
        library.addBook(book2);
        System.out.println("Added: " + book1);
        System.out.println("Added: " + book2);

        // Register members with different tiers
        System.out.println("\n--- Registering Members ---");
        Member member1 = new Member("M001", "John Doe", MemberType.STUDENT);
        Member member2 = new Member("M002", "Jane Smith", MemberType.FACULTY);
        Member member3 = new Member("M003", "Alex Lee", MemberType.PUBLIC);
        library.registerMember(member1);
        library.registerMember(member2);
        library.registerMember(member3);
        System.out.println(member1 + " - limit: " + member1.getBorrowLimit() + ", days: " + member1.getLoanDays());
        System.out.println(member2 + " - limit: " + member2.getBorrowLimit() + ", days: " + member2.getLoanDays());
        System.out.println(member3 + " - limit: " + member3.getBorrowLimit() + ", days: " + member3.getLoanDays());

        // Borrow and attempt duplicate borrow
        System.out.println("\n--- Borrowing & Availability Check ---");
        Loan loan1 = library.borrowBook("M001", "978-0-13-468599-1");
        System.out.println("Issued: " + loan1);
        Loan blocked = library.borrowBook("M002", "978-0-13-468599-1");
        System.out.println("Second borrow while checked out: " + (blocked == null ? "Rejected" : blocked));

        // Search and return
        System.out.println("\n--- Search & Return ---");
        List<Book> matches = library.searchByTitle("1984");
        System.out.println("Search '1984' matches: " + matches.size());
        if (loan1 != null) {
            double fine = library.returnBook(loan1.getLoanId());
            System.out.println("Returned with fine: $" + String.format("%.2f", fine));
        }

        // Now second member can borrow
        Loan loan2 = library.borrowBook("M002", "978-0-13-468599-1");
        System.out.println("Re-issued to M002: " + loan2);

        System.out.println("\n=== Demo Complete ===");
    }
}
