package com.example.sdeam.entity;

import java.time.LocalDateTime;

/**
 * 礼物记录，赠送者、接收者及商品通过订单明细和订单获取。
 */
public class Gift {

    /** 礼物主键。 */
    private Integer giftId;

    /** 关联 OrderItem，唯一。 */
    private Integer orderItemId;

    /** 礼物状态：PENDING、ACCEPTED、DECLINED。 */
    private String status;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 回应时间，允许为空。 */
    private LocalDateTime respondedAt;

    public Gift() {
    }

    public Integer getGiftId() {
        return giftId;
    }

    public void setGiftId(Integer giftId) {
        this.giftId = giftId;
    }

    public Integer getOrderItemId() {
        return orderItemId;
    }

    public void setOrderItemId(Integer orderItemId) {
        this.orderItemId = orderItemId;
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

    public LocalDateTime getRespondedAt() {
        return respondedAt;
    }

    public void setRespondedAt(LocalDateTime respondedAt) {
        this.respondedAt = respondedAt;
    }
}
