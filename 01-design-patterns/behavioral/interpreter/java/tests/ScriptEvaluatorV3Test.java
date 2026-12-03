import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import interpreter.v3.ScriptEvaluatorDemo;
import interpreter.v3.ScriptEvaluatorDemo.*;

/**
 * Tests for the v3-advanced script evaluator with variables, functions and memoization.
 */
public class ScriptEvaluatorV3Test {

    private ExecutionContext buildCtx() {
        ExecutionContext ctx = new ExecutionContext();
        ctx.setVariable("x", 10.0);
        ctx.setVariable("y", 4.0);
        return ctx;
    }

    private ScriptExpression maxFormula() {
        // max(x * 2, y + 20)
        return new FunctionCall("max", List.of(
                new BinaryOperation(new VariableReference("x"), "*", new NumberLiteral(2.0)),
                new BinaryOperation(new VariableReference("y"), "+", new NumberLiteral(20.0))
        ));
    }

    @Test
    @DisplayName("Formula with variables and a function call evaluates correctly")
    void testFormulaWithVariablesAndFunctionCall() {
        ExecutionContext ctx = buildCtx();
        assertEquals(24.0, maxFormula().evaluate(ctx), 0.001);
    }

    @Test
    @DisplayName("Memoized expression evaluates its inner tree only once")
    void testMemoizedExpressionAvoidsReevaluation() {
        ExecutionContext ctx = buildCtx();
        MemoizedExpression memo = new MemoizedExpression(maxFormula());

        memo.evaluate(ctx);
        int countAfterFirst = ctx.getEvaluationCount();
        assertTrue(countAfterFirst > 0);

        assertEquals(24.0, memo.evaluate(ctx), 0.001);
        // Second evaluation was served from the memo cache.
        assertEquals(countAfterFirst, ctx.getEvaluationCount());
    }

    @Test
    @DisplayName("Changing a variable invalidates the memo cache")
    void testSetVariableInvalidatesMemoCache() {
        ExecutionContext ctx = buildCtx();
        MemoizedExpression memo = new MemoizedExpression(
                new BinaryOperation(new VariableReference("x"), "*", new NumberLiteral(2.0)));
        assertEquals(20.0, memo.evaluate(ctx), 0.001);

        ctx.setVariable("x", 100.0);
        assertEquals(200.0, memo.evaluate(ctx), 0.001);
    }

    @Test
    @DisplayName("Division by zero throws ArithmeticException")
    void testDivisionByZeroThrows() {
        ExecutionContext ctx = buildCtx();
        ScriptExpression divZero = new BinaryOperation(
                new NumberLiteral(10.0), "/", new NumberLiteral(0.0));
        assertThrows(ArithmeticException.class, () -> divZero.evaluate(ctx));
    }

    @Test
    @DisplayName("Undefined variables and unknown functions throw IllegalArgumentException")
    void testUndefinedVariableAndUnknownFunctionThrow() {
        ExecutionContext ctx = buildCtx();
        assertThrows(IllegalArgumentException.class,
                () -> new VariableReference("missing").evaluate(ctx));
        assertThrows(IllegalArgumentException.class,
                () -> new FunctionCall("nosuchfn", List.of(new NumberLiteral(1.0))).evaluate(ctx));
    }
}
