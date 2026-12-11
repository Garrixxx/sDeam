package com.example.sdeam.dto;

import java.time.LocalDateTime;
import java.util.List;

public class ReviewRequest {
    private Integer productId;
    private Boolean recommended;
    private String content;
    public Integer getProductId() { return productId; }
    public void setProductId(Integer productId) { this.productId = productId; }
    public Boolean getRecommended() { return recommended; }
    public void setRecommended(Boolean recommended) { this.recommended = recommended; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
