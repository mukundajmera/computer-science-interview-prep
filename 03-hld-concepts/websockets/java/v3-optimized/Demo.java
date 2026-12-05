public class Demo {
    public static void main(String[] args) {
        ResumableConnectionManager manager = new ResumableConnectionManager(2);
        manager.connect("chat-1", "u1");
        for (String text : new String[] {"a", "b", "c"}) {
            manager.publish("chat-1", text);
        }
        manager.disconnect("chat-1", "u1");
        ResumableConnectionManager.Resume resume = manager.connect("chat-1", "u1", 1);
        System.out.println(resume.messages.size() + " missed, gap=" + resume.gap);
    }
}
