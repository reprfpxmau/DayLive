<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { formatNumber } from '../lib/format'

const props = defineProps({
  index: { type: String, default: '' },
  label: { type: String, required: true },
  value: { type: Number, default: 0 },
  delta: { type: Number, default: null },
  note: { type: String, default: '' },
  suffix: { type: String, default: '' }
})

const shown = ref(0)
let raf = 0

function animate(to) {
  const from = shown.value
  const start = performance.now()
  const duration = 900
  cancelAnimationFrame(raf)
  const tick = (now) => {
    const p = Math.min(1, (now - start) / duration)
    const eased = 1 - Math.pow(1 - p, 3)
    shown.value = Math.round(from + (to - from) * eased)
    if (p < 1) raf = requestAnimationFrame(tick)
  }
  raf = requestAnimationFrame(tick)
}

onMounted(() => animate(props.value))
watch(() => props.value, (v) => animate(v))

const deltaTone = computed(() => (props.delta === null ? '' : props.delta >= 0 ? 'up' : 'down'))
const deltaText = computed(() => {
  if (props.delta === null || props.delta === undefined) return ''
  return `${props.delta >= 0 ? '+' : ''}${props.delta.toFixed(1)}%`
})
</script>

<template>
  <div class="stat">
    <p class="stat-index">{{ index }}</p>
    <p class="eyebrow">{{ label }}</p>
    <div class="stat-value">
      <span class="numeral">{{ formatNumber(shown) }}</span>
      <span v-if="suffix" class="stat-suffix">{{ suffix }}</span>
    </div>
    <div class="stat-foot">
      <span v-if="deltaText" class="stat-delta" :data-tone="deltaTone">
        <span aria-hidden="true">{{ delta >= 0 ? '▲' : '▼' }}</span>
        {{ deltaText }}
        <span class="stat-compare">环比</span>
      </span>
      <span v-if="note" class="stat-note">{{ note }}</span>
    </div>
  </div>
</template>

<style scoped>
.stat {
  position: relative;
  padding: 22px 24px 20px;
}

.stat-index {
  position: absolute;
  top: 16px;
  right: 18px;
  font-family: var(--font-mono);
  font-size: 9.5px;
  letter-spacing: 0.12em;
  color: var(--faint);
}

.stat-value {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-top: 12px;
}

.stat-value .numeral {
  font-size: clamp(30px, 2.9vw, 40px);
  line-height: 1;
}

.stat-suffix {
  font-family: var(--font-mono);
  font-size: 10.5px;
  color: var(--muted);
}

.stat-foot {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 12px;
  min-height: 16px;
}

.stat-delta {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-family: var(--font-mono);
  font-size: 10.5px;
  color: var(--olive);
  letter-spacing: 0.02em;
}

.stat-delta[data-tone='down'] {
  color: var(--vermilion);
}

.stat-compare {
  color: var(--faint);
  margin-left: 2px;
}

.stat-note {
  font-size: 11.5px;
  color: var(--muted);
}
</style>
