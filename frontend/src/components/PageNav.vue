<script setup>
defineProps({ page: { type: Number, default: 1 }, totalPages: { type: Number, default: 0 }, busy: Boolean })
defineEmits(['change'])
</script>
<template><nav v-if="totalPages > 1" class="pagination" aria-label="分页"><button :disabled="busy || page <= 1" @click="$emit('change', page - 1)">上一页</button><span>第 {{ page }} / {{ totalPages }} 页</span><button :disabled="busy || page >= totalPages" @click="$emit('change', page + 1)">下一页</button></nav></template>
