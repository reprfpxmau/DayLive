<script setup>
defineProps({
  text: { type: String, required: true },
  tone: { type: String, default: 'ink' },
  dot: { type: Boolean, default: true }
})
</script>

<template>
  <span class="pill" :data-tone="tone">
    <span v-if="dot" class="pill-dot" aria-hidden="true"></span>
    {{ text }}
  </span>
</template>
