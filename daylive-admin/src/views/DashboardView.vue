<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { api } from '../api/admin'
import { session } from '../api/client'
import { pushToast } from '../composables/toast'
import StatCard from '../components/StatCard.vue'
import TrendChart from '../components/TrendChart.vue'
import StatusPill from '../components/StatusPill.vue'
import Icon from '../components/Icon.vue'
import { actionTone } from '../lib/labels'
import { formatCompact, formatCurrency, formatNumber, timeOnly } from '../lib/format'

const role = session.read()?.role || 'viewer'
const canReview = role === 'admin' || role === 'auditor'

const range = ref('7d')
const stats = ref(null)
const pendingTasks = ref([])
const recentLogs = ref([])
const loading = ref(true)

const currency = (n) => formatCurrency(n)

const monthCost = computed(() => stats.value?.aiCallStats?.monthCost ?? 0)
const monthlyModels = computed(() => stats.value?.aiCallStats?.byModel ?? [])
const kafkaTopics = computed(() => stats.value?.kafkaLag?.topics ?? [])
const maxLag = computed(() => Math.max(1, ...kafkaTopics.value.map((t) => t.lag)))
const rangeFacts = computed(() => {
  const series = stats.value?.series || []
  if (!series.length) return []
  const peak = Math.max(...series.map((d) => d.dau))
  const avgDiary = Math.round(series.reduce((sum, d) => sum + d.diaries, 0) / series.length)
  const avgAi = Math.round(series.reduce((sum, d) => sum + d.aiCalls, 0) / series.length)
  return [
    { label: '区间峰值 DAU', value: formatNumber(peak) },
    { label: '日均日记', value: `${formatNumber(avgDiary)} 篇` },
    { label: '日均 AI 调用', value: `${formatNumber(avgAi)} 次` }
  ]
})
const latestDate = computed(() => {
  const s = stats.value?.series || []
  return s.length ? s[s.length - 1].date : '—'
})

async function load() {
  loading.value = true
  try {
    const [s, t, l] = await Promise.all([
      api.stats({ dateRange: range.value }),
      api.tasks({ status: 0, pageSize: 4 }),
      api.logs({ pageSize: 6 })
    ])
    stats.value = s
    pendingTasks.value = t.list
    recentLogs.value = l.list
  } catch (e) {
    pushToast('数据加载失败', 'red', e.message)
  } finally {
    loading.value = false
  }
}

onMounted(load)
watch(range, load)
</script>

<template>
  <div class="page">
    <header class="page-head reveal">
      <div>
        <p class="eyebrow">OPERATIONS / 01</p>
        <h1 class="page-title">运营总览</h1>
        <p class="page-sub">一页看清今天的用户、内容与系统节奏。数据来自业务库与 Kafka 指标，按日切（04:00）汇总。</p>
      </div>
      <div class="head-tools">
        <div class="seg" role="tablist" aria-label="统计范围">
          <button :class="{ on: range === '7d' }" role="tab" @click="range = '7d'">近 7 日</button>
          <button :class="{ on: range === '30d' }" role="tab" @click="range = '30d'">近 14 日</button>
        </div>
        <button class="btn btn-sm refresh" type="button" :disabled="loading" @click="load">
          <Icon name="refresh" :size="13" />
          刷新
        </button>
      </div>
    </header>

    <div class="data-stamp reveal reveal-d1">
      <span class="mono">数据截至 {{ latestDate }} · 09:20</span>
      <span class="stamp-rule"></span>
      <span class="mono">AUTO REFRESH OFF</span>
    </div>

    <section class="stat-strip card-flat reveal reveal-d1" aria-label="核心指标">
      <StatCard
        index="01"
        label="日活跃用户 DAU"
        :value="stats?.dau || 0"
        :delta="stats?.dauDelta ?? null"
        note="较昨日"
      />
      <StatCard
        index="02"
        label="日记生成量"
        :value="stats?.diaryCount || 0"
        suffix="篇 / 日"
        :delta="stats?.diaryDelta ?? null"
        note="AI 自动生成"
      />
      <StatCard
        index="03"
        label="AI 调用次数"
        :value="stats?.aiCalls || 0"
        suffix="次 / 日"
        note="对话 + 摘要 + 记忆"
      />
      <StatCard
        index="04"
        label="审核待办"
        :value="stats?.review?.pending || 0"
        suffix="件"
        :note="`高风险 ${stats?.review?.high || 0} 件`"
      />
    </section>

    <section class="grid-main reveal reveal-d2">
      <article class="card chart-card">
        <div class="card-head">
          <div class="section-title">
            <span class="idx">02</span>
            <h2>活跃与生成趋势</h2>
          </div>
          <span class="head-meta mono">DAU / DIARY COUNT</span>
        </div>
        <TrendChart :series="stats?.series || []" />
        <div class="chart-foot">
          <div v-for="fact in rangeFacts" :key="fact.label" class="foot-fact">
            <span class="foot-key">{{ fact.label }}</span>
            <span class="foot-val mono">{{ fact.value }}</span>
          </div>
          <span class="mono tiny chart-foot-note">数据按日切 04:00 汇总</span>
        </div>
      </article>

      <article class="task-card">
        <div class="task-head">
          <p class="eyebrow light">TODAY / REVIEW</p>
          <p class="task-title">今日待办</p>
          <div class="task-counts">
            <div>
              <span class="count-num">{{ stats?.review?.pending ?? 0 }}</span>
              <span class="count-label">待处理</span>
            </div>
            <div>
              <span class="count-num">{{ stats?.review?.high ?? 0 }}</span>
              <span class="count-label">高风险</span>
            </div>
            <div>
              <span class="count-num">{{ stats?.review?.handledToday ?? 0 }}</span>
              <span class="count-label">今日已结</span>
            </div>
          </div>
        </div>
        <ul class="task-list">
          <li v-for="task in pendingTasks" :key="task.id">
            <RouterLink :to="{ name: 'audit', query: { task: task.id } }" class="task-row">
              <span class="risk-dot" :data-risk="task.riskLevel"></span>
              <span class="task-text">
                <span class="task-source">{{ task.sourceText }} · {{ task.bizText }}</span>
                <span class="task-preview">{{ task.contentPreview }}</span>
              </span>
              <Icon name="chevronRight" :size="13" />
            </RouterLink>
          </li>
          <li v-if="!pendingTasks.length && !loading" class="task-empty">队列已清空，今天可以收工了。</li>
        </ul>
        <div class="task-foot">
          <RouterLink v-if="canReview" :to="{ name: 'audit' }" class="btn btn-sm task-btn">
            进入审核队列
            <Icon name="arrow" :size="13" />
          </RouterLink>
          <p v-else class="readonly-note">当前角色为只读视图</p>
        </div>
      </article>
    </section>

    <section class="grid-quad reveal reveal-d3">
      <article class="card panel">
        <div class="panel-head">
          <div class="section-title tight">
            <span class="idx">04</span>
            <h2>AI 用量与成本</h2>
          </div>
          <span class="mono tiny">MONTH TO DATE</span>
        </div>
        <div class="cost-hero">
          <span class="numeral cost-num">{{ currency(monthCost) }}</span>
          <span class="cost-note">本月累计成本</span>
        </div>
        <div class="cost-facts">
          <div><span class="fact-key">调用</span><span class="fact-val mono">{{ formatCompact(stats?.aiCallStats?.monthCalls) }}</span></div>
          <div><span class="fact-key">Token</span><span class="fact-val mono">{{ ((stats?.aiCallStats?.monthTokens || 0) / 1000000).toFixed(1) }}M</span></div>
          <div><span class="fact-key">成功率</span><span class="fact-val mono">{{ stats?.aiCallStats?.successRate ?? '—' }}%</span></div>
          <div><span class="fact-key">P99 延迟</span><span class="fact-val mono">{{ stats?.aiCallStats?.avgLatency ?? '—' }}s</span></div>
        </div>
        <div class="model-bars">
          <div v-for="m in monthlyModels" :key="m.model" class="model-row">
            <span class="model-name">{{ m.model }}</span>
            <span class="bar-track"><span class="bar-fill" :style="{ width: m.share * 100 + '%' }"></span></span>
            <span class="model-share mono">{{ Math.round(m.share * 100) }}%</span>
          </div>
        </div>
      </article>

      <article class="card panel">
        <div class="panel-head">
          <div class="section-title tight">
            <span class="idx">05</span>
            <h2>Kafka 积压</h2>
          </div>
          <span class="mono tiny">LAG</span>
        </div>
        <ul class="kafka-list">
          <li v-for="t in kafkaTopics" :key="t.topic">
            <div class="kafka-top">
              <span class="kafka-topic mono">{{ t.topic }}</span>
              <span class="kafka-lag mono" :data-status="t.status">{{ formatNumber(t.lag) }}</span>
            </div>
            <span class="bar-track slim">
              <span class="bar-fill" :class="{ warn: t.status === 'warn' }" :style="{ width: (t.lag / maxLag) * 100 + '%' }"></span>
            </span>
          </li>
        </ul>
        <p class="kafka-foot">
          <StatusPill :text="`死信 ${stats?.kafkaLag?.deadLetter ?? 0} 条`" :tone="stats?.kafkaLag?.deadLetter ? 'red' : 'olive'" />
          <span class="mono tiny">LAG &gt; 500 触发告警</span>
        </p>
      </article>

      <article class="card panel">
        <div class="panel-head">
          <div class="section-title tight">
            <span class="idx">06</span>
            <h2>系统脉搏</h2>
          </div>
          <span class="mono tiny">HEALTH</span>
        </div>
        <ul class="sys-list">
          <li v-for="item in stats?.system || []" :key="item.name">
            <span class="sys-dot" :data-status="item.status"></span>
            <span class="sys-name">{{ item.name }}</span>
            <span class="sys-detail mono">{{ item.detail }}</span>
          </li>
        </ul>
      </article>

      <article class="card panel">
        <div class="panel-head">
          <div class="section-title tight">
            <span class="idx">07</span>
            <h2>最近操作</h2>
          </div>
          <RouterLink :to="{ name: 'logs' }" class="panel-link">全部日志 <Icon name="arrow" :size="12" /></RouterLink>
        </div>
        <ul class="log-mini">
          <li v-for="log in recentLogs" :key="log.id">
            <span class="log-time mono">{{ timeOnly(log.createdAt) }}</span>
            <span class="log-action">
              <StatusPill :text="log.actionText" :tone="actionTone[log.action] || 'ink'" :dot="false" />
            </span>
            <span class="log-target">{{ log.adminUsername }} → {{ log.targetText }}</span>
          </li>
        </ul>
      </article>
    </section>

    <p class="page-foot mono">DAYLIVE CONSOLE · 运营台账 · 数据仅限内部使用</p>
  </div>
</template>

<style scoped>
.head-tools {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: none;
}

.seg {
  display: inline-flex;
  border: 1px solid var(--rule-strong);
  background: rgba(255, 253, 247, 0.5);
}

.seg button {
  border: 0;
  background: transparent;
  padding: 8px 14px;
  font-size: 12px;
  color: var(--ink-soft);
  cursor: pointer;
  transition: all 0.18s ease;
}

.seg button.on {
  background: var(--ink);
  color: var(--paper);
}

.seg button + button {
  border-left: 1px solid var(--rule);
}

.refresh {
  gap: 7px;
}

.data-stamp {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 2px 18px;
  font-size: 9.5px;
  letter-spacing: 0.08em;
  color: var(--faint);
}

.stamp-rule {
  flex: 1;
  height: 1px;
  background: var(--rule-soft);
}

.stat-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  background: var(--card);
}

.stat-strip > :deep(.stat) + :deep(.stat) {
  border-left: 1px solid var(--rule-soft);
}

.grid-main {
  display: grid;
  grid-template-columns: minmax(0, 1.85fr) minmax(300px, 1fr);
  gap: 18px;
  margin-top: 18px;
  align-items: start;
}

.chart-card {
  min-width: 0;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 20px 24px 0;
}

.card-head .section-title {
  margin-bottom: 0;
}

.head-meta {
  font-size: 9px;
  letter-spacing: 0.12em;
  color: var(--faint);
}

.chart-card {
  display: flex;
  flex-direction: column;
}

.chart-foot {
  display: flex;
  align-items: center;
  gap: 30px;
  flex-wrap: wrap;
  margin-top: auto;
  padding: 14px 24px;
  border-top: 1px solid var(--rule-soft);
}

.foot-fact {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.foot-key {
  font-size: 9.5px;
  color: var(--muted);
  letter-spacing: 0.02em;
}

.foot-val {
  font-size: 11.5px;
  color: var(--ink-soft);
}

.chart-foot-note {
  margin-left: auto;
}

/* ---- dark task card ---- */
.task-card {
  position: relative;
  min-width: 0;
  background-color: #17140f;
  background-image:
    radial-gradient(300px 200px at 100% 0%, rgba(192, 74, 44, 0.2), transparent 70%),
    repeating-linear-gradient(0deg, rgba(238, 231, 216, 0.03) 0 1px, transparent 1px 5px);
  color: #efe7d8;
  border: 1px solid rgba(25, 23, 19, 0.6);
  padding: 20px 22px 18px;
}

.task-head {
  padding-bottom: 14px;
  border-bottom: 1px solid rgba(238, 231, 216, 0.16);
}

.eyebrow.light {
  color: rgba(238, 231, 216, 0.42);
  font-size: 9px;
}

.task-title {
  margin-top: 8px;
  font-family: var(--font-display);
  font-size: 22px;
  letter-spacing: -0.01em;
}

.task-counts {
  display: flex;
  gap: 22px;
  margin-top: 14px;
}

.task-counts > div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.count-num {
  font-family: var(--font-display);
  font-size: 24px;
  line-height: 1;
  font-variant-numeric: tabular-nums;
}

.count-label {
  font-size: 9.5px;
  letter-spacing: 0.06em;
  color: rgba(238, 231, 216, 0.45);
}

.task-list {
  list-style: none;
  margin: 0;
  padding: 4px 0 0;
}

.task-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 2px;
  border-bottom: 1px solid rgba(238, 231, 216, 0.1);
  color: rgba(238, 231, 216, 0.8);
  transition: color 0.18s ease, padding-left 0.18s ease;
}

.task-row:hover {
  color: #fbf5ea;
  padding-left: 6px;
}

.risk-dot {
  width: 6px;
  height: 6px;
  flex: none;
  border-radius: 50%;
}
.risk-dot[data-risk='1'] {
  background: #93a27c;
}
.risk-dot[data-risk='2'] {
  background: #c9a45c;
}
.risk-dot[data-risk='3'] {
  background: #d76a4a;
  box-shadow: 0 0 0 3px rgba(192, 74, 44, 0.18);
}

.task-text {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.task-source {
  font-size: 10.5px;
  letter-spacing: 0.02em;
  color: rgba(238, 231, 216, 0.55);
}

.task-preview {
  font-size: 11.5px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.task-empty {
  padding: 14px 0;
  font-size: 11.5px;
  color: rgba(238, 231, 216, 0.45);
}

.task-foot {
  padding-top: 14px;
}

.task-btn {
  width: 100%;
  justify-content: space-between;
  border-color: rgba(238, 231, 216, 0.28);
  color: #efe7d8;
}

.task-btn:hover {
  background: var(--vermilion);
  border-color: var(--vermilion);
}

.readonly-note {
  font-family: var(--font-mono);
  font-size: 9.5px;
  letter-spacing: 0.08em;
  color: rgba(238, 231, 216, 0.38);
}

/* ---- system panel ---- */
.tight {
  margin-bottom: 0;
}

.tight h2 {
  font-size: 17px;
}

.tiny {
  font-size: 8.5px;
  letter-spacing: 0.12em;
  color: var(--faint);
}

.sys-list {
  list-style: none;
  margin: 0;
  padding: 4px 0 0;
}

.sys-list li {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 0;
  border-bottom: 1px dashed var(--rule-soft);
}

.sys-list li:last-child {
  border-bottom: 0;
}

.sys-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--olive);
}
.sys-dot[data-status='warn'] {
  background: var(--gold);
  box-shadow: 0 0 0 3px var(--gold-wash);
}

.sys-name {
  font-size: 11.5px;
  color: var(--ink-soft);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.sys-detail {
  margin-left: auto;
  padding-left: 8px;
  font-size: 9.5px;
  color: var(--muted);
  text-align: right;
  white-space: nowrap;
}

/* ---- quad panels ---- */
.grid-quad {
  display: grid;
  grid-template-columns: 1.1fr 0.95fr 1.15fr 0.98fr;
  gap: 18px;
  margin-top: 18px;
}

.panel {
  padding: 20px 22px 18px;
  min-width: 0;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--rule-soft);
}

.panel-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 10px;
  color: var(--muted);
  transition: color 0.18s ease;
}
.panel-link:hover {
  color: var(--vermilion);
}

.cost-hero {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-top: 16px;
}

.cost-num {
  font-size: 34px;
  line-height: 1;
}

.cost-note {
  font-size: 10px;
  color: var(--muted);
}

.cost-facts {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px 18px;
  margin-top: 16px;
  padding: 12px 0;
  border-top: 1px dashed var(--rule);
  border-bottom: 1px dashed var(--rule);
}

.cost-facts > div {
  display: flex;
  justify-content: space-between;
  gap: 8px;
}

.fact-key {
  font-size: 10.5px;
  color: var(--muted);
}

.fact-val {
  font-size: 11px;
  color: var(--ink-soft);
}

.model-bars {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.model-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 84px 34px;
  align-items: center;
  gap: 10px;
}

.model-name {
  font-size: 10.5px;
  color: var(--ink-soft);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.bar-track {
  height: 5px;
  background: rgba(25, 23, 19, 0.08);
  overflow: hidden;
  display: block;
}

.bar-fill {
  display: block;
  height: 100%;
  background: var(--ink);
  transition: width 0.6s ease;
}

.bar-fill.warn {
  background: var(--gold);
}

.model-share {
  font-size: 9.5px;
  color: var(--muted);
  text-align: right;
}

.kafka-list {
  list-style: none;
  margin: 0;
  padding: 12px 0 4px;
  display: flex;
  flex-direction: column;
  gap: 13px;
}

.kafka-top {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 6px;
}

.kafka-topic {
  font-size: 10px;
  color: var(--ink-soft);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.kafka-lag {
  font-size: 12px;
  color: var(--olive);
}
.kafka-lag[data-status='warn'] {
  color: var(--gold);
}

.bar-track.slim {
  height: 4px;
}

.kafka-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--rule-soft);
}

.log-mini {
  list-style: none;
  margin: 0;
  padding: 6px 0 0;
}

.log-mini li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 0;
  border-bottom: 1px dashed var(--rule-soft);
  min-width: 0;
}

.log-mini li:last-child {
  border-bottom: 0;
}

.log-time {
  font-size: 9.5px;
  color: var(--faint);
  flex: none;
}

.log-action {
  flex: none;
}

.log-target {
  font-size: 10.5px;
  color: var(--ink-soft);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-left: auto;
  text-align: right;
}

.page-foot {
  margin-top: 40px;
  text-align: center;
  font-size: 8.5px;
  letter-spacing: 0.16em;
  color: var(--faint);
}

@media (max-width: 1240px) {
  .grid-main {
    grid-template-columns: minmax(0, 1.5fr) minmax(280px, 1fr);
  }
  .grid-quad {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .log-mini li:last-child {
    display: none;
  }
}

@media (max-width: 1020px) {
  .grid-main {
    grid-template-columns: minmax(0, 1fr);
  }
  .stat-strip {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .stat-strip > :deep(.stat) + :deep(.stat) {
    border-left: 0;
  }
  .stat-strip > :deep(.stat:nth-child(odd)) {
    border-right: 1px solid var(--rule-soft);
  }
  .stat-strip > :deep(.stat:nth-child(n + 3)) {
    border-top: 1px solid var(--rule-soft);
  }
}

@media (max-width: 820px) {
  .grid-quad {
    grid-template-columns: minmax(0, 1fr);
  }
  .chart-foot {
    gap: 18px;
    padding: 12px 16px;
  }
  .chart-foot-note {
    width: 100%;
    margin-left: 0;
  }
  .head-tools {
    width: 100%;
    justify-content: space-between;
  }
  .log-mini li:last-child {
    display: flex;
  }
}
</style>
