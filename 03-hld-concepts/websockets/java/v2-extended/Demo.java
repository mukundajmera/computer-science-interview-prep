public class Demo {
    public static void main(String[] args) {
        HeartbeatConnectionManager manager = new HeartbeatConnectionManager(30);
        manager.connect("chat-1", "u1", 0);
        manager.connect("chat-1", "u2", 0);
        manager.heartbeat("u1", 20);
        System.out.println(manager.evictStale(35));
        System.out.println(manager.broadcastTargets("chat-1"));
    }
}
