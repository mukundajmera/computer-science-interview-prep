import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class TransitionTest {

    @Test
    public void testTransitionGetters() {
        Transition<String, String> transition = new Transition<>("A", "B", "EVENT", null);
        Assertions.assertEquals("A", transition.getFromState());
        Assertions.assertEquals("B", transition.getToState());
        Assertions.assertEquals("EVENT", transition.getEvent());
    }

    @Test
    public void testEvaluateGuardWithNullGuardReturnsTrue() {
        Transition<String, String> transition = new Transition<>("A", "B", "EVENT", null);
        Assertions.assertEquals(true, transition.evaluateGuard("ctx", "payload"));
    }

    @Test
    public void testExecuteActionsWithMultipleActions() {
        Transition<StringBuilder, String> transition = new Transition<>("A", "B", "EVENT", null);
        transition.addTransitionAction((ctx, payload) -> ctx.append("1"));
        transition.addTransitionAction((ctx, payload) -> ctx.append("2"));
        
        StringBuilder sb = new StringBuilder();
        transition.executeActions(sb, "payload");
        
        Assertions.assertEquals("12", sb.toString());
    }
}
