package com.example.sdeam.entity;

import java.time.LocalDateTime;

/**
 * 商品评测，适用于游戏、DLC 和捆绑包。
 */
public class Review {

    /** 评测主键。 */
    private Integer reviewId;

    /** 评测用户，关联 User，与 productId 建立联合唯一约束。 */
    private Integer userId;

    /** 被评测商品，关联 Product，与 userId 建立联合唯一约束。 */
    private Integer productId;

    /** 是否推荐：true 推荐，false 不推荐。 */
    private Boolean recommended;

    /** 评测正文。 */
    private String content;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;

    public Review() {
    }

    public Integer getReviewId() {
        return reviewId;
    }

    public void setReviewId(Integer reviewId) {
        this.reviewId = reviewId;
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

    public Boolean getRecommended() {
        return recommended;
    }

    public void setRecommended(Boolean recommended) {
        this.recommended = recommended;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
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
