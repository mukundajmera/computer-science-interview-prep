import enums.MemberType;
import models.Book;
import models.Loan;
import models.Member;
import java.util.List;

/**
 * LibraryDemo.java - Demonstration of Library Management System v1 (Basic).
 */
public class LibraryDemo {
    public static void main(String[] args) {
        System.out.println("=== Library Management System v1 - Basic Demo ===\n");

        Library library = Library.getInstance("Central Library");

        // Add books
        System.out.println("--- Adding Books ---");
        Book book1 = new Book("978-0-13-468599-1", "Clean Code", "Robert Martin");
        Book book2 = new Book("978-0-59-651798-1", "Head First Design Patterns", "Eric Freeman");
        Book book3 = new Book("978-0-45-152493-5", "1984", "George Orwell");

        library.addBook(book1);
        library.addBook(book2);
        library.addBook(book3);
        System.out.println("Added: " + book1);
        System.out.println("Added: " + book2);
        System.out.println("Added: " + book3);

        // Register members
        System.out.println("\n--- Registering Members ---");
        Member member1 = new Member("M001", "John Doe", MemberType.STUDENT);
        Member member2 = new Member("M002", "Jane Smith", MemberType.FACULTY);
        library.registerMember(member1);
        library.registerMember(member2);
        System.out.println("Registered: " + member1);
        System.out.println("Registered: " + member2);

        // Borrow books
        System.out.println("\n--- Borrowing Books ---");
        Loan loan1 = library.borrowBook("M001", "978-0-13-468599-1");
        Loan loan2 = library.borrowBook("M002", "978-0-59-651798-1");
        System.out.println("Active loan 1: " + loan1);
        System.out.println("Active loan 2: " + loan2);

        // Search books by title
        System.out.println("\n--- Searching Books ---");
        List<Book> results = library.searchByTitle("Clean");
        System.out.println("Books matching 'Clean': " + results.size());
        for (Book b : results) {
            System.out.println("  " + b);
        }

        // Return a book
        System.out.println("\n--- Returning Book ---");
        if (loan1 != null) {
            double fine = library.returnBook(loan1.getLoanId());
            System.out.println("Fine assessed: $" + String.format("%.2f", fine));
        }
        System.out.println("Book status after return: " + book1.getStatus());

        System.out.println("\n=== Demo Complete ===");
    }
}
