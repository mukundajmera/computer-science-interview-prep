public class Demo {
    public static void main(String[] args) {
        long[] now = {0};
        CapSystem system = new CapSystem(CapSystem.Mode.AP, null, 1000, () -> now[0]);
        system.startPartition();
        now[0] = 500;
        System.out.println("after 500 ms: " + system.read("read_feed"));
        now[0] = 1500;
        System.out.println("after 1500 ms: " + system.read("read_feed"));
    }
}
