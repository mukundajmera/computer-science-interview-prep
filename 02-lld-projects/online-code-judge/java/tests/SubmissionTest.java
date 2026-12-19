import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SubmissionTest {

    @Test
    public void testSubmissionInitialization() {
        Submission sub = new Submission("sub1", "user1", "prob1", "PYTHON", "print('hello')");
        Assertions.assertEquals("sub1", sub.getId());
        Assertions.assertEquals(Verdict.PENDING, sub.getVerdict());
        Assertions.assertEquals("PYTHON", sub.getLanguage());
    }

    @Test
    public void testUpdateVerdictBoundaryConditions() {
        Submission sub = new Submission("sub2", "user1", "prob1", "PYTHON", "code");
        
        // Valid transition from PENDING to RUNNING
        boolean firstUpdate = sub.updateVerdict(Verdict.RUNNING);
        Assertions.assertEquals(true, firstUpdate);
        Assertions.assertEquals(Verdict.RUNNING, sub.getVerdict());

        // Valid transition from RUNNING to AC
        boolean secondUpdate = sub.updateVerdict(Verdict.AC);
        Assertions.assertEquals(true, secondUpdate);
        Assertions.assertEquals(Verdict.AC, sub.getVerdict());

        // Invalid transition from AC (final) to PENDING
        boolean thirdUpdate = sub.updateVerdict(Verdict.PENDING);
        Assertions.assertEquals(false, thirdUpdate);
        Assertions.assertEquals(Verdict.AC, sub.getVerdict());
    }

    @Test
    public void testEmptyCodeSubmission() {
        Submission sub = new Submission("sub3", "user1", "prob1", "PYTHON", "");
        Assertions.assertEquals("", sub.getCode());
        Assertions.assertEquals("prob1", sub.getProblemId());
        
        // Ensure verdict can be set to RE for empty code
        sub.updateVerdict(Verdict.RE);
        Assertions.assertEquals(Verdict.RE, sub.getVerdict());
    }
}
