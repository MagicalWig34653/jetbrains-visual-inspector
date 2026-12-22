<script setup>
defineProps({ name: { type: String, required: true }, meaning: { type: String, required: true } });
</script>

<!-- Two root elements on purpose: still one instance in the inspector. -->
<template>
  <dt>{{ name }}</dt>
  <dd>{{ meaning }}</dd>
</template>
