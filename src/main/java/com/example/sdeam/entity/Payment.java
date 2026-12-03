package com.example.sdeam.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 整个订单的支付记录。
 */
public class Payment {

    /** 支付记录主键。 */
    private Integer paymentId;

    /** 关联 Order。 */
    private Integer orderId;

    /** 支付金额。 */
    private BigDecimal amount;

    /** 支付方式。 */
    private String paymentMethod;

    /** 支付状态：PENDING、SUCCESS、FAILED。 */
    private String status;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 支付完成时间，允许为空。 */
    private LocalDateTime paidAt;

    public Payment() {
    }

    public Integer getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Integer paymentId) {
        this.paymentId = paymentId;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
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

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }
}
