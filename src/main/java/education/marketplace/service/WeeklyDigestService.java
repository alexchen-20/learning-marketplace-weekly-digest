package education.marketplace.service;

import education.marketplace.domain.BuyerUpdate;
import education.marketplace.domain.MarketplaceSnapshot;
import education.marketplace.domain.OrderHandoff;
import education.marketplace.domain.SellerAsset;

import java.util.List;

public final class WeeklyDigestService {
    public Digest prepare(MarketplaceSnapshot snapshot) {
        List<SellerAsset> assets = snapshot.sellerAssets().stream()
                .filter(SellerAsset::published)
                .toList();
        List<BuyerUpdate> updates = snapshot.buyerUpdates().stream()
                .filter(update -> !update.updatedAt().isBefore(snapshot.since()))
                .toList();
        List<OrderHandoff> handoffs = snapshot.orderHandoffs().stream()
                .filter(handoff -> !handoff.complete())
                .toList();

        String subject = "Marketplace learning digest: " + assets.size()
                + " seller assets, " + updates.size() + " learner updates, "
                + handoffs.size() + " handoffs";
        return new Digest(subject, assets, updates, handoffs);
    }

    public record Digest(
            String subject,
            List<SellerAsset> sellerAssets,
            List<BuyerUpdate> buyerUpdates,
            List<OrderHandoff> orderHandoffs) {
        public String toJson() {
            return "{\"subject\":\"" + escape(subject) + "\","
                    + "\"sellerAssetCount\":" + sellerAssets.size() + ","
                    + "\"buyerUpdateCount\":" + buyerUpdates.size() + ","
                    + "\"pendingHandoffCount\":" + orderHandoffs.size() + "}";
        }

        private static String escape(String value) {
            return value.replace("\\", "\\\\").replace("\"", "\\\"");
        }
    }
}
