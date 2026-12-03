package com.example.sdeam.entity;

/**
 * 捆绑包，固定组成且不嵌套捆绑包；价格按组成商品及自身折扣计算。
 */
public class Bundle {

    /** 主键，同时关联 Product。 */
    private Integer productId;

    public Bundle() {
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }
}
