<script setup>
defineProps({ text: { type: String, required: true } });
</script>

<template>
  <li class="item">
    <span class="label">{{ text }}</span>
    <small class="hint">open</small>
  </li>
</template>

<style scoped>
.item { padding: 4px 0; }
.hint { margin-left: 8px; opacity: 0.6; }
</style>
