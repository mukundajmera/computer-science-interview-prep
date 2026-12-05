public class Demo {
    public static void main(String[] args) {
        SimZk zk = new SimZk();
        ZkLock a = new ZkLock(zk, "/lock", "s1");
        ZkLock b = new ZkLock(zk, "/lock", "s2");
        System.out.println(a.acquire() + " " + b.acquire());
        a.release();
        System.out.println(b.isHeld());
    }
}
