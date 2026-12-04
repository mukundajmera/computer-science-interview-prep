import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

import interpreter.v2.BooleanFilterInterpreterDemo;
import interpreter.v2.BooleanFilterInterpreterDemo.*;

/**
 * Tests for the v2-variant boolean filter rule interpreter.
 */
public class BooleanFilterInterpreterV2Test {

    private static final List<Map<String, Object>> RECORDS = List.of(
            Map.of("id", 1, "role", "admin", "age", 35, "email", "alice@corp.com"),
            Map.of("id", 2, "role", "developer", "age", 28, "email", "bob@contractor.org"),
            Map.of("id", 3, "role", "admin", "age", 22, "email", "carol@corp.com")
    );

    @Test
    @DisplayName("AND of Equals and GreaterThan matches only the senior admin")
    void testAndWithEqualsAndGreaterThan() {
        FilterExpression rule = new AndExpression(
                new EqualsExpression("role", "admin"),
                new GreaterThanExpression("age", 30.0)
        );
        List<Map<String, Object>> res = BooleanFilterInterpreterDemo.filter(RECORDS, rule);
        assertEquals(1, res.size());
        assertEquals(1, res.get(0).get("id"));
    }

    @Test
    @DisplayName("OR matches records satisfying either side")
    void testOrExpressionMatchesEitherSide() {
        FilterExpression rule = new OrExpression(
                new EqualsExpression("role", "admin"),
                new GreaterThanExpression("age", 30.0)
        );
        List<Map<String, Object>> res = BooleanFilterInterpreterDemo.filter(RECORDS, rule);
        assertEquals(2, res.size());
        assertEquals(1, res.get(0).get("id"));
        assertEquals(3, res.get(1).get("id"));
    }

    @Test
    @DisplayName("Contains combined with NOT excludes developers outside corp mail")
    void testContainsWithNotExpression() {
        FilterExpression rule = new AndExpression(
                new ContainsExpression("email", "@corp.com"),
                new NotExpression(new EqualsExpression("role", "developer"))
        );
        assertEquals(2, BooleanFilterInterpreterDemo.filter(RECORDS, rule).size());
    }

    @Test
    @DisplayName("Missing fields, null records and non-numeric values never match")
    void testMissingFieldAndNullRecordDoNotMatch() {
        GreaterThanExpression greater = new GreaterThanExpression("age", 30.0);
        assertFalse(greater.interpret(Map.of("role", "admin")));
        assertFalse(greater.interpret(null));

        ContainsExpression contains = new ContainsExpression("email", "@corp.com");
        assertFalse(contains.interpret(Map.of("id", 9)));

        EqualsExpression equals = new EqualsExpression("role", "admin");
        assertFalse(equals.interpret(null));

        // Non-numeric values never satisfy a GreaterThan comparison.
        assertFalse(greater.interpret(Map.of("age", "thirty")));
    }
}
