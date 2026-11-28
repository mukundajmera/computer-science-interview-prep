package v3_optimized;

import java.util.ArrayList;
import java.util.List;

/**
 * v3 optimization 2b (PITFALLS.md #3): delays chat rendering until the
 * viewer's video catches up.
 *
 * Messages are posted on the same NTP timeline the SEI stamps provide.
 * renderable(videoPosition) returns exactly the pending messages at or
 * behind the viewer's current video position, in timestamp order
 * (arrival order within a timestamp), each returned exactly once - a
 * viewer with a bigger buffer sees the same chat as everyone else, just
 * later, and never a spoiler "from the future". Pending messages are
 * bounded: past maxPending the oldest are dropped and counted, so a
 * viewer who pauses for an hour cannot grow memory without limit.
 * Use ONE synchronizer per viewer/player: renderable() consumes, so a
 * shared instance would release messages on another viewer's position.
 */
public class ChatSynchronizer {

    private static class Pending {
        final double ntpTs;
        final long seq;
        final String text;

        Pending(double ntpTs, long seq, String text) {
            this.ntpTs = ntpTs;
            this.seq = seq;
            this.text = text;
        }
    }

    private final int maxPending;
    private final List<Pending> pending = new ArrayList<>(); // arrival-ordered
    private long seq = 0;
    private int droppedCount = 0;

    public ChatSynchronizer(int maxPending) {
        this.maxPending = maxPending;
    }

    public ChatSynchronizer() {
        this(10000);
    }

    public synchronized void post(double ntpTs, String text) {
        pending.add(new Pending(ntpTs, seq, text));
        seq++;
        while (pending.size() > maxPending) {
            pending.remove(0); // oldest by arrival
            droppedCount++;
        }
    }

    public synchronized List<String> renderable(double videoPosition) {
        List<Pending> ready = new ArrayList<>();
        List<Pending> remaining = new ArrayList<>();
        for (Pending message : pending) {
            if (message.ntpTs <= videoPosition) {
                ready.add(message);
            } else {
                remaining.add(message);
            }
        }
        pending.clear();
        pending.addAll(remaining);
        ready.sort((a, b) -> {
            int byTs = Double.compare(a.ntpTs, b.ntpTs);
            return byTs != 0 ? byTs : Long.compare(a.seq, b.seq);
        });
        List<String> texts = new ArrayList<>();
        for (Pending message : ready) {
            texts.add(message.text);
        }
        return texts;
    }

    public synchronized int pendingCount() {
        return pending.size();
    }

    public synchronized int droppedCount() {
        return droppedCount;
    }
}
