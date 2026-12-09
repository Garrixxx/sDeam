package com.example.sdeam.entity;

import java.time.LocalDate;

/**
 * 人工安排的每日推荐商品。
 */
public class FeaturedProduct {

    /** 关联 Product.productId，与 featuredDate 组成联合主键。 */
    private Integer productId;

    /** 推荐展示日期，与 productId 组成联合主键。 */
    private LocalDate featuredDate;

    /** 当天展示顺序，从 1 开始；与 featuredDate 联合唯一。 */
    private Integer sortOrder;

    public FeaturedProduct() {
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public LocalDate getFeaturedDate() {
        return featuredDate;
    }

    public void setFeaturedDate(LocalDate featuredDate) {
        this.featuredDate = featuredDate;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
