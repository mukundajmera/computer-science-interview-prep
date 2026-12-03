import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for the v3-optimized track of online-code-judge (Java).
 *
 * v3 keeps the v2 runner model but judges asynchronously: submissions go on
 * a blocking queue and worker threads process them. A submission starts as
 * PENDING, verdicts flip through a compare-and-set, and stop() shuts the
 * workers down.
 */
public class OnlineCodeJudgeV3Test {

    private static OnlineCodeJudge.Verdict waitVerdict(OnlineCodeJudge judge, String id) throws Exception {
        long deadline = System.currentTimeMillis() + 5000;
        OnlineCodeJudge.Verdict v = judge.getVerdict(id);
        while ((v == OnlineCodeJudge.Verdict.PENDING || v == OnlineCodeJudge.Verdict.RUNNING)
                && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
            v = judge.getVerdict(id);
        }
        return v;
    }

    private static void addProblem(OnlineCodeJudge judge) {
        judge.addProblem(new OnlineCodeJudge.Problem("p1",
                Arrays.asList(new OnlineCodeJudge.TestCase("1 2", "1 2")), 1000, 256000));
    }

    @Test
    public void startsPendingAndReachesATerminalVerdict() throws Exception {
        OnlineCodeJudge judge = new OnlineCodeJudge(1);
        try {
            addProblem(judge);
            OnlineCodeJudge.Submission sub =
                    new OnlineCodeJudge.Submission("s1", "u1", "p1", "PYTHON", "print('1 2')");
            assertEquals(OnlineCodeJudge.Verdict.PENDING, sub.getVerdict());
            judge.submit(sub);
            assertEquals(OnlineCodeJudge.Verdict.AC, waitVerdict(judge, "s1"));
        } finally {
            judge.stop();
        }
    }

    @Test
    public void allVerdictsThroughTheQueue() throws Exception {
        OnlineCodeJudge judge = new OnlineCodeJudge(2);
        try {
            addProblem(judge);
            String[][] cases = {
                    {"AC", "print('1 2')"}, {"WA", "WA"}, {"TLE", "TLE"}, {"MLE", "MLE"}, {"RE", "RE"}};
            for (String[] c : cases) {
                judge.submit(new OnlineCodeJudge.Submission("s_" + c[0], "u1", "p1", "PYTHON", c[1]));
            }
            for (String[] c : cases) {
                assertEquals(OnlineCodeJudge.Verdict.valueOf(c[0]), waitVerdict(judge, "s_" + c[0]));
            }
        } finally {
            judge.stop();
        }
    }

    @Test
    public void missingProblemIsCeAndUnknownIdIsNull() throws Exception {
        OnlineCodeJudge judge = new OnlineCodeJudge(1);
        try {
            assertNull(judge.getVerdict("none"));
            judge.submit(new OnlineCodeJudge.Submission("s_ce", "u", "missing_problem", "PYTHON", "print('hi')"));
            assertEquals(OnlineCodeJudge.Verdict.CE, waitVerdict(judge, "s_ce"));
        } finally {
            judge.stop();
        }
    }

    @Test
    public void terminalVerdictDoesNotChange() throws Exception {
        OnlineCodeJudge judge = new OnlineCodeJudge(1);
        try {
            addProblem(judge);
            OnlineCodeJudge.Submission sub =
                    new OnlineCodeJudge.Submission("s1", "u1", "p1", "PYTHON", "TLE");
            judge.submit(sub);
            assertEquals(OnlineCodeJudge.Verdict.TLE, waitVerdict(judge, "s1"));
            assertFalse(sub.updateVerdict(OnlineCodeJudge.Verdict.AC));
            assertEquals(OnlineCodeJudge.Verdict.TLE, sub.getVerdict());
        } finally {
            judge.stop();
        }
    }

    @Test
    public void limitsAreStrict() throws Exception {
        // Pinned as current behavior: the checks are strict greater-than, so a
        // result exactly on the limit passes. The TLE marker runs at 2000 ms and
        // the MLE marker at 1000000 kb; both return empty output, so the
        // expected output is empty here to isolate the limit checks.
        OnlineCodeJudge judge = new OnlineCodeJudge(1);
        try {
            judge.addProblem(new OnlineCodeJudge.Problem("p1",
                    Arrays.asList(new OnlineCodeJudge.TestCase("in", "")), 2000, 1000000));
            judge.submit(new OnlineCodeJudge.Submission("s_tle_edge", "u1", "p1", "PYTHON", "TLE"));
            judge.submit(new OnlineCodeJudge.Submission("s_mle_edge", "u1", "p1", "PYTHON", "MLE"));
            assertEquals(OnlineCodeJudge.Verdict.AC, waitVerdict(judge, "s_tle_edge"));
            assertEquals(OnlineCodeJudge.Verdict.AC, waitVerdict(judge, "s_mle_edge"));
        } finally {
            judge.stop();
        }
    }

    @Test
    public void languageIsIgnored() {
        // Pinned as current behavior: v3 builds one FakeRunner in process and
        // never looks at the submission language.
        OnlineCodeJudge.FakeRunner runner = new OnlineCodeJudge.FakeRunner();
        assertEquals("in", runner.execute("echo", "in").getOutput());
        assertEquals(2000, runner.execute("TLE", "in").getTimeTakenMs());
    }

    @Test
    public void languageIsIgnoredEndToEnd() throws Exception {
        OnlineCodeJudge judge = new OnlineCodeJudge(1);
        try {
            addProblem(judge);
            judge.submit(new OnlineCodeJudge.Submission("s_java", "u1", "p1", "JAVA", "TLE"));
            assertEquals(OnlineCodeJudge.Verdict.TLE, waitVerdict(judge, "s_java"));
        } finally {
            judge.stop();
        }
    }

    @Test
    public void stopDrainsTheQueue() throws Exception {
        // Pinned as current behavior: a worker loops while the judge is
        // active OR the queue is non-empty, so submissions already queued are
        // still judged after stop().
        OnlineCodeJudge judge = new OnlineCodeJudge(1);
        addProblem(judge);
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            ids.add("s" + i);
            judge.submit(new OnlineCodeJudge.Submission("s" + i, "u1", "p1", "PYTHON", "print('1 2')"));
        }
        judge.stop();
        for (String id : ids) {
            assertEquals(OnlineCodeJudge.Verdict.AC, judge.getVerdict(id));
        }
    }

    @Test
    public void submitAfterStopIsNeverProcessed() throws Exception {
        // Pinned as current behavior: once stop() has joined the workers,
        // nothing is left to drain the queue.
        OnlineCodeJudge judge = new OnlineCodeJudge(1);
        addProblem(judge);
        judge.stop();
        judge.submit(new OnlineCodeJudge.Submission("s_late", "u1", "p1", "PYTHON", "print('1 2')"));
        Thread.sleep(300);
        assertEquals(OnlineCodeJudge.Verdict.PENDING, judge.getVerdict("s_late"));
    }

    @Test
    public void workerExceptionLeavesTheVerdictRunning() throws Exception {
        // Pinned as current behavior: the worker swallows every exception, so
        // a problem that breaks process (here null test cases) leaves the
        // submission stuck at RUNNING, and the worker survives to judge the
        // next submission.
        OnlineCodeJudge judge = new OnlineCodeJudge(1);
        try {
            judge.addProblem(new OnlineCodeJudge.Problem("p_bad", null, 1000, 256000));
            judge.submit(new OnlineCodeJudge.Submission("s_bad", "u1", "p_bad", "PYTHON", "print('1 2')"));
            Thread.sleep(500);
            assertEquals(OnlineCodeJudge.Verdict.RUNNING, judge.getVerdict("s_bad"));
            addProblem(judge);
            judge.submit(new OnlineCodeJudge.Submission("s_ok", "u1", "p1", "PYTHON", "print('1 2')"));
            assertEquals(OnlineCodeJudge.Verdict.AC, waitVerdict(judge, "s_ok"));
        } finally {
            judge.stop();
        }
    }

    @Test
    public void onlyOneConcurrentVerdictUpdateWins() throws Exception {
        // The verdict flips through a compare-and-set, so two racing updates
        // from PENDING cannot both succeed.
        for (int round = 0; round < 200; round++) {
            OnlineCodeJudge.Submission sub =
                    new OnlineCodeJudge.Submission("s1", "u1", "p1", "PYTHON", "x");
            CountDownLatch gate = new CountDownLatch(1);
            AtomicInteger wins = new AtomicInteger();
            Runnable race = () -> {
                try {
                    gate.await();
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                if (sub.updateVerdict(OnlineCodeJudge.Verdict.AC)) {
                    wins.incrementAndGet();
                }
            };
            Thread t1 = new Thread(race);
            Thread t2 = new Thread(race);
            t1.start();
            t2.start();
            gate.countDown();
            t1.join(5000);
            t2.join(5000);
            assertEquals(1, wins.get());
            assertEquals(OnlineCodeJudge.Verdict.AC, sub.getVerdict());
        }
    }
}
