<script setup>
import { ref, watch } from 'vue'
const props = defineProps({ src: String, name: String })
const failed = ref(false)
watch(() => props.src, () => { failed.value = false })
</script>
<template>
  <span class="product-image"><img v-if="src && !failed" :src="src" :alt="name || ''" loading="lazy" @error="failed = true"><span v-else class="image-fallback">{{ name || '暂无图片' }}</span></span>
</template>
