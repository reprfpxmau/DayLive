<script setup>
import { computed } from 'vue'

const props = defineProps({
  name: { type: String, required: true },
  size: { type: Number, default: 16 }
})

const icons = {
  overview: ['M3 12h4l2.4-6 4.2 12 2.4-6h4'],
  shield: ['M12 3l7 2.6v5.6c0 4.2-2.9 7.4-7 9-4.1-1.6-7-4.8-7-9V5.6z', 'M9 12l2.2 2.2L15.4 10'],
  users: ['M8.2 11a2.8 2.8 0 1 0 0-5.6 2.8 2.8 0 0 0 0 5.6z', 'M2.8 19c0-3.1 2.4-5 5.4-5s5.4 1.9 5.4 5', 'M15.4 6.2a2.4 2.4 0 0 1 0 4.7', 'M16.6 14.4c2.6.4 4.6 2.1 4.6 4.6'],
  sliders: ['M4 6h9', 'M17 6h3', 'M4 12h3', 'M11 12h9', 'M4 18h9', 'M17 18h3', 'M13 4v4', 'M7 10v4', 'M13 16v4'],
  scroll: ['M6 3h9.5L19 6.5V21H6z', 'M9 9h6', 'M9 13h6', 'M9 17h4'],
  logout: ['M10 4H5v16h5', 'M14 8l4 4-4 4', 'M9 12h9'],
  search: ['M10.5 17a6.5 6.5 0 1 0 0-13 6.5 6.5 0 0 0 0 13z', 'M15.4 15.4L20 20'],
  arrow: ['M4 12h15', 'M13 6l6 6-6 6'],
  close: ['M5 5l14 14', 'M19 5L5 19'],
  download: ['M12 4v10', 'M8 10l4 4 4-4', 'M5 18h14'],
  check: ['M4 12l5 5L20 6'],
  alert: ['M12 3v10', 'M12 17.2v.2', 'M12 3l9 16H3z'],
  chevronLeft: ['M14 5L7 12l7 7'],
  chevronRight: ['M10 5l7 7-7 7'],
  filter: ['M3 5h18', 'M7 12h10', 'M10 19h4'],
  refresh: ['M20 6v5h-5', 'M4 18v-5h5', 'M6.2 9a7.2 7.2 0 0 1 11.6-2.4L20 11', 'M4 13l2.2 4.4A7.2 7.2 0 0 0 18 15'],
  stack: ['M4 7h16', 'M4 12h16', 'M4 17h10'],
  clock: ['M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z', 'M12 7v5l3 2'],
  pulse: ['M3 12h4l2-5 4 10 2-5h6']
}

const paths = computed(() => icons[props.name] || icons.overview)
</script>

<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="1.4"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <path v-for="(d, i) in paths" :key="i" :d="d" />
  </svg>
</template>
