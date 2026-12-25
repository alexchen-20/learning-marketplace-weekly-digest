package education.marketplace.domain;

import java.time.Instant;
import java.util.List;

public record MarketplaceSnapshot(
        Instant since,
        List<SellerAsset> sellerAssets,
        List<BuyerUpdate> buyerUpdates,
        List<OrderHandoff> orderHandoffs) {}
