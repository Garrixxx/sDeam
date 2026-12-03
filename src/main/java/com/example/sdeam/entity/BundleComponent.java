package com.example.sdeam.entity;

/**
 * 捆绑包组成。
 */
public class BundleComponent {

    /** 关联 Bundle.productId，与 componentProductId 组成联合主键。 */
    private Integer bundleProductId;

    /** 组成商品，关联 Product，仅允许游戏或 DLC；与 bundleProductId 组成联合主键。 */
    private Integer componentProductId;

    public BundleComponent() {
    }

    public Integer getBundleProductId() {
        return bundleProductId;
    }

    public void setBundleProductId(Integer bundleProductId) {
        this.bundleProductId = bundleProductId;
    }

    public Integer getComponentProductId() {
        return componentProductId;
    }

    public void setComponentProductId(Integer componentProductId) {
        this.componentProductId = componentProductId;
    }
}
