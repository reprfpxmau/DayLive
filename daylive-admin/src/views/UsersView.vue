<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { api } from '../api/admin'
import { session } from '../api/client'
import { pushToast } from '../composables/toast'
import StatusPill from '../components/StatusPill.vue'
import DialogBox from '../components/DialogBox.vue'
import Icon from '../components/Icon.vue'
import { formatNumber, timeOnly, dateOnly } from '../lib/format'

const role = session.read()?.role || 'viewer'
const canManage = role === 'admin'

const keyword = ref('')
const status = ref('')
const page = ref(1)
const pageSize = 8
const list = ref([])
const total = ref(0)
const loading = ref(true)

const dialog = ref(false)
const target = ref(null)
const nextStatus = ref(0)
const reason = ref('')
const submitting = ref(false)

const pages = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))

async function load() {
  loading.value = true
  try {
    const res = await api.users({
      keyword: keyword.value.trim(),
      status: status.value,
      pageNum: page.value,
      pageSize
    })
    list.value = res.list
    total.value = res.total
  } catch (e) {
    pushToast('用户列表加载失败', 'red', e.message)
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function askToggle(user) {
  target.value = user
  nextStatus.value = user.status === 1 ? 0 : 1
  reason.value = ''
  dialog.value = true
}

async function confirmToggle() {
  if (!target.value) return
  submitting.value = true
  try {
    await api.setUserStatus(target.value.id, { status: nextStatus.value, reason: reason.value.trim() })
    pushToast(
      nextStatus.value === 0 ? `已封禁「${target.value.nickname}」` : `已解封「${target.value.nickname}」`,
      nextStatus.value === 0 ? 'red' : 'olive',
      '操作已写入审计日志'
    )
    dialog.value = false
    await load()
  } catch (e) {
    pushToast('操作失败', 'red', e.message)
  } finally {
    submitting.value = false
  }
}

watch(status, () => {
  page.value = 1
  load()
})

onMounted(load)
</script>

<template>
  <div class="page">
    <header class="page-head reveal">
      <div>
        <p class="eyebrow">ACCOUNTS / 03</p>
        <h1 class="page-title">用户管理</h1>
        <p class="page-sub">按昵称、OpenID、手机号哈希检索小程序用户。列表默认脱敏，封禁与解封需填写原因并写入审计日志。</p>
      </div>
      <div class="head-note">
        <p class="mono tiny">VISIBLE</p>
        <p class="numeral head-num">{{ total }}</p>
        <p class="tiny-label">位用户 · 当前结果</p>
      </div>
    </header>

    <section class="filter-card card-flat reveal reveal-d1">
      <div class="search-box">
        <Icon name="search" :size="15" />
        <input
          v-model="keyword"
          type="search"
          class="search-input"
          placeholder="搜索昵称 / OpenID / 手机号哈希 / 用户 ID"
          spellcheck="false"
          @keyup.enter="search"
        />
      </div>
      <div class="filter-right">
        <div class="field inline">
          <label for="user-status">状态</label>
          <select id="user-status" v-model="status" class="select compact-select">
            <option value="">全部</option>
            <option value="1">正常</option>
            <option value="0">已禁用</option>
          </select>
        </div>
        <button class="btn btn-sm btn-ink" type="button" @click="search">查询</button>
      </div>
    </section>

    <p v-if="!canManage" class="role-note reveal reveal-d1">
      <Icon name="alert" :size="13" />
      当前角色为{{ role === 'auditor' ? '审核员' : '观察员' }}，用户封禁 / 解封仅管理员可操作，本页为只读视图。
    </p>

    <section class="card-flat table-wrap reveal reveal-d2" :aria-busy="loading">
      <table class="ledger user-table">
        <thead>
          <tr>
            <th>用户</th>
            <th>OpenID（脱敏）</th>
            <th>手机号</th>
            <th style="width: 118px">内容量</th>
            <th style="width: 92px">每日配额</th>
            <th style="width: 150px">最后登录</th>
            <th style="width: 88px">状态</th>
            <th style="width: 86px">操作</th>
          </tr>
        </thead>
        <tbody v-if="!loading">
          <tr v-for="user in list" :key="user.id">
            <td>
              <div class="user-cell">
                <span class="user-avatar" :data-risk="user.riskFlag">{{ user.avatar }}</span>
                <div class="user-info">
                  <p class="user-name">{{ user.nickname }}</p>
                  <p class="user-id mono">UID {{ user.id }}</p>
                </div>
                <span v-if="user.riskFlag >= 2" class="risk-tag">风险</span>
              </div>
            </td>
            <td class="mono dim">{{ user.openidMasked }}</td>
            <td class="mono dim">{{ user.phone }}</td>
            <td>
              <p class="content-count"><span class="numeral">{{ formatNumber(user.diaryCount) }}</span> 篇日记</p>
              <p class="content-sub">{{ formatNumber(user.sessionCount) }} 个时间线</p>
            </td>
            <td class="mono dim">{{ user.aiDailyQuota }}</td>
            <td class="mono cell-time">
              {{ dateOnly(user.lastLoginAt) }}<br /><span class="faint">{{ timeOnly(user.lastLoginAt) }}</span>
            </td>
            <td>
              <StatusPill :text="user.status === 1 ? '正常' : '已禁用'" :tone="user.status === 1 ? 'olive' : 'red'" />
            </td>
            <td>
              <button
                class="btn btn-sm action-btn"
                type="button"
                :disabled="!canManage"
                @click="askToggle(user)"
              >
                {{ user.status === 1 ? '封禁' : '解封' }}
              </button>
            </td>
          </tr>
          <tr v-if="!list.length">
            <td colspan="8">
              <div class="empty">
                <p class="empty-title">没有找到匹配的用户</p>
                <p class="empty-sub">试试更短的昵称关键词，或清空状态筛选。</p>
              </div>
            </td>
          </tr>
        </tbody>
        <tbody v-else>
          <tr v-for="n in 5" :key="n" class="skeleton-row">
            <td colspan="8"><span class="skeleton-bar"></span></td>
          </tr>
        </tbody>
      </table>
    </section>

    <footer class="table-foot reveal reveal-d3">
      <p class="mono tiny">共 {{ total }} 位用户 · 第 {{ page }} / {{ pages }} 页</p>
      <div class="pager">
        <button class="btn btn-sm btn-ghost" :disabled="page <= 1" @click="page--; load()">
          <Icon name="chevronLeft" :size="13" />上一页
        </button>
        <button class="btn btn-sm btn-ghost" :disabled="page >= pages" @click="page++; load()">
          下一页<Icon name="chevronRight" :size="13" />
        </button>
      </div>
    </footer>

    <DialogBox
      v-model="dialog"
      eyebrow="ACCOUNT STATUS"
      :title="nextStatus === 0 ? '封禁该用户？' : '解封该用户？'"
    >
      <div v-if="target" class="dlg-body-inner">
        <div class="dlg-user">
          <span class="user-avatar lg">{{ target.avatar }}</span>
          <div>
            <p class="dlg-name">{{ target.nickname }}</p>
            <p class="mono dim">UID {{ target.id }} · {{ target.openidMasked }}</p>
          </div>
        </div>
        <p class="dlg-desc">
          {{
            nextStatus === 0
              ? '封禁后该用户将被踢下线，所有接口返回 40004「账号被禁用」，日记数据保留。'
              : '解封后用户可重新登录并恢复对话与日记生成。'
          }}
        </p>
        <div class="field">
          <label for="ban-reason">操作原因 / REASON</label>
          <textarea
            id="ban-reason"
            v-model="reason"
            class="textarea"
            rows="3"
            :placeholder="nextStatus === 0 ? '例如：多次发布违规内容，暂停账号 7 天' : '例如：申诉通过，恢复账号使用'"
          ></textarea>
        </div>
      </div>
      <template #footer>
        <button class="btn btn-sm" type="button" @click="dialog = false">取消</button>
        <button
          class="btn btn-sm"
          :class="nextStatus === 0 ? 'btn-vermilion' : 'btn-ink'"
          type="button"
          :disabled="submitting"
          @click="confirmToggle"
        >
          {{ submitting ? '提交中…' : nextStatus === 0 ? '确认封禁' : '确认解封' }}
        </button>
      </template>
    </DialogBox>
  </div>
</template>

<style scoped>
.tiny {
  font-size: 8.5px;
  letter-spacing: 0.14em;
  color: var(--faint);
}

.head-note {
  text-align: right;
  flex: none;
}

.head-num {
  font-size: 40px;
  line-height: 1.05;
  color: var(--vermilion);
}

.tiny-label {
  font-size: 10px;
  color: var(--muted);
}

.filter-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  margin-top: 26px;
  padding: 12px 14px;
  background: var(--card);
}

.search-box {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 1;
  max-width: 520px;
  padding: 0 12px;
  height: 40px;
  border: 1px solid var(--rule);
  background: var(--card-raised);
  color: var(--muted);
  transition: border-color 0.18s ease;
}

.search-box:focus-within {
  border-color: var(--ink);
}

.search-input {
  flex: 1;
  border: 0;
  outline: 0;
  background: transparent;
  font-size: 12.5px;
  min-width: 0;
}

.search-input::placeholder {
  color: var(--faint);
}

.filter-right {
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
  width: 104px;
  padding: 7px 30px 7px 10px;
  font-size: 12px;
}

.role-note {
  display: flex;
  align-items: center;
  gap: 8px;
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

.user-table {
  min-width: 880px;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.user-avatar {
  width: 32px;
  height: 32px;
  flex: none;
  display: grid;
  place-items: center;
  border: 1px solid var(--rule-strong);
  border-radius: 50%;
  font-family: var(--font-display);
  font-size: 14px;
  background: var(--card-raised);
}

.user-avatar[data-risk='2'] {
  border-color: var(--gold);
  color: var(--gold);
}

.user-avatar[data-risk='3'] {
  border-color: var(--vermilion);
  color: var(--vermilion);
}

.user-avatar.lg {
  width: 40px;
  height: 40px;
  font-size: 17px;
}

.user-info {
  min-width: 0;
}

.user-name {
  font-size: 12.5px;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 150px;
}

.user-id {
  margin-top: 3px;
  font-size: 9px;
  color: var(--faint);
  letter-spacing: 0.03em;
}

.risk-tag {
  margin-left: 4px;
  flex: none;
  font-family: var(--font-mono);
  font-size: 8.5px;
  letter-spacing: 0.06em;
  color: var(--vermilion);
  border: 1px solid rgba(192, 74, 44, 0.4);
  padding: 1px 4px;
}

.dim {
  font-size: 10.5px;
  color: var(--muted);
}

.content-count {
  font-size: 10.5px;
  color: var(--ink-soft);
}

.content-count .numeral {
  font-size: 14px;
  color: var(--ink);
  margin-right: 2px;
}

.content-sub {
  margin-top: 3px;
  font-size: 9px;
  color: var(--faint);
}

.cell-time {
  font-size: 10.5px;
  color: var(--ink-soft);
  line-height: 1.5;
}

.faint {
  color: var(--faint);
}

.action-btn {
  min-width: 54px;
  justify-content: center;
  border-color: var(--rule);
  font-size: 11px;
}

tbody tr:hover .action-btn:not(:disabled) {
  border-color: var(--vermilion);
  color: var(--vermilion);
}

.action-btn:disabled {
  opacity: 0.35;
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

/* dialog */
.dlg-body-inner {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.dlg-user {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border: 1px solid var(--rule);
  background: var(--paper);
}

.dlg-name {
  font-family: var(--font-display);
  font-size: 17px;
  letter-spacing: -0.01em;
}

.dlg-user .dim {
  margin-top: 4px;
}

.dlg-desc {
  font-size: 12px;
  line-height: 1.75;
  color: var(--ink-soft);
  padding: 10px 12px;
  background: var(--vermilion-wash);
  border-left: 2px solid var(--vermilion);
}

@media (max-width: 760px) {
  .filter-card {
    flex-direction: column;
    align-items: stretch;
  }
  .search-box {
    max-width: none;
  }
  .filter-right {
    justify-content: space-between;
  }
  .head-note {
    text-align: left;
  }
}
</style>
