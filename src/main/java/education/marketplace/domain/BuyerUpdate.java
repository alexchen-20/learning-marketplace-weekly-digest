package education.marketplace.domain;

import java.time.Instant;

public record BuyerUpdate(String learner, String course, String progress, Instant updatedAt) {}
