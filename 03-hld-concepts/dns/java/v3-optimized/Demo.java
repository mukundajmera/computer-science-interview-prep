package v3optimized;

import java.util.List;
import java.util.Map;

public class Demo {
    public static void main(String[] args) {
        DnsResolver resolver = new DnsResolver(
            Map.of("api.example.com", List.of("10.0.0.1", "10.0.0.2")), 5000, System::currentTimeMillis);

        System.out.println(resolver.resolve("api.example.com", 1000));
        System.out.println(resolver.resolve("missing.example.com", 1000));
        System.out.println(resolver.resolve("missing.example.com", 1000));
        resolver.markUnhealthy("api.example.com", "10.0.0.1");
        System.out.println(resolver.resolve("api.example.com", 1000));
    }
}
