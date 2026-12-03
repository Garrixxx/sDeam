package com.example.sdeam.entity;

import java.math.BigDecimal;

/**
 * 订单内一件商品的交易快照。
 */
public class OrderItem {

    /** 订单明细主键。 */
    private Integer orderItemId;

    /** 关联 Order。 */
    private Integer orderId;

    /** 关联 Product。 */
    private Integer productId;

    /** 购买时的原价。 */
    private BigDecimal originalPrice;

    /** 购买时的优惠比例，0.2 表示优惠 20%。 */
    private BigDecimal discountRate;

    /** 实际成交价格。 */
    private BigDecimal finalPrice;

    /** 购买方式：SELF、GIFT。 */
    private String purchaseType;

    /** 礼物接收者，关联 User，允许为空。 */
    private Integer recipientId;

    public OrderItem() {
    }

    public Integer getOrderItemId() {
        return orderItemId;
    }

    public void setOrderItemId(Integer orderItemId) {
        this.orderItemId = orderItemId;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public BigDecimal getOriginalPrice() {
        return originalPrice;
    }

    public void setOriginalPrice(BigDecimal originalPrice) {
        this.originalPrice = originalPrice;
    }

    public BigDecimal getDiscountRate() {
        return discountRate;
    }

    public void setDiscountRate(BigDecimal discountRate) {
        this.discountRate = discountRate;
    }

    public BigDecimal getFinalPrice() {
        return finalPrice;
    }

    public void setFinalPrice(BigDecimal finalPrice) {
        this.finalPrice = finalPrice;
    }

    public String getPurchaseType() {
        return purchaseType;
    }

    public void setPurchaseType(String purchaseType) {
        this.purchaseType = purchaseType;
    }

    public Integer getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(Integer recipientId) {
        this.recipientId = recipientId;
    }
}
