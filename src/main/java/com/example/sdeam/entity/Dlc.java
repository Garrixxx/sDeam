package com.example.sdeam.entity;

import java.math.BigDecimal;

/**
 * 游戏附加内容。
 */
public class Dlc {

    /** 主键，同时关联 Product。 */
    private Integer productId;

    /** 所属游戏，关联 Game.productId。 */
    private Integer gameProductId;

    /** 基础价格。 */
    private BigDecimal basePrice;

    public Dlc() {
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public Integer getGameProductId() {
        return gameProductId;
    }

    public void setGameProductId(Integer gameProductId) {
        this.gameProductId = gameProductId;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }
}
