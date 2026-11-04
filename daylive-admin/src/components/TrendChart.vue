<script setup>
import { computed, ref, watch } from 'vue'
import { formatCompact, formatNumber } from '../lib/format'

const props = defineProps({
  series: { type: Array, default: () => [] }
})

const W = 920
const H = 320
const PAD = { t: 28, r: 58, b: 42, l: 60 }

const wrap = ref(null)
const hover = ref(-1)

const xs = computed(() => {
  const n = props.series.length
  if (n < 2) return []
  const span = W - PAD.l - PAD.r
  return props.series.map((_, i) => PAD.l + (i * span) / (n - 1))
})

function domainOf(key, step) {
  const vals = props.series.map((d) => d[key])
  const min = Math.floor(Math.min(...vals) / step) * step
  const max = Math.ceil(Math.max(...vals) / step) * step
  return { min, max: max === min ? min + step : max }
}

const dauDomain = computed(() => domainOf('dau', 200))
const diaryDomain = computed(() => domainOf('diaries', 100))

function yOf(value, domain) {
  const plot = H - PAD.t - PAD.b
  const ratio = (value - domain.min) / (domain.max - domain.min || 1)
  return PAD.t + (1 - ratio) * plot
}

const dauYs = computed(() => props.series.map((d) => yOf(d.dau, dauDomain.value)))
const diaryYs = computed(() => props.series.map((d) => yOf(d.diaries, diaryDomain.value)))

const dauPath = computed(() =>
  xs.value.map((x, i) => `${i === 0 ? 'M' : 'L'}${x.toFixed(1)},${dauYs.value[i].toFixed(1)}`).join(' ')
)

const dauArea = computed(() => {
  if (!xs.value.length) return ''
  const bottom = H - PAD.b
  return `M${xs.value[0]},${bottom} L${dauPath.value.slice(1)} L${xs.value[xs.value.length - 1]},${bottom} Z`
})

const diaryPath = computed(() =>
  xs.value.map((x, i) => `${i === 0 ? 'M' : 'L'}${x.toFixed(1)},${diaryYs.value[i].toFixed(1)}`).join(' ')
)

const gridLines = computed(() => {
  const plot = H - PAD.t - PAD.b
  return [0, 1, 2, 3, 4].map((i) => PAD.t + (plot * i) / 4)
})

const leftTicks = computed(() => {
  const { min, max } = dauDomain.value
  return [0, 1, 2, 3, 4].map((i) => Math.round(max - ((max - min) / 4) * i))
})

const rightTicks = computed(() => {
  const { min, max } = diaryDomain.value
  return [0, 1, 2, 3, 4].map((i) => Math.round(max - ((max - min) / 4) * i))
})

const xTicks = computed(() => {
  const n = props.series.length
  if (n < 2) return []
  const count = n <= 8 ? n : 7
  const step = (n - 1) / (count - 1)
  return new Array(count).fill(0).map((_, i) => Math.round(i * step))
})

const hoverData = computed(() => (hover.value >= 0 ? props.series[hover.value] : null))

const tipStyle = computed(() => {
  if (hover.value < 0) return {}
  const x = xs.value[hover.value]
  const y = Math.min(dauYs.value[hover.value], diaryYs.value[hover.value])
  return {
    left: `${(x / W) * 100}%`,
    top: `${(y / H) * 100}%`
  }
})

function onMove(e) {
  if (!wrap.value || props.series.length < 2) return
  const rect = wrap.value.getBoundingClientRect()
  const px = ((e.clientX - rect.left) / rect.width) * W
  let nearest = 0
  let best = Infinity
  xs.value.forEach((x, i) => {
    const d = Math.abs(x - px)
    if (d < best) {
      best = d
      nearest = i
    }
  })
  hover.value = nearest
}

function onLeave() {
  hover.value = -1
}

watch(() => props.series, () => (hover.value = -1))
</script>

<template>
  <div class="chart-block">
    <div class="chart-legend">
      <span class="lg"><i class="lg-line lg-red"></i>日活跃用户 DAU</span>
      <span class="lg"><i class="lg-line lg-olive"></i>日记生成量</span>
      <span class="lg-hint">悬停查看当日明细</span>
    </div>

    <div ref="wrap" class="chart-wrap" @pointermove="onMove" @pointerleave="onLeave">
      <svg
        v-if="series.length"
        class="chart"
        :viewBox="`0 0 ${W} ${H}`"
        role="img"
        aria-label="日活跃用户与日记生成量趋势图"
      >
        <defs>
          <linearGradient id="dauFill" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="#c04a2c" stop-opacity="0.14" />
            <stop offset="100%" stop-color="#c04a2c" stop-opacity="0" />
          </linearGradient>
        </defs>

        <g class="grid">
          <line
            v-for="(y, i) in gridLines"
            :key="i"
            :x1="PAD.l"
            :x2="W - PAD.r"
            :y1="y"
            :y2="y"
          />
        </g>

        <g class="axis-left">
          <text v-for="(t, i) in leftTicks" :key="i" :x="PAD.l - 12" :y="gridLines[i] + 4" text-anchor="end">
            {{ formatCompact(t) }}
          </text>
        </g>
        <g class="axis-right">
          <text v-for="(t, i) in rightTicks" :key="i" :x="W - PAD.r + 12" :y="gridLines[i] + 4" text-anchor="start">
            {{ formatCompact(t) }}
          </text>
        </g>

        <path :d="dauArea" fill="url(#dauFill)" />
        <path class="line-diary" :d="diaryPath" />
        <path class="line-dau" :d="dauPath" />

        <g class="x-axis">
          <text v-for="i in xTicks" :key="i" :x="xs[i]" :y="H - 16" text-anchor="middle">
            {{ series[i]?.label }}
          </text>
        </g>

        <g v-if="hover >= 0" class="hover-layer">
          <line :x1="xs[hover]" :x2="xs[hover]" :y1="PAD.t" :y2="H - PAD.b" class="hover-rule" />
          <circle :cx="xs[hover]" :cy="dauYs[hover]" r="4" class="dot-dau" />
          <circle :cx="xs[hover]" :cy="diaryYs[hover]" r="3.4" class="dot-diary" />
        </g>

        <circle
          v-if="series.length"
          :cx="xs[xs.length - 1]"
          :cy="dauYs[dauYs.length - 1]"
          r="5"
          class="dot-last"
        />
      </svg>

      <div v-else class="chart-empty">暂无趋势数据</div>

      <div v-if="hoverData" class="chart-tip" :style="tipStyle">
        <p class="tip-date mono">{{ hoverData.date }}</p>
        <p class="tip-row"><span class="tip-key red">DAU</span><span class="tip-val mono">{{ formatNumber(hoverData.dau) }}</span></p>
        <p class="tip-row"><span class="tip-key olive">日记</span><span class="tip-val mono">{{ formatNumber(hoverData.diaries) }}</span></p>
        <p class="tip-row tip-sub"><span class="tip-key">AI 调用</span><span class="tip-val mono">{{ formatNumber(hoverData.aiCalls) }}</span></p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.chart-block {
  padding: 22px 24px 12px;
}

.chart-legend {
  display: flex;
  align-items: center;
  gap: 22px;
  padding-bottom: 8px;
}

.lg {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 11.5px;
  color: var(--ink-soft);
}

.lg-line {
  width: 18px;
  height: 2px;
  display: inline-block;
}
.lg-red {
  background: var(--vermilion);
}
.lg-olive {
  background: var(--olive);
}

.lg-hint {
  margin-left: auto;
  font-family: var(--font-mono);
  font-size: 9.5px;
  letter-spacing: 0.06em;
  color: var(--faint);
}

.chart-wrap {
  position: relative;
  width: 100%;
}

.chart {
  display: block;
  width: 100%;
  height: auto;
  touch-action: pan-y;
}

.grid line {
  stroke: rgba(25, 23, 19, 0.11);
  stroke-width: 1;
}

.grid line:first-child {
  stroke: rgba(25, 23, 19, 0.26);
}

.axis-left text,
.axis-right text,
.x-axis text {
  font-family: var(--font-mono);
  font-size: 9.5px;
  fill: var(--muted);
  letter-spacing: 0.02em;
}

.axis-right text {
  fill: var(--olive);
  opacity: 0.8;
}

.line-dau {
  fill: none;
  stroke: var(--vermilion);
  stroke-width: 2.1;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.line-diary {
  fill: none;
  stroke: var(--olive);
  stroke-width: 1.2;
  stroke-dasharray: 5 4;
  opacity: 0.85;
}

.dot-last {
  fill: var(--vermilion);
  stroke: var(--card);
  stroke-width: 2;
}

.hover-rule {
  stroke: rgba(25, 23, 19, 0.35);
  stroke-width: 1;
  stroke-dasharray: 2 3;
}

.dot-dau {
  fill: var(--vermilion);
  stroke: var(--card);
  stroke-width: 1.6;
}

.dot-diary {
  fill: var(--olive);
  stroke: var(--card);
  stroke-width: 1.2;
}

.chart-empty {
  height: 240px;
  display: grid;
  place-items: center;
  color: var(--muted);
  font-size: 12px;
}

.chart-tip {
  position: absolute;
  transform: translate(-50%, calc(-100% - 14px));
  background: var(--ink);
  color: #f4ede0;
  padding: 10px 12px;
  min-width: 152px;
  border-radius: 2px;
  pointer-events: none;
  box-shadow: 0 16px 30px -18px rgba(0, 0, 0, 0.7);
  z-index: 2;
}

.chart-tip::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: -5px;
  width: 8px;
  height: 8px;
  background: var(--ink);
  transform: translateX(-50%) rotate(45deg);
}

.tip-date {
  font-size: 10px;
  letter-spacing: 0.06em;
  color: rgba(244, 237, 224, 0.6);
  padding-bottom: 6px;
  margin-bottom: 6px;
  border-bottom: 1px solid rgba(244, 237, 224, 0.18);
}

.tip-row {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  font-size: 11px;
  line-height: 1.9;
}

.tip-key {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.tip-key::before {
  content: '';
  width: 6px;
  height: 1px;
  background: rgba(244, 237, 224, 0.55);
}

.tip-key.red::before {
  background: #e9825f;
}
.tip-key.olive::before {
  background: #a9b892;
}

.tip-val {
  color: #fbf5ea;
}

.tip-sub {
  margin-top: 3px;
  padding-top: 4px;
  border-top: 1px solid rgba(244, 237, 224, 0.12);
  color: rgba(244, 237, 224, 0.62);
}

.tip-sub .tip-key::before {
  opacity: 0.3;
}

@media (max-width: 820px) {
  .chart-block {
    padding: 18px 16px 8px;
  }

  .chart-legend {
    flex-wrap: wrap;
    gap: 10px 18px;
  }

  .lg-hint {
    display: none;
  }

  .chart-tip {
    min-width: 132px;
    padding: 8px 10px;
  }
}
</style>
