/** Per-rule delivery statistics kept by the v2 engine. */
public class RuleStats {
    private int triggerCount;
    private int suppressedCount;
    private int sinkFailures;
    private long lastTriggerTime = -1;  // -1 = never fired

    public RuleStats() {}

    public RuleStats(int triggerCount, int suppressedCount, int sinkFailures, long lastTriggerTime) {
        this.triggerCount = triggerCount;
        this.suppressedCount = suppressedCount;
        this.sinkFailures = sinkFailures;
        this.lastTriggerTime = lastTriggerTime;
    }

    public int getTriggerCount() { return triggerCount; }
    public int getSuppressedCount() { return suppressedCount; }
    public int getSinkFailures() { return sinkFailures; }
    public long getLastTriggerTime() { return lastTriggerTime; }

    void incrementTriggerCount(long at) { triggerCount++; lastTriggerTime = at; }
    void incrementSuppressedCount() { suppressedCount++; }
    void incrementSinkFailures() { sinkFailures++; }
}
