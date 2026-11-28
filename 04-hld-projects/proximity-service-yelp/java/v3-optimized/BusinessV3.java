/**
 * v3 Business: same fields as v2 (id, lat, lon, category, rating,
 * openNow). The 3-arg constructor preserves v1 call sites. See
 * ProximityServiceV3 for the v3 improvement list.
 */
public class BusinessV3 {
    private final String id;
    private final double lat;
    private final double lon;
    private final String category;
    private final double rating;
    private final boolean openNow;

    public BusinessV3(String id, double lat, double lon) {
        this(id, lat, lon, "", 0.0, true);
    }

    public BusinessV3(String id, double lat, double lon, String category, double rating, boolean openNow) {
        this.id = id;
        this.lat = lat;
        this.lon = lon;
        this.category = category;
        this.rating = rating;
        this.openNow = openNow;
    }

    public String getId() {
        return id;
    }

    public double getLat() {
        return lat;
    }

    public double getLon() {
        return lon;
    }

    public String getCategory() {
        return category;
    }

    public double getRating() {
        return rating;
    }

    public boolean isOpenNow() {
        return openNow;
    }
}
