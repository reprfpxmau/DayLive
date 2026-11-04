<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { api } from '../api/admin'
import { session } from '../api/client'
import { pushToast } from '../composables/toast'
import StatusPill from '../components/StatusPill.vue'
import Icon from '../components/Icon.vue'
import { actionLabel, actionTone, bizLabel } from '../lib/labels'

const role = session.read()?.role || 'viewer'
const canExport = role === 'admin'

const filters = reactive({ operator: '', action: '', targetType: '', targetId: '', ip: '' })
const page = ref(1)
const pageSize = 10
const list = ref([])
const total = ref(0)
const loading = ref(true)
const exporting = ref(false)

const pages = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))

const actionOptions = Object.entries(actionLabel)
const targetOptions = ['user', 'diary', 'chat_session', 'content_audit_task', 'ai_config', 'admin_user', 'export_task', 'subscribe_record']

async function load() {
  loading.value = true
  try {
    const res = await api.logs({ ...filters, pageNum: page.value, pageSize })
    list.value = res.list
    total.value = res.total
  } catch (e) {
    pushToast('日志加载失败', 'red', e.message)
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  filters.operator = ''
  filters.action = ''
  filters.targetType = ''
  filters.targetId = ''
  filters.ip = ''
  page.value = 1
  load()
}

function csvCell(value) {
  const text = String(value ?? '').replace(/"/g, '""')
  return `"${text}"`
}

async function exportCsv() {
  exporting.value = true
  try {
    const rows = await api.exportLogs(filters)
    const header = ['时间', '操作人', '动作', '对象类型', '目标ID', 'IP', '结果', '原因']
    const body = rows.map((r) =>
      [
        r.createdAt,
        r.adminUsername,
        r.actionText || actionLabel[r.action] || r.action,
        r.targetText || bizLabel[r.targetType] || r.targetType,
        r.targetId,
        r.ip,
        r.result === 0 ? '成功' : `失败(${r.errCode || 'ERR'})`,
        r.reason
      ].map(csvCell).join(',')
    )
    const csv = '\uFEFF' + [header.map(csvCell).join(','), ...body].join('\r\n')
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `daylive-audit-${new Date().toISOString().slice(0, 10)}.csv`
    a.click()
    URL.revokeObjectURL(url)
    pushToast(`已导出 ${rows.length} 条审计记录`, 'olive', '导出动作本身已记入审计日志')
    await load()
  } catch (e) {
    pushToast('导出失败', 'red', e.message)
  } finally {
    exporting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <header class="page-head reveal">
      <div>
        <p class="eyebrow">COMPLIANCE / 05</p>
        <h1 class="page-title">审计日志</h1>
        <p class="page-sub">后台账号的全部写操作在此留痕，不可篡改、不可物理删除。超过 6 个月的记录冷归档至对象存储，仍支持跨存储查询。</p>
      </div>
      <div class="head-tools">
        <button
          class="btn btn-sm btn-ink"
          type="button"
          :disabled="exporting || !canExport"
          :title="canExport ? '导出当前筛选结果' : '仅管理员可导出'"
          @click="exportCsv"
        >
          <Icon name="download" :size="13" />
          {{ exporting ? '打包中…' : '导出 CSV' }}
        </button>
      </div>
    </header>

    <section class="filter-panel card-flat reveal reveal-d1">
      <div class="filter-grid">
        <div class="field">
          <label for="operator">操作人 / OPERATOR</label>
          <input id="operator" v-model="filters.operator" class="input" placeholder="例如 lin.y" @keyup.enter="search" />
        </div>
        <div class="field">
          <label for="action">动作类型 / ACTION</label>
          <select id="action" v-model="filters.action" class="select">
            <option value="">全部动作</option>
            <option v-for="[key, name] in actionOptions" :key="key" :value="key">{{ name }} · {{ key }}</option>
          </select>
        </div>
        <div class="field">
          <label for="target">对象类型 / TARGET</label>
          <select id="target" v-model="filters.targetType" class="select">
            <option value="">全部对象</option>
            <option v-for="key in targetOptions" :key="key" :value="key">{{ bizLabel[key] || key }}</option>
          </select>
        </div>
        <div class="field">
          <label for="ip">来源 IP / IP</label>
          <input id="ip" v-model="filters.ip" class="input mono-field" placeholder="10.12." @keyup.enter="search" />
        </div>
      </div>
      <div class="filter-actions">
        <p class="scope-note">
          <Icon name="scroll" :size="12" />
          合规留存 ≥ 6 个月 · 冷热分层查询
        </p>
        <div class="btns">
          <button class="btn btn-sm btn-ghost" type="button" @click="reset">重置条件</button>
          <button class="btn btn-sm" type="button" @click="search">
            <Icon name="search" :size="13" />查询日志
          </button>
        </div>
      </div>
    </section>

    <p v-if="!canExport" class="role-note reveal reveal-d1">
      当前角色为{{ role === 'auditor' ? '审核员' : '观察员' }}，可查看日志但不能导出；导出权限仅开放给管理员。
    </p>

    <section class="card-flat table-wrap reveal reveal-d2" :aria-busy="loading">
      <table class="ledger log-table">
        <thead>
          <tr>
            <th style="width: 132px">时间</th>
            <th style="width: 112px">操作人</th>
            <th style="width: 122px">动作</th>
            <th style="width: 138px">对象</th>
            <th style="width: 112px">目标 ID</th>
            <th style="width: 112px">IP</th>
            <th style="width: 82px">结果</th>
            <th>原因 / 说明</th>
          </tr>
        </thead>
        <tbody v-if="!loading">
          <tr v-for="log in list" :key="log.id" :class="{ 'is-failed': log.result === 1 }">
            <td class="mono cell-time">{{ log.createdAt }}</td>
            <td>
              <span class="operator">{{ log.adminUsername }}</span>
            </td>
            <td>
              <StatusPill :text="log.actionText" :tone="actionTone[log.action] || 'ink'" :dot="false" />
            </td>
            <td class="cell-target">{{ log.targetText }}</td>
            <td class="mono cell-id">{{ log.targetId }}</td>
            <td class="mono cell-ip">{{ log.ip }}</td>
            <td>
              <StatusPill
                :text="log.result === 0 ? '成功' : '失败'"
                :tone="log.result === 0 ? 'olive' : 'red'"
                :dot="false"
              />
            </td>
            <td class="reason-cell">
              <p class="reason-text">{{ log.reason }}</p>
              <p v-if="log.errCode" class="err mono">ERR · {{ log.errCode }}</p>
            </td>
          </tr>
          <tr v-if="!list.length">
            <td colspan="8">
              <div class="empty">
                <p class="empty-title">没有符合条件的审计记录</p>
                <p class="empty-sub">试试清空筛选条件，或按操作人 / 动作重新查询。</p>
              </div>
            </td>
          </tr>
        </tbody>
        <tbody v-else>
          <tr v-for="n in 6" :key="n" class="skeleton-row">
            <td colspan="8"><span class="skeleton-bar"></span></td>
          </tr>
        </tbody>
      </table>
    </section>

    <footer class="table-foot reveal reveal-d3">
      <p class="mono tiny">共 {{ total }} 条记录 · 第 {{ page }} / {{ pages }} 页 · 不可修改</p>
      <div class="pager">
        <button class="btn btn-sm btn-ghost" :disabled="page <= 1" @click="page--; load()">
          <Icon name="chevronLeft" :size="13" />上一页
        </button>
        <button class="btn btn-sm btn-ghost" :disabled="page >= pages" @click="page++; load()">
          下一页<Icon name="chevronRight" :size="13" />
        </button>
      </div>
    </footer>

    <p class="page-foot mono">ADMIN AUDIT LOG · 写入独立事务 · 失败自动补偿重试</p>
  </div>
</template>

<style scoped>
.tiny {
  font-size: 8.5px;
  letter-spacing: 0.14em;
  color: var(--faint);
}

.head-tools {
  flex: none;
}

.filter-panel {
  margin-top: 26px;
  padding: 18px 20px 14px;
  background: var(--card);
}

.filter-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.mono-field {
  font-family: var(--font-mono);
  font-size: 12px;
}

.filter-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  margin-top: 16px;
  padding-top: 13px;
  border-top: 1px dashed var(--rule);
}

.scope-note {
  display: flex;
  align-items: center;
  gap: 7px;
  font-family: var(--font-mono);
  font-size: 9.5px;
  letter-spacing: 0.06em;
  color: var(--muted);
}

.btns {
  display: flex;
  gap: 8px;
}

.role-note {
  margin-top: 14px;
  padding: 9px 12px;
  background: var(--gold-wash);
  border-left: 2px solid var(--gold);
  font-size: 11px;
  color: var(--gold);
}

.table-wrap {
  margin-top: 18px;
  overflow-x: auto;
}

.log-table {
  min-width: 980px;
}

.cell-time {
  font-size: 10px;
  color: var(--ink-soft);
  letter-spacing: 0.01em;
  white-space: nowrap;
}

.operator {
  font-size: 12px;
  font-weight: 500;
  font-family: var(--font-mono);
  letter-spacing: 0.01em;
}

.cell-target {
  font-size: 11.5px;
  color: var(--ink-soft);
  white-space: nowrap;
}

.cell-id,
.cell-ip {
  font-size: 10px;
  color: var(--muted);
  white-space: nowrap;
}

.reason-cell {
  max-width: 320px;
}

.reason-text {
  font-size: 11.5px;
  line-height: 1.55;
  color: var(--ink-soft);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.err {
  margin-top: 3px;
  font-size: 9px;
  color: var(--vermilion);
  letter-spacing: 0.04em;
}

.is-failed {
  background: rgba(192, 74, 44, 0.035);
}

.is-failed:hover {
  background: rgba(192, 74, 44, 0.06) !important;
}

.empty {
  padding: 52px 0;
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
  padding: 15px 14px;
}

.skeleton-bar {
  display: block;
  height: 9px;
  width: 75%;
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

.page-foot {
  margin-top: 38px;
  text-align: center;
  font-size: 8.5px;
  letter-spacing: 0.14em;
  color: var(--faint);
}

@media (max-width: 1080px) {
  .filter-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .filter-grid {
    grid-template-columns: 1fr;
  }
  .filter-actions {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>

