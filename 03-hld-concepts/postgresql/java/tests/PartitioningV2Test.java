/**
 * Tests for the v2-advanced Partitioning: month-bucket partition names
 * derived from the date prefix, including the short-input failure case.
 *
 * Converted from the pre-existing one-case stub PartitioningTest.java; the
 * original assertion survives in fullDateGetsMonthBucket. Bare `assert`
 * replaced with explicit AssertionError checks (asserts are inert without
 * -ea).
 */
public class PartitioningV2Test {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        fullDateGetsMonthBucket();
        sameMonthSamePartitionRegardlessOfDay();
        shortInputThrows();
        dashlessInputPassesThrough();
        System.out.println("PartitioningV2Test passed");
    }

    private static void fullDateGetsMonthBucket() {
        check("part_2023_10".equals(Partitioning.getPartition("2023-10-15")),
                "2023-10-15 should map to part_2023_10");
    }

    private static void sameMonthSamePartitionRegardlessOfDay() {
        check(Partitioning.getPartition("2023-10-01")
                .equals(Partitioning.getPartition("2023-10-31")),
                "same month should share a partition");
        check(!Partitioning.getPartition("2023-10-15")
                .equals(Partitioning.getPartition("2023-11-15")),
                "different months should not share a partition");
    }

    private static void shortInputThrows() {
        // Pinned as current behavior: substring(0, 7) throws on short input
        // (the python version slices silently instead - see findings).
        try {
            Partitioning.getPartition("2023");
            throw new AssertionError("short input should throw");
        } catch (StringIndexOutOfBoundsException expected) {
            // expected
        }
    }

    private static void dashlessInputPassesThrough() {
        check("part_2023101".equals(Partitioning.getPartition("20231015")),
                "dash-less input should keep its digits");
    }
}
