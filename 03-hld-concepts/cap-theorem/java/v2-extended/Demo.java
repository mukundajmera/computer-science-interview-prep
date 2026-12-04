import java.util.Collections;

public class Demo {
    public static void main(String[] args) {
        CapSystem system = new CapSystem(CapSystem.Mode.AP,
                Collections.singletonMap("charge_card", CapSystem.Mode.CP));
        System.out.println("feed read: " + system.read("read_feed", true));
        System.out.println("charge card: " + system.read("charge_card", true));
    }
}
