public class Demo {
    public static void main(String[] args) {
        DataPartitioner partitioner = new DataPartitioner(4);
        System.out.println("hash: " + partitioner.hashPartition("big-tenant"));
        partitioner.pin("big-tenant", 1);
        System.out.println("pinned: " + partitioner.route("big-tenant") + " other: " + partitioner.route("small-tenant"));
    }
}
