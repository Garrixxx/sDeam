package com.example.sdeam.entity;

/**
 * 用户购物车。
 */
public class Cart {

    /** 购物车主键。 */
    private Integer cartId;

    /** 关联 User，唯一；每个用户一个购物车。 */
    private Integer userId;

    public Cart() {
    }

    public Integer getCartId() {
        return cartId;
    }

    public void setCartId(Integer cartId) {
        this.cartId = cartId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }
}
