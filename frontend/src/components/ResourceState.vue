<script setup>
defineProps({ loading: Boolean, error: String, empty: Boolean, emptyText: { type: String, default: '暂无商品' } })
defineEmits(['retry'])
</script>
<template>
  <div v-if="loading" class="resource-state skeleton" role="status" aria-busy="true">正在加载商店…</div>
  <div v-else-if="error" class="resource-state" role="alert"><p class="error">{{ error }}</p><button type="button" @click="$emit('retry')">重新加载</button></div>
  <div v-else-if="empty" class="resource-state"><p>{{ emptyText }}</p><slot name="empty" /></div>
  <slot v-else />
</template>
