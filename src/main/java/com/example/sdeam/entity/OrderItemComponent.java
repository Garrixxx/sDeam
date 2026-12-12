package com.example.sdeam.entity;

import java.math.BigDecimal;

/** 一项基础商品的历史成交快照。 */
public record OrderItemComponent(Integer componentId, Integer orderItemId, Integer productId,
                                 BigDecimal originalPrice, BigDecimal discountRate, BigDecimal finalPrice) {}
