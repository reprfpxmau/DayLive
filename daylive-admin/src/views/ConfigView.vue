<script setup>
import { computed, onMounted, ref, reactive } from 'vue'
import { api } from '../api/admin'
import { pushToast } from '../composables/toast'
import StatusPill from '../components/StatusPill.vue'
import Icon from '../components/Icon.vue'
import { actionTone } from '../lib/labels'
import { timeOnly, dateOnly } from '../lib/format'

const loading = ref(true)
const saving = ref(false)
const error = ref('')
const baseline = ref(null)
const recentChanges = ref([])

const form = reactive({
  minSupportVersion: '',
  aiDailyLimit: 50,
  announcement: '',
  reviewAutoBlock: true,
  features: { aiImage: false, voiceInput: true, memoryRecall: true, subscribePush: true }
})

const featureMeta = [
  { key: 'voiceInput', name: '语音输入', note: '小程序端录音 + ASR 转写，关闭后仅保留文字输入' },
  { key: 'memoryRecall', name: '长期记忆召回', note: '混合召回向量与关键词记忆，关闭后 AI 不引用历史画像' },
  { key: 'subscribePush', name: '订阅消息推送', note: '日记生成完成后的服务通知，受微信一次性订阅额度约束' },
  { key: 'aiImage', name: 'AI 配图（灰度）', note: '生成日记时自动配图，仅对白名单用户开放' }
]

const dirty = computed(() => {
  if (!baseline.value) return false
  return JSON.stringify(snapshot()) !== JSON.stringify(baseline.value)
})

function snapshot() {
  return {
    minSupportVersion: form.minSupportVersion,
    aiDailyLimit: Number(form.aiDailyLimit),
    announcement: form.announcement,
    reviewAutoBlock: form.reviewAutoBlock,
    features: { ...form.features }
  }
}

function applyConfig(config) {
  form.minSupportVersion = config.minSupportVersion
  form.aiDailyLimit = config.aiDailyLimit
  form.announcement = config.announcement
  form.reviewAutoBlock = config.reviewAutoBlock
  form.features = { ...form.features, ...config.features }
  baseline.value = JSON.parse(JSON.stringify(snapshot()))
}

async function load() {
  loading.value = true
  try {
    const [config, logs] = await Promise.all([
      api.getConfig(),
      api.logs({ action: 'config_change', pageSize: 4 })
    ])
    applyConfig(config)
    recentChanges.value = logs.list
  } catch (e) {
    pushToast('配置加载失败', 'red', e.message)
  } finally {
    loading.value = false
  }
}

async function save() {
  error.value = ''
  const limit = Number(form.aiDailyLimit)
  if (!Number.isInteger(limit) || limit < 1 || limit > 500) {
    error.value = 'AI 每日配额需为 1–500 之间的整数'
    return
  }
  if (form.minSupportVersion.trim() && !/^\d+\.\d+\.\d+$/.test(form.minSupportVersion.trim())) {
    error.value = '最低支持版本需为 x.y.z 格式，例如 1.4.0'
    return
  }
  if (form.announcement.length > 500) {
    error.value = '公告内容不能超过 500 字'
    return
  }
  saving.value = true
  try {
    await api.saveConfig(snapshot())
    baseline.value = JSON.parse(JSON.stringify(snapshot()))
    pushToast('配置已保存并下发', 'olive', '变更已写入 admin_audit_log')
    const logs = await api.logs({ action: 'config_change', pageSize: 4 })
    recentChanges.value = logs.list
  } catch (e) {
    pushToast('保存失败', 'red', e.message)
  } finally {
    saving.value = false
  }
}

function reset() {
  if (baseline.value) applyConfig(baseline.value)
  error.value = ''
}

onMounted(load)
</script>

<template>
  <div class="page">
    <header class="page-head reveal">
      <div>
        <p class="eyebrow">SYSTEM / 04</p>
        <h1 class="page-title">运行配置</h1>
        <p class="page-sub">功能开关、AI 配额、公告与最低版本均从这里下发。保存后 30 秒内生效，每一条变更都会记录操作人与原因。</p>
      </div>
      <div class="head-state">
        <StatusPill :text="dirty ? '有未保存变更' : '配置已同步'" :tone="dirty ? 'gold' : 'olive'" />
      </div>
    </header>

    <div class="config-layout reveal reveal-d1">
      <div class="config-main">
        <section class="card-flat form-section">
          <div class="section-head">
            <div class="section-title">
              <span class="idx">A</span>
              <h2>版本与配额</h2>
            </div>
            <span class="mono tiny">RUNTIME</span>
          </div>

          <div class="form-grid">
            <div class="field">
              <label for="min-version">最低支持版本 / MIN VERSION</label>
              <input
                id="min-version"
                v-model="form.minSupportVersion"
                class="input mono-input"
                placeholder="1.4.0"
                :disabled="loading"
              />
              <p class="field-hint">低于该版本的小程序请求将返回 40006，引导强制更新。</p>
            </div>
            <div class="field">
              <label for="daily-limit">AI 每日对话配额 / DAILY QUOTA</label>
              <div class="number-wrap">
                <input
                  id="daily-limit"
                  v-model="form.aiDailyLimit"
                  class="input mono-input"
                  type="number"
                  min="1"
                  max="500"
                  :disabled="loading"
                />
                <span class="number-unit">次 / 人 / 日</span>
              </div>
              <p class="field-hint">新用户默认值；已有用户的配额以 user.ai_daily_quota 为准。</p>
            </div>
          </div>

          <div class="switch-row">
            <div class="switch-copy">
              <p class="switch-name">AI 输出自动拦截</p>
              <p class="switch-note">高风险内容命中后直接隐藏，并生成待复核工单；关闭后全部转人工。</p>
            </div>
            <button
              class="switch"
              :class="{ on: form.reviewAutoBlock }"
              type="button"
              role="switch"
              :aria-checked="form.reviewAutoBlock"
              @click="form.reviewAutoBlock = !form.reviewAutoBlock"
            >
              <span class="switch-knob"></span>
              <span class="switch-state">{{ form.reviewAutoBlock ? 'ON' : 'OFF' }}</span>
            </button>
          </div>
        </section>

        <section class="card-flat form-section">
          <div class="section-head">
            <div class="section-title">
              <span class="idx">B</span>
              <h2>功能开关</h2>
            </div>
            <span class="mono tiny">FEATURE FLAGS</span>
          </div>
          <ul class="feature-list">
            <li v-for="f in featureMeta" :key="f.key">
              <div>
                <p class="switch-name">{{ f.name }}</p>
                <p class="switch-note">{{ f.note }}</p>
              </div>
              <button
                class="switch"
                :class="{ on: form.features[f.key] }"
                type="button"
                role="switch"
                :aria-checked="form.features[f.key]"
                @click="form.features[f.key] = !form.features[f.key]"
              >
                <span class="switch-knob"></span>
                <span class="switch-state">{{ form.features[f.key] ? 'ON' : 'OFF' }}</span>
              </button>
            </li>
          </ul>
        </section>

        <section class="card-flat form-section">
          <div class="section-head">
            <div class="section-title">
              <span class="idx">C</span>
              <h2>运营公告</h2>
            </div>
            <span class="mono tiny">ANNOUNCEMENT</span>
          </div>
          <div class="field">
            <label for="announcement">公告内容 / MESSAGE</label>
            <textarea
              id="announcement"
              v-model="form.announcement"
              class="textarea"
              rows="4"
              maxlength="500"
              placeholder="展示在小程序首页顶部，留空则不展示公告。"
            ></textarea>
            <div class="char-row">
              <p class="field-hint">支持纯文本，换行将原样展示。</p>
              <p class="mono tiny">{{ form.announcement.length }} / 500</p>
            </div>
          </div>
          <div v-if="form.announcement" class="announce-preview">
            <p class="preview-label mono">PREVIEW</p>
            <p class="preview-text">{{ form.announcement }}</p>
          </div>
        </section>

        <p v-if="error" class="save-error" role="alert">{{ error }}</p>

        <div class="save-bar card-flat">
          <div class="save-state">
            <span class="state-dot" :class="{ dirty }"></span>
            <p>{{ dirty ? '有变更尚未保存，保存后立即下发。' : '当前配置与已下发版本一致。' }}</p>
          </div>
          <div class="save-btns">
            <button class="btn btn-sm" type="button" :disabled="!dirty || saving" @click="reset">撤销更改</button>
            <button class="btn btn-sm btn-vermilion" type="button" :disabled="!dirty || saving" @click="save">
              {{ saving ? '保存中…' : '保存并下发' }}
            </button>
          </div>
        </div>
      </div>

      <aside class="config-side">
        <section class="card-flat side-card">
          <div class="section-head tight">
            <div class="section-title tight">
              <span class="idx">D</span>
              <h2>生效范围</h2>
            </div>
          </div>
          <ul class="scope-list">
            <li><span class="scope-num">01</span><p>版本拦截作用于所有小程序请求，SSE 连接前即校验。</p></li>
            <li><span class="scope-num">02</span><p>配额修改只影响新注册用户，存量用户需单独调整。</p></li>
            <li><span class="scope-num">03</span><p>功能开关通过配置中心热更新，无需重新发布后端。</p></li>
            <li><span class="scope-num">04</span><p>公告随首页接口返回，缓存 5 分钟。</p></li>
          </ul>
        </section>

        <section class="card-flat side-card">
          <div class="section-head tight">
            <div class="section-title tight">
              <span class="idx">E</span>
              <h2>最近变更</h2>
            </div>
            <RouterLink :to="{ name: 'logs' }" class="side-link">查看日志</RouterLink>
          </div>
          <ul class="change-list">
            <li v-for="log in recentChanges" :key="log.id">
              <div class="change-top">
                <StatusPill :text="log.actionText" :tone="actionTone[log.action] || 'ink'" :dot="false" />
                <span class="mono tiny">{{ dateOnly(log.createdAt) }} {{ timeOnly(log.createdAt) }}</span>
              </div>
              <p class="change-reason">{{ log.reason }}</p>
              <p class="change-by mono">{{ log.adminUsername }} · {{ log.ip }}</p>
            </li>
            <li v-if="!recentChanges.length" class="change-empty">暂无配置变更记录</li>
          </ul>
        </section>

        <p class="side-foot">
          <Icon name="shield" :size="13" />
          配置变更需二次确认，且不可删除审计记录。
        </p>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.tiny {
  font-size: 8.5px;
  letter-spacing: 0.14em;
  color: var(--faint);
}

.head-state {
  flex: none;
}

.config-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 322px;
  gap: 20px;
  margin-top: 26px;
  align-items: start;
}

.config-main {
  display: flex;
  flex-direction: column;
  gap: 18px;
  min-width: 0;
}

.form-section {
  padding: 22px 26px 24px;
  background: var(--card);
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding-bottom: 16px;
  margin-bottom: 20px;
  border-bottom: 1px solid var(--rule-strong);
}

.section-head.tight {
  padding-bottom: 12px;
  margin-bottom: 0;
}

.section-head .section-title {
  margin-bottom: 0;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 22px;
}

.mono-input {
  font-family: var(--font-mono);
  font-size: 13px;
}

.field-hint {
  font-size: 10.5px;
  line-height: 1.55;
  color: var(--muted);
}

.number-wrap {
  position: relative;
  display: flex;
  align-items: center;
}

.number-wrap .input {
  padding-right: 92px;
}

.number-unit {
  position: absolute;
  right: 12px;
  font-family: var(--font-mono);
  font-size: 9.5px;
  color: var(--muted);
  pointer-events: none;
}

.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  margin-top: 22px;
  padding-top: 20px;
  border-top: 1px dashed var(--rule);
}

.switch-copy {
  min-width: 0;
}

.switch-name {
  font-size: 13px;
  font-weight: 500;
}

.switch-note {
  margin-top: 5px;
  font-size: 11px;
  line-height: 1.6;
  color: var(--muted);
}

.switch {
  position: relative;
  flex: none;
  display: flex;
  align-items: center;
  gap: 4px;
  width: 92px;
  height: 30px;
  padding: 3px 8px 3px 3px;
  border: 1px solid var(--rule-strong);
  background: var(--paper-deep);
  cursor: pointer;
  transition: all 0.2s ease;
}

.switch.on {
  background: var(--ink);
  border-color: var(--ink);
  padding: 3px 3px 3px 8px;
}

.switch-knob {
  width: 22px;
  height: 22px;
  flex: none;
  background: var(--card-raised);
  border: 1px solid var(--rule-strong);
  transition: all 0.2s ease;
  order: 1;
}

.switch.on .switch-knob {
  order: 2;
  background: var(--vermilion);
  border-color: var(--vermilion);
}

.switch-state {
  flex: 1;
  font-family: var(--font-mono);
  font-size: 9px;
  letter-spacing: 0.08em;
  color: var(--muted);
  text-align: center;
  order: 2;
}

.switch.on .switch-state {
  order: 1;
  color: #efe7d8;
}

.feature-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.feature-list li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 15px 0;
  border-bottom: 1px dashed var(--rule-soft);
}

.feature-list li:first-child {
  padding-top: 0;
}

.feature-list li:last-child {
  border-bottom: 0;
  padding-bottom: 0;
}

.char-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.announce-preview {
  margin-top: 18px;
  padding: 14px 16px;
  background: var(--paper);
  border-left: 2px solid var(--vermilion);
}

.preview-label {
  font-size: 8.5px;
  letter-spacing: 0.16em;
  color: var(--faint);
}

.preview-text {
  margin-top: 7px;
  font-size: 12px;
  line-height: 1.8;
  color: var(--ink-soft);
  white-space: pre-wrap;
  word-break: break-word;
}

.save-error {
  padding: 10px 14px;
  background: var(--vermilion-wash);
  border-left: 2px solid var(--vermilion);
  color: var(--vermilion-deep);
  font-size: 12px;
}

.save-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 14px 18px;
  background: var(--card-raised);
}

.save-state {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 11.5px;
  color: var(--muted);
}

.state-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--olive);
  flex: none;
}

.state-dot.dirty {
  background: var(--gold);
  box-shadow: 0 0 0 3px var(--gold-wash);
  animation: pulse 1.6s infinite;
}

@keyframes pulse {
  50% {
    opacity: 0.45;
  }
}

.save-btns {
  display: flex;
  gap: 8px;
  flex: none;
}

.config-side {
  display: flex;
  flex-direction: column;
  gap: 18px;
  position: sticky;
  top: 24px;
}

.side-card {
  padding: 18px 20px;
  background: var(--card);
}

.scope-list {
  list-style: none;
  margin: 0;
  padding: 14px 0 0;
}

.scope-list li {
  display: flex;
  gap: 10px;
  padding: 9px 0;
  border-bottom: 1px dashed var(--rule-soft);
}

.scope-list li:last-child {
  border-bottom: 0;
}

.scope-num {
  font-family: var(--font-mono);
  font-size: 9px;
  color: var(--vermilion);
  letter-spacing: 0.06em;
  flex: none;
  padding-top: 2px;
}

.scope-list p {
  font-size: 11px;
  line-height: 1.65;
  color: var(--ink-soft);
}

.side-link {
  font-family: var(--font-mono);
  font-size: 9px;
  letter-spacing: 0.08em;
  color: var(--muted);
  transition: color 0.18s ease;
}

.side-link:hover {
  color: var(--vermilion);
}

.change-list {
  list-style: none;
  margin: 0;
  padding: 10px 0 0;
}

.change-list li {
  padding: 11px 0;
  border-bottom: 1px dashed var(--rule-soft);
}

.change-list li:last-child {
  border-bottom: 0;
}

.change-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.change-reason {
  margin-top: 7px;
  font-size: 11px;
  line-height: 1.6;
  color: var(--ink-soft);
}

.change-by {
  margin-top: 4px;
  font-size: 9px;
  color: var(--faint);
  letter-spacing: 0.03em;
}

.change-empty {
  font-size: 11px;
  color: var(--muted);
  padding: 8px 0;
}

.side-foot {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  font-size: 10.5px;
  line-height: 1.65;
  color: var(--muted);
  padding: 0 2px;
}

@media (max-width: 1180px) {
  .config-layout {
    grid-template-columns: 1fr;
  }
  .config-side {
    position: static;
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .side-foot {
    grid-column: 1 / -1;
  }
}

@media (max-width: 780px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
  .config-side {
    grid-template-columns: 1fr;
  }
  .switch-row,
  .feature-list li {
    align-items: flex-start;
  }
  .save-bar {
    flex-direction: column;
    align-items: stretch;
  }
  .save-btns {
    justify-content: flex-end;
  }
}
</style>

