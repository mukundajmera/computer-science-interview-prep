package v3_optimized;

import v3_optimized.models.*;
import v3_optimized.enums.*;
import java.util.*;

/**
 * Stack Overflow - V3 Optimized
 *
 * StackOverflowService with tags, comments, reputation thresholds, and search.
 */
public class StackOverflowService {
    private static StackOverflowService instance;
    
    private final Map<String, User> users;
    private final Map<String, Question> questions;
    private final Map<String, Post> posts;
    private final Map<String, Tag> tags;

    private StackOverflowService() {
        this.users = new HashMap<>();
        this.questions = new HashMap<>();
        this.posts = new HashMap<>();
        this.tags = new HashMap<>();
    }

    public static synchronized StackOverflowService getInstance() {
        if (instance == null) instance = new StackOverflowService();
        return instance;
    }

    public static synchronized void resetInstance() { instance = null; }

    public boolean registerUser(User user) {
        if (user == null || users.containsKey(user.getUserId())) return false;
        users.put(user.getUserId(), user);
        return true;
    }

    public User getUser(String userId) { return users.get(userId); }

    public Question postQuestion(String userId, String title, String content, List<String> tagNames) {
        User user = users.get(userId);
        if (user == null) return null;

        Question question = new Question(user, title, content);
        for (String tagName : tagNames) {
            question.addTag(tagName);
            Tag tag = tags.computeIfAbsent(tagName.toLowerCase(), Tag::new);
            tag.addQuestion(question);
        }
        
        user.addQuestion(question);
        questions.put(question.getPostId(), question);
        posts.put(question.getPostId(), question);
        return question;
    }

    public Answer postAnswer(String userId, String questionId, String content) {
        User user = users.get(userId);
        Question question = questions.get(questionId);
        if (user == null || question == null) return null;

        Answer answer = new Answer(user, question, content);
        question.addAnswer(answer);
        user.addAnswer(answer);
        posts.put(answer.getPostId(), answer);
        return answer;
    }

    public boolean vote(String userId, String postId, VoteType voteType) {
        User user = users.get(userId);
        Post post = posts.get(postId);
        if (user == null || post == null) return false;

        Vote vote = new Vote(user, voteType);
        return post.addVote(vote);
    }

    public boolean acceptAnswer(String userId, String answerId) {
        User user = users.get(userId);
        Post post = posts.get(answerId);
        if (user == null || !(post instanceof Answer)) return false;

        Answer answer = (Answer) post;
        Question question = answer.getQuestion();
        if (!question.getAuthor().equals(user)) return false;

        return question.acceptAnswer(answer);
    }

    public Comment addComment(String userId, String postId, String text) {
        User user = users.get(userId);
        Post post = posts.get(postId);
        if (user == null || post == null) return null;

        Comment comment = new Comment(user, text);
        post.addComment(comment);
        return comment;
    }

    public List<Question> searchByTag(String tagName) {
        Tag tag = tags.get(tagName.toLowerCase());
        if (tag == null) return Collections.emptyList();
        return new ArrayList<>(tag.getQuestions());
    }

    public List<Question> searchByKeyword(String keyword) {
        String lower = keyword.toLowerCase();
        List<Question> results = new ArrayList<>();
        for (Question q : questions.values()) {
            if (q.getTitle().toLowerCase().contains(lower) ||
                q.getContent().toLowerCase().contains(lower)) {
                results.add(q);
            }
        }
        return results;
    }

    public List<Question> getTopQuestions(int count) {
        List<Question> sorted = new ArrayList<>(questions.values());
        sorted.sort((a, b) -> b.getScore() - a.getScore());
        return sorted.subList(0, Math.min(count, sorted.size()));
    }

    public List<User> getTopUsers(int count) {
        List<User> sorted = new ArrayList<>(users.values());
        sorted.sort((a, b) -> b.getReputation() - a.getReputation());
        return sorted.subList(0, Math.min(count, sorted.size()));
    }

    public Question getQuestion(String id) { return questions.get(id); }
    public Post getPost(String id) { return posts.get(id); }
    public int getUserCount() { return users.size(); }
    public int getQuestionCount() { return questions.size(); }
}
