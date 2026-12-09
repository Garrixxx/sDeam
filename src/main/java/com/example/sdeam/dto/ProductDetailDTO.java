package com.example.sdeam.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.ArrayList;

public class ProductDetailDTO {

    // 商品公共信息
    private Integer productId;
    private String name;
    private String productType;
    private String status;
    private String coverUrl;
    private String shortDescription;
    private String detailedDescription;

    // 价格信息
    private BigDecimal originalPrice;
    private BigDecimal discountRate;
    private BigDecimal finalPrice;

    // 评价统计
    private Long reviewCount = 0L;
    private Long recommendedCount = 0L;
    private BigDecimal positiveRate;

    // 三类商品的特有信息
    private GameDetailDTO game;
    private DlcDetailDTO dlc;
    private BundleDetailDTO bundle;

    // 包含该商品的捆绑包
    private List<ProductSearchItemDTO> relatedBundles = new ArrayList<>();

    public ProductDetailDTO() {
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

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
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

    public BigDecimal getOriginalPrice() {
        return originalPrice;
    }

    public void setOriginalPrice(BigDecimal originalPrice) {
        this.originalPrice = originalPrice;
    }

    public BigDecimal getDiscountRate() {
        return discountRate;
    }

    public void setDiscountRate(BigDecimal discountRate) {
        this.discountRate = discountRate;
    }

    public BigDecimal getFinalPrice() {
        return finalPrice;
    }

    public void setFinalPrice(BigDecimal finalPrice) {
        this.finalPrice = finalPrice;
    }

    public Long getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(Long reviewCount) {
        this.reviewCount = reviewCount;
    }

    public Long getRecommendedCount() {
        return recommendedCount;
    }

    public void setRecommendedCount(Long recommendedCount) {
        this.recommendedCount = recommendedCount;
    }

    public BigDecimal getPositiveRate() {
        return positiveRate;
    }

    public void setPositiveRate(BigDecimal positiveRate) {
        this.positiveRate = positiveRate;
    }

    public GameDetailDTO getGame() {
        return game;
    }

    public void setGame(GameDetailDTO game) {
        this.game = game;
    }

    public DlcDetailDTO getDlc() {
        return dlc;
    }

    public void setDlc(DlcDetailDTO dlc) {
        this.dlc = dlc;
    }

    public BundleDetailDTO getBundle() {
        return bundle;
    }

    public void setBundle(BundleDetailDTO bundle) {
        this.bundle = bundle;
    }

    public List<ProductSearchItemDTO> getRelatedBundles() {
        return relatedBundles;
    }

    public void setRelatedBundles(List<ProductSearchItemDTO> relatedBundles) {
        this.relatedBundles = relatedBundles;
    }
}