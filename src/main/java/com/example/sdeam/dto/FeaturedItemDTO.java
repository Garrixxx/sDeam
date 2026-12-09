package com.example.sdeam.dto;

import java.math.BigDecimal;

// 首页精选与推荐商品
public class FeaturedItemDTO extends ProductSearchItemDTO {

    private BigDecimal positiveRate;
    private Long reviewCount;

    public FeaturedItemDTO() {
    }

    public BigDecimal getPositiveRate() {
        return positiveRate;
    }

    public void setPositiveRate(BigDecimal positiveRate) {
        this.positiveRate = positiveRate;
    }

    public Long getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(Long reviewCount) {
        this.reviewCount = reviewCount;
    }
}