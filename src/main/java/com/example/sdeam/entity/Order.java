package com.example.sdeam.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单当前信息。
 */
public class Order {

    /** 订单主键。 */
    private Integer orderId;

    /** 下单用户，关联 User。 */
    private Integer userId;

    /** 原始订单总金额，不随退款改变。 */
    private BigDecimal totalAmount;

    /** 当前状态：PENDING_PAYMENT、PAID、CANCELLED、PARTIALLY_REFUNDED、REFUNDED。 */
    private String status;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;

    private String requestKey;

    public String getRequestKey() { return requestKey; }
    public void setRequestKey(String value) { this.requestKey = value; }

    public Order() {
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
