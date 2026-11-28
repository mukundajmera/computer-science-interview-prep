import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * v3 per-bucket hot-tier index: parity copy of v2's SkipListSortedSetV2
 * (same ordering, same semantics) so the v3 track is self-contained.
 * See LeaderboardServiceV3 for the v3 improvement list.
 */
public class SkipListSortedSetV3 {
    public static class Entry implements Comparable<Entry> {
        public final String userId;
        public final int score;
        public final long timestamp;

        public Entry(String userId, int score, long timestamp) {
            this.userId = userId;
            this.score = score;
            this.timestamp = timestamp;
        }

        @Override
        public int compareTo(Entry other) {
            if (this.score != other.score) {
                return Integer.compare(other.score, this.score);
            }
            if (this.timestamp != other.timestamp) {
                return Long.compare(this.timestamp, other.timestamp);
            }
            return this.userId.compareTo(other.userId);
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            Entry entry = (Entry) obj;
            return score == entry.score &&
                   timestamp == entry.timestamp &&
                   Objects.equals(userId, entry.userId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, score, timestamp);
        }
    }

    private final Set<Entry> sortedSet;
    private final Map<String, Entry> userMap;

    public SkipListSortedSetV3() {
        this.sortedSet = new ConcurrentSkipListSet<>();
        this.userMap = new ConcurrentHashMap<>();
    }

    public synchronized void updateScore(String userId, int newScore, long timestamp) {
        Entry oldEntry = userMap.get(userId);
        if (oldEntry != null) {
            sortedSet.remove(oldEntry);
        }
        Entry newEntry = new Entry(userId, newScore, timestamp);
        sortedSet.add(newEntry);
        userMap.put(userId, newEntry);
    }

    public synchronized void removeUser(String userId) {
        Entry oldEntry = userMap.remove(userId);
        if (oldEntry != null) {
            sortedSet.remove(oldEntry);
        }
    }

    public synchronized int getRank(String userId) {
        Entry userEntry = userMap.get(userId);
        if (userEntry == null) {
            return -1;
        }
        int rank = 1;
        for (Entry entry : sortedSet) {
            if (entry.equals(userEntry)) {
                return rank;
            }
            rank++;
        }
        return -1;
    }

    public int size() {
        return userMap.size();
    }

    public Iterable<Entry> entries() {
        return sortedSet;
    }
}
