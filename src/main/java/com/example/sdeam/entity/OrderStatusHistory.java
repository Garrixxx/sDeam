package com.example.sdeam.entity;

import java.time.LocalDateTime;

/**
 * 订单每次状态变化的历史记录。
 */
public class OrderStatusHistory {

    /** 历史记录主键。 */
    private Integer historyId;

    /** 关联 Order。 */
    private Integer orderId;

    /** 变化后的状态，取值与 Order.status 相同。 */
    private String status;

    /** 状态变化时间。 */
    private LocalDateTime changedAt;

    public OrderStatusHistory() {
    }

    public Integer getHistoryId() {
        return historyId;
    }

    public void setHistoryId(Integer historyId) {
        this.historyId = historyId;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }
}
