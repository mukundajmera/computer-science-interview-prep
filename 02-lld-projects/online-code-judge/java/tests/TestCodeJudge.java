import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

/** Tests for the v1-basic track of online-code-judge (Java). */
public class TestCodeJudge {

    private CodeJudge createJudge() {
        CodeJudge judge = new CodeJudge();
        judge.addProblem(new Problem("p1", Arrays.asList(new TestCase("1 2", "1 2")), 1000, 256000));
        return judge;
    }

    @Test
    public void verdictsComeStraightFromTheCodeMarkers() {
        CodeJudge judge = createJudge();
        // Pinned as current behavior: v1 judges synchronously inside submit.
        judge.submit(new Submission("s_ac", "u1", "p1", "PYTHON", "print('1 2')"));
        assertEquals(Verdict.AC, judge.getVerdict("s_ac"));
        judge.submit(new Submission("s_wa", "u1", "p1", "PYTHON", "WA"));
        assertEquals(Verdict.WA, judge.getVerdict("s_wa"));
        judge.submit(new Submission("s_tle", "u1", "p1", "PYTHON", "TLE"));
        assertEquals(Verdict.TLE, judge.getVerdict("s_tle"));
        judge.submit(new Submission("s_mle", "u1", "p1", "PYTHON", "MLE"));
        assertEquals(Verdict.MLE, judge.getVerdict("s_mle"));
        judge.submit(new Submission("s_re", "u1", "p1", "PYTHON", "RE"));
        assertEquals(Verdict.RE, judge.getVerdict("s_re"));
    }

    @Test
    public void missingProblemIsCe() {
        CodeJudge judge = new CodeJudge();
        judge.submit(new Submission("s_ce", "u1", "missing_problem", "PYTHON", "print('hi')"));
        assertEquals(Verdict.CE, judge.getVerdict("s_ce"));
    }

    @Test
    public void missingSubmissionIsNull() {
        CodeJudge judge = new CodeJudge();
        assertNull(judge.getVerdict("none"));
    }

    @Test
    public void v1NeverComparesOutput() {
        // Pinned as current behavior: v1 has no runner and never looks at the
        // expected output, so any code without a marker string is AC.
        CodeJudge judge = new CodeJudge();
        judge.addProblem(new Problem("p1", Arrays.asList(new TestCase("in", "expected-that-wont-match")), 1000, 256000));
        judge.submit(new Submission("s1", "u1", "p1", "PYTHON", "print('something else')"));
        assertEquals(Verdict.AC, judge.getVerdict("s1"));
    }

    @Test
    public void markerPriority() {
        // Pinned as current behavior: v1 checks the code markers in the order
        // TLE, MLE, RE, WA for every test case.
        CodeJudge judge = createJudge();
        judge.submit(new Submission("s_tm", "u1", "p1", "PYTHON", "TLE MLE"));
        assertEquals(Verdict.TLE, judge.getVerdict("s_tm"));
        judge.submit(new Submission("s_rw", "u1", "p1", "PYTHON", "RE WA"));
        assertEquals(Verdict.RE, judge.getVerdict("s_rw"));
    }

    @Test
    public void terminalVerdictDoesNotChange() {
        // Pinned as current behavior: v1 allows a verdict change only from PENDING.
        Submission sub = new Submission("s1", "u1", "p1", "PYTHON", "TLE");
        assertEquals(Verdict.PENDING, sub.getVerdict());
        assertTrue(sub.updateVerdict(Verdict.TLE));
        assertFalse(sub.updateVerdict(Verdict.AC));
        assertEquals(Verdict.TLE, sub.getVerdict());
    }
}
