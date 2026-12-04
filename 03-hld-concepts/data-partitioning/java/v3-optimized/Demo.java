public class Demo {
    public static void main(String[] args) {
        DataPartitioner partitioner = new DataPartitioner(4);
        System.out.println("hash: " + partitioner.hashPartition("big-tenant"));
        partitioner.pin("small-tenant", 3);
        System.out.println("pinned: " + partitioner.route("small-tenant"));
        partitioner.spread("big-tenant", 3);
        StringBuilder writes = new StringBuilder();
        for (int n = 0; n < 6; n++) {
            writes.append(partitioner.writePartition("big-tenant", n)).append(' ');
        }
        System.out.println("writes: " + writes.toString().trim());
        System.out.println("reads visit: " + partitioner.readPartitions("big-tenant"));
    }
}
