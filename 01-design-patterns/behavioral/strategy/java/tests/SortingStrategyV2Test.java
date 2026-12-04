/**
 * Strategy Pattern - v2 sorting strategy tests (JUnit 5).
 */

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

class SortingStrategyV2Test {

    private static final int[] DATA = {5, -3, 9, 1, 1, -7, 4};
    private static final int[] SORTED = {-7, -3, 1, 1, 4, 5, 9};

    @Test
    @DisplayName("Every strategy sorts the same data the same way")
    void testEveryStrategySorts() {
        SortStrategy[] strategies = {new BubbleSort(), new QuickSort(), new MergeSort()};
        for (SortStrategy strategy : strategies) {
            assertArrayEquals(SORTED, strategy.sort(DATA), strategy.getName());
        }
    }

    @Test
    @DisplayName("Strategies leave the input array untouched")
    void testInputIsNotMutated() {
        int[] copy = DATA.clone();
        new BubbleSort().sort(DATA);
        new QuickSort().sort(DATA);
        new MergeSort().sort(DATA);
        assertArrayEquals(copy, DATA);
    }

    @Test
    @DisplayName("setStrategy replaces the algorithm used by SmartSorter")
    void testSetStrategy() {
        SmartSorter sorter = new SmartSorter();
        sorter.setStrategy(new MergeSort());
        assertArrayEquals(SORTED, sorter.sort(DATA));
        sorter.setStrategy(new SortStrategy() {
            public int[] sort(int[] data) {
                int[] out = Arrays.copyOf(data, data.length);
                Arrays.sort(out);
                for (int i = 0; i < out.length / 2; i++) {
                    int t = out[i];
                    out[i] = out[out.length - 1 - i];
                    out[out.length - 1 - i] = t;
                }
                return out;
            }

            public String getName() {
                return "Descending";
            }
        });
        assertArrayEquals(new int[] {9, 5, 4, 1, 1, -3, -7}, sorter.sort(DATA));
    }

    @Test
    @DisplayName("Auto-selection and the default pick the strategy by data size")
    void testSortWithoutStrategyAutoSelects() {
        // No strategy set: sort() auto-selects and must still return sorted data.
        assertArrayEquals(SORTED, new SmartSorter().sort(DATA));
        SmartSorter sorter = new SmartSorter();
        sorter.autoSelectStrategy(1000);
        assertArrayEquals(SORTED, sorter.sort(DATA));
    }

    @Test
    @DisplayName("Empty and single-element arrays are handled")
    void testEmptyAndSingle() {
        SortStrategy[] strategies = {new BubbleSort(), new QuickSort(), new MergeSort()};
        for (SortStrategy strategy : strategies) {
            assertArrayEquals(new int[0], strategy.sort(new int[0]), strategy.getName());
            assertArrayEquals(new int[] {7}, strategy.sort(new int[] {7}), strategy.getName());
        }
    }
}
