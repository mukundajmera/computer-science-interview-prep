public class Demo {
    public static void main(String[] args) {
        SimZk zk = new SimZk();
        zk.create("/config", "a");
        new ConfigWatcher(zk, "/config", (data, version) -> System.out.println(data + " " + version)).start();
        zk.set("/config", "b");
        zk.delete("/config");
    }
}
