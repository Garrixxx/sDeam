package com.example.sdeam.entity;

import java.time.LocalDateTime;

/**
 * 游戏和 DLC 的所有权记录；捆绑包拆为组成商品入库。
 */
public class Library {

    /** 游戏库记录主键。 */
    private Integer libraryId;

    /** 关联 User，与 productId 建立联合唯一约束。 */
    private Integer userId;

    /** 关联 Product，与 userId 建立联合唯一约束；不记录捆绑包本身。 */
    private Integer productId;

    /** 来源订单明细，关联 OrderItem。 */
    private Integer orderItemId;

    /** 获得时间。 */
    private LocalDateTime acquiredAt;

    private Integer componentId;

    public Integer getComponentId() { return componentId; }
    public void setComponentId(Integer value) { this.componentId = value; }

    private Integer playtimeMinutes;

    public Integer getPlaytimeMinutes() { return playtimeMinutes; }
    public void setPlaytimeMinutes(Integer value) { this.playtimeMinutes = value; }

    public Library() {
    }

    public Integer getLibraryId() {
        return libraryId;
    }

    public void setLibraryId(Integer libraryId) {
        this.libraryId = libraryId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public Integer getOrderItemId() {
        return orderItemId;
    }

    public void setOrderItemId(Integer orderItemId) {
        this.orderItemId = orderItemId;
    }

    public LocalDateTime getAcquiredAt() {
        return acquiredAt;
    }

    public void setAcquiredAt(LocalDateTime acquiredAt) {
        this.acquiredAt = acquiredAt;
    }
}
