public class Demo {
    public static void main(String[] args) {
        SessionWindowAggregator agg = new SessionWindowAggregator(5);
        long[] times = {1, 3, 7, 20};
        for (long t : times) {
            agg.processEvent("user-1", t);
        }
        for (SessionWindowAggregator.SessionResult r : agg.advanceWatermark(100)) {
            System.out.println(r.key + " [" + r.start + ", " + r.end + ") count=" + r.count);
        }
    }
}
