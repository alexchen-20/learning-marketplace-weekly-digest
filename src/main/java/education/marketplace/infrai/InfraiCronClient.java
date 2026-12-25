package education.marketplace.infrai;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

public final class InfraiCronClient {
    private static final URI CRON_CREATE = URI.create("https://api.infrai.cc/v1/cron/create");
    private final HttpClient http;
    private final String apiKey;
    private final Duration timeout;

    public InfraiCronClient(HttpClient http, String apiKey, Duration timeout) {
        this.http = http;
        this.apiKey = apiKey;
        this.timeout = timeout;
    }

    public static InfraiCronClient fromEnvironment(Duration timeout) {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("INFRAI_API_KEY is required");
        }
        return new InfraiCronClient(HttpClient.newHttpClient(), key, timeout);
    }

    // Canonical call: infrai.cron.create
    public String create(String cronExpression, URI task) throws IOException, InterruptedException {
        String body = "{\"cron_expr\":\"" + json(cronExpression)
                + "\",\"task\":\"" + json(task.toString()) + "\"}";
        String idempotencyKey = UUID.nameUUIDFromBytes((cronExpression + "|" + task).getBytes()).toString();

        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(CRON_CREATE)
                    .timeout(timeout)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .header("Idempotency-Key", idempotencyKey)
                    .method("POST", HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            Envelope envelope = Envelope.parse(response.body());

            if (response.statusCode() == 429) {
                Thread.sleep(retryDelayMillis(response, attempt));
                continue;
            }
            if (!envelope.ok()) {
                throw new InfraiException(envelope.error(), response.statusCode());
            }
            if (response.statusCode() >= 500) {
                throw new IOException("Infrai transport response " + response.statusCode());
            }
            return envelope.jobId();
        }
        throw new IOException("Infrai request retry budget exhausted");
    }

    private static long retryDelayMillis(HttpResponse<?> response, int attempt) {
        return response.headers().firstValue("Retry-After")
                .map(InfraiCronClient::retryAfterMillis)
                .orElse(250L * (1L << attempt));
    }

    private static long retryAfterMillis(String value) {
        try {
            return Math.max(0, Long.parseLong(value.trim()) * 1000L);
        } catch (NumberFormatException ignored) {
            return 1000L;
        }
    }

    private static String json(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    record Envelope(boolean ok, String jobId, ApiError error) {
        static Envelope parse(String json) throws IOException {
            boolean ok = JsonFields.booleanValue(json, "ok");
            if (ok) {
                return new Envelope(true, JsonFields.stringValue(json, "job_id"), null);
            }
            return new Envelope(false, null, new ApiError(
                    JsonFields.optionalStringValue(json, "code"),
                    JsonFields.optionalStringValue(json, "message")));
        }
    }

    public record ApiError(String code, String message) {}

    public static final class InfraiException extends IOException {
        private final ApiError error;
        private final int statusCode;

        InfraiException(ApiError error, int statusCode) {
            super(error.code() + ": " + error.message());
            this.error = error;
            this.statusCode = statusCode;
        }

        public ApiError error() { return error; }
        public int statusCode() { return statusCode; }
    }

    private static final class JsonFields {
        static boolean booleanValue(String json, String name) throws IOException {
            int start = valueStart(json, name);
            if (json.startsWith("true", start)) return true;
            if (json.startsWith("false", start)) return false;
            throw new IOException("Expected boolean field " + name);
        }

        static String stringValue(String json, String name) throws IOException {
            String value = optionalStringValue(json, name);
            if (value == null) throw new IOException("Missing string field " + name);
            return value;
        }

        static String optionalStringValue(String json, String name) throws IOException {
            int key = json.indexOf("\"" + name + "\"");
            if (key < 0) return null;
            int start = valueStart(json, name);
            if (json.startsWith("null", start)) return null;
            if (json.charAt(start) != '\"') throw new IOException("Expected string field " + name);
            StringBuilder value = new StringBuilder();
            boolean escaped = false;
            for (int i = start + 1; i < json.length(); i++) {
                char current = json.charAt(i);
                if (escaped) {
                    value.append(current);
                    escaped = false;
                } else if (current == '\\') {
                    escaped = true;
                } else if (current == '\"') {
                    return value.toString();
                } else {
                    value.append(current);
                }
            }
            throw new IOException("Unterminated string field " + name);
        }

        private static int valueStart(String json, String name) throws IOException {
            int key = json.indexOf("\"" + name + "\"");
            int colon = key < 0 ? -1 : json.indexOf(':', key + name.length() + 2);
            if (colon < 0) throw new IOException("Missing field " + name);
            int start = colon + 1;
            while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
            return start;
        }
    }
}
