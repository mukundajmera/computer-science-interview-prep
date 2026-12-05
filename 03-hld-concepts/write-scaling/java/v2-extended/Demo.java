public class Demo {
    public static void main(String[] args) {
        SaltedRouter router = new SaltedRouter(8, 3, 4);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            out.append(router.route("celebrity")).append(' ');
        }
        System.out.println(out.toString().trim());
        System.out.println(router.readPartitions("celebrity"));
    }
}
