package com.example.sdeam.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class Trade {
    public record Cart(List<Line> items, BigDecimal totalAmount, String snapshot, Integer pendingOrderId) {}
    public record Selection(Integer productId, String purchaseType, Integer recipientId) {}
    public record Confirmation(String snapshot, String requestKey, String paymentMethod) {}

    public static class Line {
        public Integer cartItemId;
        public Integer orderItemId;
        public Integer productId;
        public String name;
        public String productType;
        public String status;
        public String coverUrl;
        public String purchaseType;
        public Integer recipientId;
        public String recipientName;
        public String recipientNickname;
        public BigDecimal discountRate;
        public BigDecimal originalPrice;
        public BigDecimal finalPrice;
        public boolean owned;
        public String problem;
        public List<com.example.sdeam.entity.Refund> refunds = List.of();
        public List<Part> components = List.of();
    }

    public static class Part {
        public Integer componentId;
        public Integer productId;
        public String name;
        public String status;
        public BigDecimal originalPrice;
        public BigDecimal discountRate;
        public BigDecimal finalPrice;
        public BigDecimal refundedAmount;
    }

    public static class Receipt {
        public Integer orderId;
        public Integer userId;
        public String status;
        public BigDecimal totalAmount;
        public String paymentMethod;
        public LocalDateTime createdAt;
        public LocalDateTime expiresAt;
        public Long remainingSeconds;
        public List<Line> items = List.of();
    }

    public static class Holding {
        public Integer libraryId;
        public Integer productId;
        public String name;
        public String coverUrl;
        public String productType;
        public String purchaseType;
        public LocalDateTime acquiredAt;
        public Integer playtimeMinutes;
        public Integer componentId;
        public BigDecimal finalPrice;
        public String refundProblem;
    }

    public static class Present {
        public Integer giftId;
        public Integer orderItemId;
        public Integer recipientId;
        public Integer senderId;
        public String senderName;
        public String senderNickname;
        public String recipientName;
        public String recipientNickname;
        public String name;
        public String status;
        public BigDecimal finalPrice;
    }
}
