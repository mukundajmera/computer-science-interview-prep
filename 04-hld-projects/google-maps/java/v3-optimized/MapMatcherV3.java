import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * v3 map matching (PITFALLS.md #4: GPS noise).
 *
 * Raw GPS samples jitter by meters; routing against raw coordinates snaps
 * a car onto the wrong street. MapMatcherV3 snaps each sample to the
 * nearest edge within a search radius, with a continuity bonus that keeps
 * the match on the street the vehicle is already on when two candidates
 * are near-equidistant (the classic overpass/parallel-street flip).
 * Continuity is directional: the bonus applies when the candidate is the
 * same edge or starts where the previous edge ends; merely sharing a node
 * backwards (a U-turn) gets no bonus, or the bonus would pin the track to
 * the street it just left at every intersection. Samples farther than the
 * radius from every edge match to null: an honest "off the known network"
 * instead of a wild snap.
 *
 * Java API note: v2's RoadGraphV2 keeps its edge map private, so the
 * candidate edges are passed explicitly (Python iterates graph.edges).
 */
public class MapMatcherV3 {

    private static final double METERS_PER_DEG_LAT = 110540.0;

    public static class MatchedPoint {
        public final double[] sample; // {lat, lng}
        public final RoadGraphV2.Edge edge;
        public final double snappedLat;
        public final double snappedLng;
        public final double distanceMeters;

        MatchedPoint(double[] sample, RoadGraphV2.Edge edge, double snappedLat, double snappedLng, double distanceMeters) {
            this.sample = sample;
            this.edge = edge;
            this.snappedLat = snappedLat;
            this.snappedLng = snappedLng;
            this.distanceMeters = distanceMeters;
        }
    }

    private final RoadGraphV2 graph;
    private final List<RoadGraphV2.Edge> candidateEdges;
    private final double maxSearchRadiusMeters;
    private final double continuityBonusMeters;

    public MapMatcherV3(RoadGraphV2 graph, Collection<RoadGraphV2.Edge> candidateEdges,
                        double maxSearchRadiusMeters, double continuityBonusMeters) {
        if (maxSearchRadiusMeters <= 0) {
            throw new IllegalArgumentException("search radius must be positive");
        }
        if (continuityBonusMeters < 0) {
            throw new IllegalArgumentException("continuity bonus can't be negative");
        }
        this.graph = graph;
        this.candidateEdges = new ArrayList<>(candidateEdges);
        this.maxSearchRadiusMeters = maxSearchRadiusMeters;
        this.continuityBonusMeters = continuityBonusMeters;
    }

    /**
     * Snaps each {lat, lng} sample. Continuity is sequential: the bonus
     * applies against the previous sample's matched edge.
     */
    public List<MatchedPoint> match(List<double[]> samples) {
        List<MatchedPoint> results = new ArrayList<>();
        RoadGraphV2.Edge previousEdge = null;
        for (double[] sample : samples) {
            double lat = sample[0];
            double lng = sample[1];
            MatchedPoint best = null;
            double bestScore = Double.POSITIVE_INFINITY;
            for (RoadGraphV2.Edge edge : candidateEdges) {
                double[] projection = project(lat, lng, edge);
                if (projection == null) {
                    continue;
                }
                double distance = projection[0];
                if (distance > maxSearchRadiusMeters) {
                    continue;
                }
                double score = distance;
                if (previousEdge != null && continues(edge, previousEdge)) {
                    score = Math.max(0.0, score - continuityBonusMeters);
                }
                if (score < bestScore) {
                    bestScore = score;
                    best = new MatchedPoint(sample, edge, projection[1], projection[2], distance);
                }
            }
            results.add(best);
            if (best != null) {
                previousEdge = best.edge;
            }
        }
        return results;
    }

    private static boolean continues(RoadGraphV2.Edge candidate, RoadGraphV2.Edge previous) {
        return candidate == previous || candidate.sourceId.equals(previous.targetId);
    }

    /** Distance from the sample to the edge's segment in meters, on a
     * local equirectangular plane centered on the sample. */
    private double[] project(double lat, double lng, RoadGraphV2.Edge edge) {
        RoadGraphV2.Node n1 = graph.getNode(edge.sourceId);
        RoadGraphV2.Node n2 = graph.getNode(edge.targetId);
        if (n1 == null || n2 == null) {
            return null;
        }
        double kx = METERS_PER_DEG_LAT * Math.cos(Math.toRadians(lat));
        double ky = METERS_PER_DEG_LAT;
        double ax = (n1.lng - lng) * kx;
        double ay = (n1.lat - lat) * ky;
        double bx = (n2.lng - lng) * kx;
        double by = (n2.lat - lat) * ky;
        double dx = bx - ax;
        double dy = by - ay;
        double segLenSq = dx * dx + dy * dy;
        double t = 0.0;
        if (segLenSq != 0.0) {
            t = Math.max(0.0, Math.min(1.0, -(ax * dx + ay * dy) / segLenSq));
        }
        double qx = ax + t * dx;
        double qy = ay + t * dy;
        double distance = Math.hypot(qx, qy);
        return new double[]{distance, lat + qy / ky, lng + qx / kx};
    }
}
