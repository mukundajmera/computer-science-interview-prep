import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class HungarianAlgorithmTest {

    @Test
    public void testOptimalMatchingForSimpleMatrix() {
        // 2x2 matrix where optimal is diagonal
        double[][] costMatrix = {
            {1.0, 10.0},
            {10.0, 1.0}
        };
        HungarianAlgorithm ha = new HungarianAlgorithm(costMatrix);
        int[] result = ha.execute();
        
        Assertions.assertEquals(0, result[0]);
        Assertions.assertEquals(1, result[1]);
    }

    @Test
    public void testIrregularMatrixThrowsException() {
        // Matrix with inconsistent row lengths
        double[][] costMatrix = {
            {1.0, 2.0},
            {3.0}
        };
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new HungarianAlgorithm(costMatrix);
        });
    }

    @Test
    public void testSingleElementMatrix() {
        double[][] costMatrix = {{5.0}};
        HungarianAlgorithm ha = new HungarianAlgorithm(costMatrix);
        int[] result = ha.execute();
        
        Assertions.assertEquals(1, result.length);
        Assertions.assertEquals(0, result[0]);
    }
}
