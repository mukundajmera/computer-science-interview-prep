package v2_extended;

import java.util.Arrays;

public class Demo {
    public static void main(String[] args) {
        System.out.println("Read Scaling Demo");
        ReadReplicaRouter router = new ReadReplicaRouter("db-primary", Arrays.asList("db-replica-1", "db-replica-2"), 5000);

        System.out.println("Write to primary: " + router.routeWrite("user1"));
        System.out.println("Read without write: " + router.routeRead("user2"));

        router.updateReplicaLag("db-replica-1", 100);
        router.updateReplicaHealth("db-replica-2", false);

        System.out.println("Read eligible replica: " + router.routeRead("user3"));

        // v2: least-lag strategy
        ReadReplicaRouter leastLag = new ReadReplicaRouter("db-primary", Arrays.asList("db-replica-1", "db-replica-2"), 5000, ReadReplicaRouter.LEAST_LAG);
        leastLag.updateReplicaLag("db-replica-1", 300);
        leastLag.updateReplicaLag("db-replica-2", 50);
        System.out.println("Least-lag read: " + leastLag.routeRead("user4"));
        System.out.println("Least-lag read again: " + leastLag.routeRead("user4"));
    }
}
