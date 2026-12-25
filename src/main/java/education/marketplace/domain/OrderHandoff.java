package education.marketplace.domain;

public record OrderHandoff(String orderId, String course, String nextOwner, boolean complete) {}
