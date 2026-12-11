<script setup>
defineProps({ recommended: Boolean })
</script>
<template><span class="review-vote-icon" :class="{ negative: !recommended }" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M2 10h4v11H2zm6 11V10l7-8 1.4 1.4c.4.4.6 1 .4 1.6L15.5 10H21a2 2 0 0 1 2 2l-2.3 7.5A2 2 0 0 1 19 21Z" /></svg></span></template>
