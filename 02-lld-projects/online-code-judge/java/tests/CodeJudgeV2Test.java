import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

/**
 * Tests for the v2-extended track of online-code-judge (Java).
 *
 * v2 adds a RUNNING verdict, an ExecutionResult, a LanguageRunner interface
 * with a PythonRunner, and a RunnerFactory. Verdicts come from the runner
 * results: error -> RE, over the time limit -> TLE, over the memory limit ->
 * MLE, output mismatch -> WA.
 */
public class CodeJudgeV2Test {

    private CodeJudge createJudge(int timeLimitMs, int memoryLimitKb, String expected) {
        CodeJudge judge = new CodeJudge();
        judge.addProblem(new Problem("p1", Arrays.asList(new TestCase("1 2", expected)), timeLimitMs, memoryLimitKb));
        return judge;
    }

    private CodeJudge createJudge() {
        return createJudge(1000, 256000, "1 2");
    }

    @Test
    public void verdictsComeFromTheRunner() {
        CodeJudge judge = createJudge();
        // v2 judges synchronously inside submit.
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
    public void runningIsATransientVerdict() {
        // v2 adds RUNNING: a submission may leave PENDING or RUNNING, but a
        // terminal verdict cannot change.
        Submission sub = new Submission("s1", "u1", "p1", "PYTHON", "x");
        assertTrue(sub.updateVerdict(Verdict.RUNNING));
        assertEquals(Verdict.RUNNING, sub.getVerdict());
        assertTrue(sub.updateVerdict(Verdict.AC));
        assertFalse(sub.updateVerdict(Verdict.WA));
        assertEquals(Verdict.AC, sub.getVerdict());
    }

    @Test
    public void terminalVerdictDoesNotChange() {
        CodeJudge judge = createJudge();
        Submission sub = new Submission("s1", "u1", "p1", "PYTHON", "TLE");
        judge.submit(sub);
        assertEquals(Verdict.TLE, sub.getVerdict());
        assertFalse(sub.updateVerdict(Verdict.AC));
        assertEquals(Verdict.TLE, sub.getVerdict());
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
    public void limitsAreStrict() {
        // Pinned as current behavior: the checks are strict greater-than, so
        // a result exactly on the limit passes. The TLE marker runs at 2000
        // ms and the MLE marker at 1000000 kb; both return empty output, so
        // the expected output is empty here to isolate the limit checks.
        CodeJudge judge = createJudge(2000, 1000000, "");
        judge.submit(new Submission("s_tle_edge", "u1", "p1", "PYTHON", "TLE"));
        assertEquals(Verdict.AC, judge.getVerdict("s_tle_edge"));
        judge.submit(new Submission("s_mle_edge", "u1", "p1", "PYTHON", "MLE"));
        assertEquals(Verdict.AC, judge.getVerdict("s_mle_edge"));
    }

    @Test
    public void markerPriority() {
        // Pinned as current behavior: the runner reports the markers in the
        // order TLE, MLE, RE, WA.
        CodeJudge judge = createJudge();
        judge.submit(new Submission("s_tm", "u1", "p1", "PYTHON", "TLE MLE"));
        assertEquals(Verdict.TLE, judge.getVerdict("s_tm"));
        judge.submit(new Submission("s_mw", "u1", "p1", "PYTHON", "MLE WA"));
        assertEquals(Verdict.MLE, judge.getVerdict("s_mw"));
        judge.submit(new Submission("s_rw", "u1", "p1", "PYTHON", "RE WA"));
        assertEquals(Verdict.RE, judge.getVerdict("s_rw"));
    }

    @Test
    public void eachTestCaseIsChecked() {
        // The runner echoes the input, so a problem whose expected outputs
        // match the inputs is AC, and one wrong expected output is WA.
        CodeJudge judge = new CodeJudge();
        judge.addProblem(new Problem("p_ok", Arrays.asList(
                new TestCase("a", "a"), new TestCase("b", "b"), new TestCase("c", "c")), 1000, 256000));
        judge.submit(new Submission("s_ok", "u1", "p_ok", "PYTHON", "echo"));
        assertEquals(Verdict.AC, judge.getVerdict("s_ok"));

        judge.addProblem(new Problem("p_bad", Arrays.asList(
                new TestCase("a", "a"), new TestCase("b", "not-b")), 1000, 256000));
        judge.submit(new Submission("s_bad", "u1", "p_bad", "PYTHON", "echo"));
        assertEquals(Verdict.WA, judge.getVerdict("s_bad"));
    }

    @Test
    public void everyLanguageGetsThePythonRunner() {
        // Pinned as current behavior: both branches of the v2 RunnerFactory
        // return a PythonRunner, whatever the language. Java has no
        // JavaRunner class (Python v2 does).
        assertTrue(RunnerFactory.getRunner("PYTHON") instanceof PythonRunner);
        assertTrue(RunnerFactory.getRunner("JAVA") instanceof PythonRunner);
        assertTrue(RunnerFactory.getRunner("COBOL") instanceof PythonRunner);
        CodeJudge judge = createJudge();
        judge.submit(new Submission("s_java", "u1", "p1", "JAVA", "TLE"));
        assertEquals(Verdict.TLE, judge.getVerdict("s_java"));
    }

    @Test
    public void nullLanguageThrows() {
        // Pinned as current behavior: getRunner calls language.equals, so a
        // null language NPEs.
        assertThrows(NullPointerException.class, () -> RunnerFactory.getRunner(null));
    }
}
