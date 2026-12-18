import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class StateMachineBuilderTest {

    @Test
    void testBuildSimpleStateMachine() {
        StateMachineBuilder<String, String> builder = new StateMachineBuilder<>();
        builder.withInitialState("START")
               .withState("END", true);
        builder.withTransition()
               .from("START").to("END").on("GO")
               .create();
        
        StateMachine<String, String> sm = builder.build();
        
        Assertions.assertEquals("START", sm.getCurrentState());
        sm.fire("GO", "ctx", "payload");
        Assertions.assertEquals("END", sm.getCurrentState());
    }

    @Test
    void testSingleStateMachine() {
        StateMachineBuilder<Object, Object> builder = new StateMachineBuilder<>();
        builder.withInitialState("ONLY");
        
        StateMachine<Object, Object> sm = builder.build();
        
        Assertions.assertEquals("ONLY", sm.getCurrentState());
        Assertions.assertFalse(sm.isTerminal());
    }

    @Test
    void testBuildWithoutInitialStateThrowsException() {
        StateMachineBuilder<Object, Object> builder = new StateMachineBuilder<>();
        builder.withState("STATE1", false);
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            builder.build();
        });
    }
}
