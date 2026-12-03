package com.example.sdeam.entity;

/**
 * 购物车商品。
 */
public class CartItem {

    /** 购物车明细主键。 */
    private Integer cartItemId;

    /** 关联 Cart。 */
    private Integer cartId;

    /** 关联 Product。 */
    private Integer productId;

    /** 购买方式：SELF、GIFT。 */
    private String purchaseType;

    /** 礼物接收者，关联 User，允许为空。 */
    private Integer recipientId;

    public CartItem() {
    }

    public Integer getCartItemId() {
        return cartItemId;
    }

    public void setCartItemId(Integer cartItemId) {
        this.cartItemId = cartItemId;
    }

    public Integer getCartId() {
        return cartId;
    }

    public void setCartId(Integer cartId) {
        this.cartId = cartId;
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public String getPurchaseType() {
        return purchaseType;
    }

    public void setPurchaseType(String purchaseType) {
        this.purchaseType = purchaseType;
    }

    public Integer getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(Integer recipientId) {
        this.recipientId = recipientId;
    }
}
