package metrics.v1;

/** Aggregated total for one tumbling window of one metric. */
public final class WindowRollup {
    private final String metricName;
    private final long windowStartMs;
    private final long windowEndMs;
    private final double totalValue;
    private final long pointCount;

    public WindowRollup(String metricName, long windowStartMs, long windowEndMs,
                        double totalValue, long pointCount) {
        this.metricName = metricName;
        this.windowStartMs = windowStartMs;
        this.windowEndMs = windowEndMs;
        this.totalValue = totalValue;
        this.pointCount = pointCount;
    }

    public String metricName() { return metricName; }
    public long windowStartMs() { return windowStartMs; }
    public long windowEndMs() { return windowEndMs; }
    public double totalValue() { return totalValue; }
    public long pointCount() { return pointCount; }
}
