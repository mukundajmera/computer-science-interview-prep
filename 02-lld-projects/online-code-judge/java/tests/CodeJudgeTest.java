import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class CodeJudgeTest {

    @Test
    public void testSuccessfulSubmissionReturnsAC() {
        CodeJudge judge = new CodeJudge();
        List<TestCase> testCases = new ArrayList<>();
        testCases.add(new TestCase("input1", "input1"));
        Problem problem = new Problem("p1", testCases, 1000, 1000);
        judge.addProblem(problem);

        Submission sub = new Submission("s1", "u1", "p1", "PYTHON", "code");
        judge.submit(sub);

        Assertions.assertEquals(Verdict.AC, judge.getVerdict("s1"));
    }

    @Test
    public void testMissingProblemReturnsCE() {
        CodeJudge judge = new CodeJudge();
        Submission sub = new Submission("s2", "u1", "nonexistent", "PYTHON", "code");
        
        judge.submit(sub);
        
        Assertions.assertEquals(Verdict.CE, judge.getVerdict("s2"));
    }

    @Test
    public void testWrongAnswerReturnsWA() {
        CodeJudge judge = new CodeJudge();
        List<TestCase> testCases = new ArrayList<>();
        testCases.add(new TestCase("input", "expected"));
        Problem problem = new Problem("p2", testCases, 1000, 1000);
        judge.addProblem(problem);

        Submission sub = new Submission("s3", "u1", "p2", "PYTHON", "WA");
        judge.submit(sub);

        Assertions.assertEquals(Verdict.WA, judge.getVerdict("s3"));
    }
}
