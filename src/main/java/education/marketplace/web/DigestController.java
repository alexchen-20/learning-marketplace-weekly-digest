package education.marketplace.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import education.marketplace.domain.BuyerUpdate;
import education.marketplace.domain.MarketplaceSnapshot;
import education.marketplace.domain.OrderHandoff;
import education.marketplace.domain.SellerAsset;
import education.marketplace.service.WeeklyDigestService;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

public final class DigestController {
    private final WeeklyDigestService service;

    public DigestController(WeeklyDigestService service) {
        this.service = service;
    }

    public HttpServer listen(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/digests/weekly", this::weeklyDigest);
        server.start();
        return server;
    }

    private void weeklyDigest(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("POST")) {
            respond(exchange, 405, "{\"error\":\"method must be POST\"}");
            return;
        }
        respond(exchange, 200, service.prepare(sampleSnapshot()).toJson());
    }

    public static MarketplaceSnapshot sampleSnapshot() {
        Instant now = Instant.parse("2026-09-06T09:00:00Z");
        return new MarketplaceSnapshot(
                now.minus(7, ChronoUnit.DAYS),
                List.of(
                        new SellerAsset("Java Foundations", "Records exercise", true),
                        new SellerAsset("Java Foundations", "Preview quiz", false)),
                List.of(
                        new BuyerUpdate("Mina", "Java Foundations", "Completed module 4", now.minus(2, ChronoUnit.DAYS)),
                        new BuyerUpdate("Leo", "Java Foundations", "Joined course", now.minus(9, ChronoUnit.DAYS))),
                List.of(
                        new OrderHandoff("order-1042", "Java Foundations", "course-operations", false),
                        new OrderHandoff("order-1038", "Design for Teachers", "fulfilled", true)));
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
