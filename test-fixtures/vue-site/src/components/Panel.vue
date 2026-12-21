<script setup>
defineProps({ title: { type: String, required: true } });
</script>

<template>
  <section class="panel">
    <h1 class="panel-title">{{ title }}</h1>
    <slot />
  </section>
</template>

<style scoped>
.panel { border: 1px solid #8886; border-radius: 10px; padding: 16px 20px; }
.panel-title { margin: 0 0 8px; }
</style>
