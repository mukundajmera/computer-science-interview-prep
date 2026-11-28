package v2_extended.multi_region;

/**
 * v2 record: identical shape to v1 (id, data, hlc, origin region,
 * tombstone). The record was not the weakness the docs name; the
 * changes live in the clock (drift bound) and the database (bounded
 * queues, metrics).
 */
public class Record {
    private String id;
    private String data;
    private HybridLogicalClock hlc;
    private String originRegion;
    private boolean tombstone;

    public Record(String id, String data, HybridLogicalClock hlc, String originRegion, boolean tombstone) {
        this.id = id;
        this.data = data;
        this.hlc = hlc;
        this.originRegion = originRegion;
        this.tombstone = tombstone;
    }

    public String getId() { return id; }
    public String getData() { return data; }
    public HybridLogicalClock getHlc() { return hlc; }
    public String getOriginRegion() { return originRegion; }
    public boolean isTombstone() { return tombstone; }
}
