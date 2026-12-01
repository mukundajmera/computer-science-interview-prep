package v3_optimized;

import v3_optimized.models.*;
import v3_optimized.enums.*;
import java.util.*;

/**
 * Stack Overflow - V3 Optimized Demo
 */
public class StackOverflowDemo {
    public static void main(String[] args) {
        System.out.println("=== Stack Overflow V2 Demo ===\n");
        
        StackOverflowService so = StackOverflowService.getInstance();
        
        User alice = new User("U001", "Alice", "alice@email.com");
        User bob = new User("U002", "Bob", "bob@email.com");
        User charlie = new User("U003", "Charlie", "charlie@email.com");
        
        so.registerUser(alice);
        so.registerUser(bob);
        so.registerUser(charlie);
        
        Question q1 = so.postQuestion("U001", 
            "How to fix Java NullPointerException?",
            "I keep getting NPE in my code...",
            Arrays.asList("java", "nullpointerexception"));
        
        Question q2 = so.postQuestion("U002",
            "Best Python libraries for ML?",
            "Looking for recommendations...",
            Arrays.asList("python", "machine-learning"));
        
        Answer a1 = so.postAnswer("U002", q1.getPostId(),
            "Check for null before calling methods...");
        Answer a2 = so.postAnswer("U003", q1.getPostId(),
            "Use Optional<T> for null handling...");
        
        // Comments
        so.addComment("U001", a1.getPostId(), "Thanks, that helped!");
        so.addComment("U003", q1.getPostId(), "What version of Java?");
        
        // Voting
        so.vote("U001", a1.getPostId(), VoteType.UPVOTE);
        so.vote("U001", a2.getPostId(), VoteType.UPVOTE);
        so.vote("U003", a1.getPostId(), VoteType.UPVOTE);
        
        // Accept answer
        so.acceptAnswer("U001", a1.getPostId());
        
        System.out.println("--- Sorted Answers ---");
        for (Answer a : q1.getSortedAnswers()) {
            System.out.println(String.format("  [%s] %s (score: %d)", 
                a.isAccepted() ? "✓" : " ",
                a.getAuthor().getName(),
                a.getScore()));
        }
        
        System.out.println("\n--- Comments on Q1 ---");
        for (Comment c : q1.getComments()) {
            System.out.println("  " + c);
        }
        
        System.out.println("\n--- Search 'java' ---");
        for (Question q : so.searchByTag("java")) {
            System.out.println("  " + q.getTitle());
        }
        
        System.out.println("\n--- Top Users ---");
        for (User u : so.getTopUsers(3)) {
            System.out.println("  " + u.getName() + ": " + u.getReputation());
        }
        
        StackOverflowService.resetInstance();
        System.out.println("\n=== Demo Complete ===");
    }
}
