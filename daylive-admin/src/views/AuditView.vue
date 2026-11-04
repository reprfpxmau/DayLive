<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '../api/admin'
import { pushToast } from '../composables/toast'
import StatusPill from '../components/StatusPill.vue'
import SideDrawer from '../components/SideDrawer.vue'
import Icon from '../components/Icon.vue'
import { riskMeta, taskStatusMeta } from '../lib/labels'
import { timeOnly, dateOnly } from '../lib/format'

const route = useRoute()

const tab = ref('pending')
const riskLevel = ref('')
const page = ref(1)
const pageSize = 10

const list = ref([])
const total = ref(0)
const loading = ref(true)

const drawer = ref(false)
const currentTask = ref(null)
const detail = ref(null)
const detailLoading = ref(false)

const action = ref('')
const reason = ref('')
const submitting = ref(false)

const tabs = [
  { key: 'pending', label: '全部待处理', status: '0', source: '' },
  { key: 'reports', label: '用户举报', status: '0', source: 'user_report' },
  { key: 'done', label: '已处理', status: '2', source: '' }
]

const current = computed(() => tabs.find((t) => t.key === tab.value) || tabs[0])

const actions = [
  { key: 'pass', label: '通过', note: '内容无违规，恢复展示' },
  { key: 'block', label: '驳回', note: '拒绝展示，保留内容' },
  { key: 'hide', label: '隐藏', note: '下架内容，保留记录' },
  { key: 'delete_content', label: '删除内容', note: '软删除，进入回收站' },
  { key: 'ban_user', label: '封禁用户', note: '禁用账号并踢下线' },
  { key: 'warn_user', label: '警告用户', note: '发送警告，不处理内容' }
]

function queryParams() {
  return {
    status: current.value.status,
    source: current.value.source,
    riskLevel: riskLevel.value,
    pageNum: page.value,
    pageSize
  }
}

async function load() {
  loading.value = true
  try {
    const res = current.value.key === 'reports'
      ? await api.reports(queryParams())
      : await api.tasks(queryParams())
    list.value = res.list
    total.value = res.total
  } catch (e) {
    pushToast('工单加载失败', 'red', e.message)
  } finally {
    loading.value = false
  }
}

function setTab(key) {
  if (tab.value === key) return
  tab.value = key
  page.value = 1
}

watch([tab, riskLevel, page], load)

async function openTask(task) {
  currentTask.value = task
  detail.value = null
  action.value = ''
  reason.value = ''
  drawer.value = true
  detailLoading.value = true
  try {
    detail.value = await api.content({ type: task.bizType, id: task.bizId })
  } catch (e) {
    detail.value = { error: e.message }
  } finally {
    detailLoading.value = false
  }
}

async function submit() {
  if (!action.value) {
    pushToast('请先选择一个处理动作', 'red')
    return
  }
  submitting.value = true
  try {
    await api.handleTask(currentTask.value.id, { action: action.value, reason: reason.value.trim() })
    pushToast(`工单 #${currentTask.value.id} 已处理`, 'olive', '处理结果已写入审计日志')
    drawer.value = false
    await load()
  } catch (e) {
    pushToast('处理失败', 'red', e.message)
  } finally {
    submitting.value = false
  }
}

const pages = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))

onMounted(async () => {
  await load()
  const deepId = route.query.task
  if (deepId) {
    let found = list.value.find((t) => String(t.id) === String(deepId))
    if (!found) {
      const res = await api.tasks({ pageSize: 50 })
      found = res.list.find((t) => String(t.id) === String(deepId))
    }
    if (found) openTask(found)
  }
})
</script>

<template>
  <div class="page">
    <header class="page-head reveal">
      <div>
        <p class="eyebrow">GOVERNANCE / 02</p>
        <h1 class="page-title">审核队列</h1>
        <p class="page-sub">统一承载 AI 输出复审、图片异步审核、用户举报与人工抽检。工单只存业务 ID，正文按需回查，查看即记审计。</p>
      </div>
      <div class="head-meta-block">
        <p class="mono tiny">BACKLOG</p>
        <p class="head-count numeral">{{ total }}</p>
        <p class="tiny-label">条工单 · 当前筛选</p>
      </div>
    </header>

    <section class="queue-bar reveal reveal-d1">
      <div class="queue-tabs" role="tablist">
        <button
          v-for="t in tabs"
          :key="t.key"
          class="queue-tab"
          :class="{ on: tab === t.key }"
          role="tab"
          @click="setTab(t.key)"
        >
          {{ t.label }}
        </button>
      </div>
      <div class="queue-tools">
        <div class="field inline">
          <label for="risk">风险等级</label>
          <select id="risk" v-model="riskLevel" class="select compact-select">
            <option value="">全部</option>
            <option value="3">高风险</option>
            <option value="2">中风险</option>
            <option value="1">低风险</option>
          </select>
        </div>
        <button class="btn btn-sm" type="button" :disabled="loading" @click="load">
          <Icon name="refresh" :size="13" />刷新
        </button>
      </div>
    </section>

    <section class="card-flat table-wrap reveal reveal-d2" :aria-busy="loading">
      <table class="ledger">
        <thead>
          <tr>
            <th style="width: 92px">工单</th>
            <th style="width: 150px">来源</th>
            <th>内容对象 / 摘要</th>
            <th style="width: 96px">风险</th>
            <th style="width: 96px">状态</th>
            <th style="width: 152px">提交时间</th>
            <th style="width: 76px"></th>
          </tr>
        </thead>
        <tbody v-if="!loading">
          <tr v-for="task in list" :key="task.id" class="is-clickable" @click="openTask(task)">
            <td class="mono cell-id">#{{ task.id }}</td>
            <td>
              <p class="source-name">{{ task.sourceText }}</p>
              <p class="source-biz mono">{{ task.bizText }} · {{ task.bizId }}</p>
            </td>
            <td class="preview-cell">
              <p class="preview-text">{{ task.contentPreview }}</p>
              <p class="preview-desc">{{ task.description }}</p>
            </td>
            <td>
              <StatusPill
                :text="riskMeta[task.riskLevel]?.text"
                :tone="riskMeta[task.riskLevel]?.tone"
              />
            </td>
            <td>
              <StatusPill
                :text="taskStatusMeta[task.status]?.text"
                :tone="taskStatusMeta[task.status]?.tone"
              />
            </td>
            <td class="mono cell-time">
              {{ dateOnly(task.createdAt) }}<br /><span class="faint">{{ timeOnly(task.createdAt) }}</span>
            </td>
            <td>
              <span class="row-cta">复核 <Icon name="chevronRight" :size="12" /></span>
            </td>
          </tr>
          <tr v-if="!list.length">
            <td colspan="7" class="empty-cell">
              <p class="empty-title">没有符合条件的工单</p>
              <p class="empty-sub">调整风险筛选，或切换到其他队列查看。</p>
            </td>
          </tr>
        </tbody>
        <tbody v-else>
          <tr v-for="n in 5" :key="n" class="skeleton-row">
            <td colspan="7"><span class="skeleton-bar"></span></td>
          </tr>
        </tbody>
      </table>
    </section>

    <footer class="table-foot reveal reveal-d3">
      <p class="mono tiny">共 {{ total }} 条 · 第 {{ page }} / {{ pages }} 页</p>
      <div class="pager">
        <button class="btn btn-sm btn-ghost" :disabled="page <= 1" @click="page--">
          <Icon name="chevronLeft" :size="13" />上一页
        </button>
        <button class="btn btn-sm btn-ghost" :disabled="page >= pages" @click="page++">
          下一页<Icon name="chevronRight" :size="13" />
        </button>
      </div>
    </footer>

    <SideDrawer
      v-model="drawer"
      eyebrow="AUDIT TASK"
      :title="currentTask ? `工单 #${currentTask.id}` : '工单详情'"
      width="560px"
    >
      <template #actions>
        <StatusPill
          v-if="currentTask"
          :text="riskMeta[currentTask.riskLevel]?.text"
          :tone="riskMeta[currentTask.riskLevel]?.tone"
        />
      </template>

      <div v-if="currentTask" class="detail">
        <div class="detail-meta">
          <div><p class="meta-key">来源</p><p class="meta-val">{{ currentTask.sourceText }}</p></div>
          <div><p class="meta-key">对象</p><p class="meta-val">{{ currentTask.bizText }} · {{ currentTask.bizId }}</p></div>
          <div><p class="meta-key">风险标签</p><p class="meta-val">{{ currentTask.riskLabel }}</p></div>
          <div><p class="meta-key">提交时间</p><p class="meta-val mono">{{ currentTask.createdAt }}</p></div>
          <div><p class="meta-key">举报人</p><p class="meta-val">{{ currentTask.reporterUserId ? `用户 ${currentTask.reporterUserId}` : '—' }}</p></div>
          <div><p class="meta-key">状态</p><p class="meta-val">{{ taskStatusMeta[currentTask.status]?.text }}</p></div>
        </div>

        <p v-if="currentTask.description" class="detail-desc">{{ currentTask.description }}</p>

        <div class="content-block">
          <div class="content-head">
            <span class="content-label mono">CONTENT PREVIEW</span>
            <span class="mono tiny">只读 · 查看已记入审计</span>
          </div>
          <div v-if="detailLoading" class="content-loading">正在回查内容…</div>
          <div v-else-if="detail?.error" class="content-error">{{ detail.error }}</div>
          <div v-else-if="detail">
            <h3 class="content-title">{{ detail.title }}</h3>
            <p class="content-owner">{{ detail.owner }}</p>
            <pre class="content-body">{{ detail.body }}</pre>
            <div class="content-meta">
              <div v-for="[k, v] in detail.meta" :key="k" class="meta-pair">
                <span class="meta-key">{{ k }}</span>
                <span class="meta-val mono">{{ v }}</span>
              </div>
            </div>
          </div>
        </div>

        <div v-if="currentTask.status === 0 || currentTask.status === 1" class="action-block">
          <p class="field-label">处理动作 / DECISION</p>
          <div class="action-grid">
            <button
              v-for="a in actions"
              :key="a.key"
              type="button"
              class="action-btn"
              :class="{ on: action === a.key }"
              @click="action = a.key"
            >
              <span class="action-title">{{ a.label }}</span>
              <span class="action-note">{{ a.note }}</span>
            </button>
          </div>
          <div class="field reason-field">
            <label for="reason">处理说明 / REASON</label>
            <textarea
              id="reason"
              v-model="reason"
              class="textarea"
              rows="3"
              placeholder="例如：确认营销引流，屏蔽消息并记录来源。该说明将写入 admin_audit_log。"
            ></textarea>
          </div>
        </div>
        <div v-else class="handled-note">
          <p class="eyebrow">HANDLED</p>
          <p>该工单已由 {{ currentTask.handler || '—' }} 于 {{ currentTask.handledAt || '—' }} 处理完毕，不再可修改。</p>
        </div>
      </div>

      <template #footer>
        <div class="drawer-actions">
          <p class="mono tiny">所有操作留痕 · 不可撤销</p>
          <div class="drawer-btns">
            <button class="btn btn-sm" type="button" @click="drawer = false">关闭</button>
            <button
              v-if="currentTask && (currentTask.status === 0 || currentTask.status === 1)"
              class="btn btn-sm btn-vermilion"
              type="button"
              :disabled="submitting || !action"
              @click="submit"
            >
              {{ submitting ? '提交中…' : '提交处理' }}
            </button>
          </div>
        </div>
      </template>
    </SideDrawer>
  </div>
</template>

<style scoped>
.head-meta-block {
  text-align: right;
  flex: none;
}

.tiny {
  font-size: 8.5px;
  letter-spacing: 0.14em;
  color: var(--faint);
}

.head-count {
  font-size: 40px;
  line-height: 1.05;
  color: var(--vermilion);
}

.tiny-label {
  font-size: 10px;
  color: var(--muted);
}

.queue-bar {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin-top: 26px;
  padding: 0 0 14px;
  border-bottom: 1px solid var(--rule);
}

.queue-tabs {
  display: flex;
  gap: 4px;
}

.queue-tab {
  position: relative;
  border: 0;
  background: transparent;
  padding: 12px 18px;
  font-family: var(--font-display);
  font-size: 18px;
  letter-spacing: -0.01em;
  color: var(--muted);
  cursor: pointer;
  transition: color 0.18s ease;
}

.queue-tab::after {
  content: '';
  position: absolute;
  left: 18px;
  right: 18px;
  bottom: -15px;
  height: 2px;
  background: var(--vermilion);
  transform: scaleX(0);
  transition: transform 0.22s ease;
}

.queue-tab:hover {
  color: var(--ink);
}

.queue-tab.on {
  color: var(--ink);
}

.queue-tab.on::after {
  transform: scaleX(1);
}

.queue-tools {
  display: flex;
  align-items: flex-end;
  gap: 10px;
}

.field.inline {
  flex-direction: row;
  align-items: center;
  gap: 9px;
}

.field.inline label {
  font-size: 9px;
}

.compact-select {
  width: 116px;
  padding: 7px 30px 7px 10px;
  font-size: 12px;
}

.table-wrap {
  margin-top: 18px;
  overflow-x: auto;
}

.ledger {
  min-width: 900px;
}

.cell-id {
  font-size: 11.5px;
  color: var(--ink-soft);
  letter-spacing: 0.02em;
}

.source-name {
  font-size: 12px;
  font-weight: 500;
}

.source-biz {
  margin-top: 4px;
  font-size: 9.5px;
  color: var(--faint);
  letter-spacing: 0.03em;
}

.preview-cell {
  max-width: 420px;
}

.preview-text {
  font-size: 12.5px;
  line-height: 1.5;
  color: var(--ink);
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.preview-desc {
  margin-top: 4px;
  font-size: 10.5px;
  color: var(--muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cell-time {
  font-size: 10.5px;
  color: var(--ink-soft);
  line-height: 1.5;
}

.faint {
  color: var(--faint);
}

.row-cta {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-family: var(--font-mono);
  font-size: 10px;
  color: var(--muted);
  white-space: nowrap;
}

tbody tr:hover .row-cta {
  color: var(--vermilion);
}

.empty-cell {
  padding: 56px 0 !important;
  text-align: center;
}

.empty-title {
  font-family: var(--font-display);
  font-size: 20px;
  color: var(--ink-soft);
}

.empty-sub {
  margin-top: 8px;
  font-size: 11.5px;
  color: var(--muted);
}

.skeleton-row td {
  padding: 17px 14px;
}

.skeleton-bar {
  display: block;
  height: 9px;
  width: 70%;
  background: linear-gradient(90deg, rgba(25, 23, 19, 0.06), rgba(25, 23, 19, 0.12), rgba(25, 23, 19, 0.06));
  background-size: 200% 100%;
  animation: shimmer 1.4s infinite;
}

@keyframes shimmer {
  to {
    background-position: -200% 0;
  }
}

.table-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 14px;
}

.pager {
  display: flex;
  gap: 8px;
}

/* ---------- drawer detail ---------- */
.detail-meta {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px 20px;
  padding-bottom: 18px;
  border-bottom: 1px dashed var(--rule);
}

.meta-key {
  font-family: var(--font-mono);
  font-size: 9px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--muted);
}

.meta-val {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink);
  line-height: 1.5;
}

.detail-desc {
  margin-top: 16px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--ink-soft);
  padding: 10px 14px;
  background: var(--vermilion-wash);
  border-left: 2px solid var(--vermilion);
}

.content-block {
  margin-top: 22px;
  border: 1px solid var(--rule);
  background: var(--card);
}

.content-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 11px 16px;
  border-bottom: 1px solid var(--rule);
  background: rgba(25, 23, 19, 0.025);
}

.content-label {
  font-size: 9px;
  letter-spacing: 0.16em;
  color: var(--muted);
}

.content-title {
  font-family: var(--font-display);
  font-size: 19px;
  font-weight: 500;
  margin: 16px 16px 0;
  letter-spacing: -0.01em;
}

.content-owner {
  margin: 6px 16px 0;
  font-size: 10.5px;
  color: var(--muted);
}

.content-body {
  margin: 14px 16px 0;
  padding: 14px;
  background: var(--paper);
  border-left: 2px solid var(--rule-strong);
  font-family: var(--font-body);
  font-size: 12.5px;
  line-height: 1.9;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--ink-soft);
}

.content-meta {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px 18px;
  padding: 16px;
  margin-top: 14px;
  border-top: 1px dashed var(--rule);
}

.meta-pair {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  align-items: baseline;
}

.meta-pair .meta-val {
  margin: 0;
  font-size: 10.5px;
  color: var(--ink-soft);
  text-align: right;
}

.content-loading,
.content-error {
  padding: 32px 16px;
  text-align: center;
  font-size: 11.5px;
  color: var(--muted);
}

.content-error {
  color: var(--vermilion);
}

.action-block {
  margin-top: 26px;
  padding-top: 22px;
  border-top: 1px solid var(--rule-strong);
}

.field-label {
  font-family: var(--font-mono);
  font-size: 9.5px;
  letter-spacing: 0.16em;
  color: var(--muted);
  margin-bottom: 12px;
}

.action-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 6px;
}

.action-btn {
  text-align: left;
  padding: 10px 11px;
  background: transparent;
  border: 1px solid var(--rule);
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 4px;
  transition: all 0.18s ease;
}

.action-btn:hover {
  border-color: var(--ink-soft);
  background: var(--card-raised);
}

.action-btn.on {
  border-color: var(--vermilion);
  background: var(--vermilion-wash);
}

.action-title {
  font-size: 12px;
  font-weight: 500;
}

.action-note {
  font-size: 9.5px;
  color: var(--muted);
  line-height: 1.4;
}

.reason-field {
  margin-top: 18px;
}

.handled-note {
  margin-top: 24px;
  padding: 16px;
  border: 1px dashed var(--rule-strong);
  font-size: 12px;
  line-height: 1.7;
  color: var(--ink-soft);
}

.handled-note .eyebrow {
  margin-bottom: 6px;
}

.drawer-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.drawer-btns {
  display: flex;
  gap: 8px;
}

.tiny {
  font-size: 8.5px;
  letter-spacing: 0.1em;
  color: var(--faint);
}

@media (max-width: 860px) {
  .queue-bar {
    flex-direction: column;
    align-items: flex-start;
  }
  .queue-tools {
    width: 100%;
    justify-content: space-between;
  }
  .head-meta-block {
    text-align: left;
  }
  .action-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .detail-meta,
  .content-meta {
    grid-template-columns: 1fr;
  }
}
</style>
