package com.example.sdeam.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 游戏详情。
 */
public class Game {

    /** 主键，同时关联 Product。 */
    private Integer productId;

    /** 基础价格。 */
    private BigDecimal basePrice;

    /** 发行日期。 */
    private LocalDate releaseDate;

    /** 开发商。 */
    private String developer;

    /** 发行商。 */
    private String publisher;

    /** 完整最低配置要求文本。 */
    private String minimumRequirements;

    /** 完整推荐配置要求文本。 */
    private String recommendedRequirements;

    public Game() {
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public void setReleaseDate(LocalDate releaseDate) {
        this.releaseDate = releaseDate;
    }

    public String getDeveloper() {
        return developer;
    }

    public void setDeveloper(String developer) {
        this.developer = developer;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public String getMinimumRequirements() {
        return minimumRequirements;
    }

    public void setMinimumRequirements(String minimumRequirements) {
        this.minimumRequirements = minimumRequirements;
    }

    public String getRecommendedRequirements() {
        return recommendedRequirements;
    }

    public void setRecommendedRequirements(String recommendedRequirements) {
        this.recommendedRequirements = recommendedRequirements;
    }
}
