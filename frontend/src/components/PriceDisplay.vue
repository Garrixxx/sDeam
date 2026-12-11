<script setup>
import { money } from '../utils/catalog.js'
defineProps({ product: { type: Object, required: true } })
</script>
<template>
  <span class="price-display" :aria-label="`售价：${money(product.finalPrice)}`">
    <span v-if="product.discountRate > 0 && product.finalPrice != null" class="discount">-{{ Math.round(product.discountRate * 100) }}%</span>
    <span class="amounts"><del v-if="product.discountRate > 0 && product.originalPrice != null">{{ money(product.originalPrice) }}</del><span :class="{ sale: product.discountRate > 0 }">{{ money(product.finalPrice) }}</span></span>
  </span>
</template>
