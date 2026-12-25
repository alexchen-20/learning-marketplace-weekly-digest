package education.marketplace.service;

import education.marketplace.domain.BuyerUpdate;
import education.marketplace.domain.MarketplaceSnapshot;
import education.marketplace.domain.OrderHandoff;
import education.marketplace.domain.SellerAsset;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

public final class WeeklyDigestServiceTest {
    public static void main(String[] args) {
        Instant cutoff = Instant.parse("2026-08-31T00:00:00Z");
        MarketplaceSnapshot input = new MarketplaceSnapshot(
                cutoff,
                List.of(
                        new SellerAsset("Algebra Studio", "Published worksheet", true),
                        new SellerAsset("Algebra Studio", "Draft rubric", false)),
                List.of(
                        new BuyerUpdate("Ari", "Algebra Studio", "Finished lesson 3", cutoff),
                        new BuyerUpdate("Bo", "Algebra Studio", "Joined", cutoff.minus(1, ChronoUnit.SECONDS))),
                List.of(
                        new OrderHandoff("order-7", "Algebra Studio", "tutor-team", false),
                        new OrderHandoff("order-6", "Algebra Studio", "complete", true)));

        WeeklyDigestService.Digest digest = new WeeklyDigestService().prepare(input);
        check(digest.sellerAssets().size() == 1, "only published seller assets belong in the digest");
        check(digest.buyerUpdates().size() == 1, "only updates in the weekly window belong in the digest");
        check(digest.orderHandoffs().size() == 1, "only pending handoffs belong in the digest");
        check(digest.subject().contains("1 seller assets, 1 learner updates, 1 handoffs"), "subject reports the decisions");
        System.out.println("PASS: weekly digest includes 1 published asset, 1 recent update, and 1 pending handoff");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
