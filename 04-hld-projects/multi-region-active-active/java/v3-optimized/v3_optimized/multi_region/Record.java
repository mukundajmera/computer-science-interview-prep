package v3_optimized.multi_region;

/**
 * v3 parity alias: the record shape was not the weakness the docs name.
 * No new state.
 */
public class Record extends v2_extended.multi_region.Record {
    public Record(String id, String data,
                  v2_extended.multi_region.HybridLogicalClock hlc,
                  String originRegion, boolean tombstone) {
        super(id, data, hlc, originRegion, tombstone);
    }
}
