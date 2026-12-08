<script setup>
import ProductImage from './ProductImage.vue'
import PriceDisplay from './PriceDisplay.vue'
import { typeNames, reviewText } from '../utils/catalog.js'
defineProps({ products: { type: Array, default: () => [] } })
</script>
<template>
  <div class="product-list">
    <RouterLink v-for="product in products" :key="product.productId" :to="`/products/${product.productId}`" class="product-row">
      <ProductImage :src="product.coverImage" :name="product.name" />
      <span class="row-info"><span class="product-name" :title="product.name">{{ product.name }}</span><small>{{ typeNames[product.type] }}<template v-if="product.releaseDate"> · {{ product.releaseDate }}</template></small></span>
      <small class="review-summary">{{ reviewText(product) }}</small>
      <span v-if="product.status === 'OFF_SALE'" class="unavailable">已下架</span><PriceDisplay v-else :product="product" />
    </RouterLink>
  </div>
</template>
