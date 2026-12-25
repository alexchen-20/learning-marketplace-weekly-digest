package education.marketplace.config;

import java.net.URI;
import java.time.Duration;

public record DigestConfiguration(
        int port,
        URI publicDigestUrl,
        String cronExpression,
        Duration requestTimeout) {

    public static DigestConfiguration fromEnvironment() {
        return new DigestConfiguration(
                Integer.parseInt(System.getenv().getOrDefault("PORT", "8080")),
                URI.create(required("PUBLIC_DIGEST_URL")),
                System.getenv().getOrDefault("DIGEST_CRON", "0 9 * * 1"),
                Duration.ofSeconds(20));
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required");
        }
        return value;
    }
}
