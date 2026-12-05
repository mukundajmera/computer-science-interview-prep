public class Demo {
    public static void main(String[] args) {
        BackpressureBuffer<Integer> buf = new BackpressureBuffer<>(4, 3, 1);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            out.append(buf.offer(i)).append(' ');
        }
        System.out.println(out.toString().trim());
        System.out.println(buf.takeBatch(3) + " " + buf.isSlow());
    }
}
