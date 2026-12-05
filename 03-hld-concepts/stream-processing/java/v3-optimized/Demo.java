public class Demo {
    public static void main(String[] args) {
        CheckpointedAggregator agg = new CheckpointedAggregator(10);
        agg.processEvent("a", 1, 5);
        agg.processEvent("b", 4, 7);
        CheckpointedAggregator.Snapshot checkpoint = agg.snapshot();
        agg.processEvent("c", 12, 1); // lost in the crash
        agg.restore(checkpoint);
        // The source replays from before the checkpoint, so "a" and "b" arrive again.
        System.out.println(agg.processEvent("a", 1, 5) + " " + agg.processEvent("b", 4, 7)
                + " " + agg.processEvent("c", 12, 1));
        for (CheckpointedAggregator.WindowTotal w : agg.advanceWatermark(100)) {
            System.out.println("[" + w.start + ", " + w.end + ") count=" + w.count + " total=" + w.total);
        }
    }
}
