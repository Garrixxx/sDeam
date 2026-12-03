package com.example.sdeam.entity;

import java.math.BigDecimal;

/**
 * 商品公共信息。
 */
public class Product {

    /** 商品主键。 */
    private Integer productId;

    /** 商品名称。 */
    private String name;

    /** 简短介绍。 */
    private String shortDescription;

    /** 详细介绍，使用 Markdown 文本。 */
    private String detailedDescription;

    /** 封面图片访问路径。 */
    private String coverUrl;

    /** 商品类型：GAME、DLC、BUNDLE。 */
    private String productType;

    /** 上架状态：ON_SALE、OFF_SALE。 */
    private String status;

    /** 优惠比例，范围 0～1；0.2 表示优惠 20%。 */
    private BigDecimal discountRate;

    public Product() {
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getShortDescription() {
        return shortDescription;
    }

    public void setShortDescription(String shortDescription) {
        this.shortDescription = shortDescription;
    }

    public String getDetailedDescription() {
        return detailedDescription;
    }

    public void setDetailedDescription(String detailedDescription) {
        this.detailedDescription = detailedDescription;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getProductType() {
        return productType;
    }

    public void setProductType(String productType) {
        this.productType = productType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getDiscountRate() {
        return discountRate;
    }

    public void setDiscountRate(BigDecimal discountRate) {
        this.discountRate = discountRate;
    }
}
