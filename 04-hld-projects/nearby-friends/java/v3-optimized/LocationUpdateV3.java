/**
 * v3 LocationUpdate: identical value shape to v2 (state-free alias).
 * See NearbyFriendsServiceV3 for the v3 improvement list.
 */
public class LocationUpdateV3 extends LocationUpdateV2 {

    public LocationUpdateV3(String userId, double latitude, double longitude, long timestamp) {
        super(userId, latitude, longitude, timestamp);
    }
}
