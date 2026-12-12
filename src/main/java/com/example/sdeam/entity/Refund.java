package com.example.sdeam.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款记录，记录原始成交明细上的游戏退款或礼物拒收。
 */
public class Refund {

    /** 退款记录主键。 */
    private Integer refundId;

    /** 关联 OrderItem。 */
    private Integer orderItemId;

    /** 退款金额。 */
    private BigDecimal amount;

    /** 退款原因。 */
    private String reason;

    /** 退款状态：PENDING、SUCCESS、REJECTED。 */
    private String status;

    /** 申请时间。 */
    private LocalDateTime createdAt;

    /** 处理时间，允许为空。 */
    private LocalDateTime processedAt;

    private Integer componentId;

    public Integer getComponentId() { return componentId; }
    public void setComponentId(Integer value) { this.componentId = value; }

    public Refund() {
    }

    public Integer getRefundId() {
        return refundId;
    }

    public void setRefundId(Integer refundId) {
        this.refundId = refundId;
    }

    public Integer getOrderItemId() {
        return orderItemId;
    }

    public void setOrderItemId(Integer orderItemId) {
        this.orderItemId = orderItemId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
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

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }
}
