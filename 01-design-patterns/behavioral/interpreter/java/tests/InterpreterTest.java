import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

public class InterpreterTest {

    @Test
    @DisplayName("Individual expression nodes evaluate arithmetic correctly")
    void testIndividualExpressions() {
        Expression num5 = new NumberExpression(5);
        Expression num3 = new NumberExpression(3);

        assertEquals(5, num5.interpret());
        assertEquals(3, num3.interpret());

        Expression add = new AddExpression(num5, num3);
        assertEquals(8, add.interpret());

        Expression sub = new SubtractExpression(num5, num3);
        assertEquals(2, sub.interpret());

        Expression mul = new MultiplyExpression(num5, num3);
        assertEquals(15, mul.interpret());
    }

    @Test
    @DisplayName("ExpressionParser correctly parses and evaluates postfix expressions")
    void testExpressionParserEvaluation() {
        ExpressionParser parser = new ExpressionParser();

        assertEquals(7, parser.parse("3 4 +").interpret());
        assertEquals(5, parser.parse("10 5 -").interpret());
        assertEquals(42, parser.parse("6 7 *").interpret());
        assertEquals(35, parser.parse("3 4 + 5 *").interpret());
        assertEquals(50, parser.parse("10 2 3 + *").interpret());
    }

    @Test
    @DisplayName("ExpressionParser throws IllegalArgumentException on invalid operator")
    void testParserThrowsOnInvalidOperator() {
        ExpressionParser parser = new ExpressionParser();
        assertThrows(IllegalArgumentException.class, () -> parser.parse("3 4 /"));
    }
}
