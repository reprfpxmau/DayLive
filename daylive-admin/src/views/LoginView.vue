<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api/admin'
import { session } from '../api/client'
import { pushToast } from '../composables/toast'

const router = useRouter()
const route = useRoute()

const form = reactive({ username: 'admin', password: 'admin123' })
const loading = ref(false)
const error = ref('')

const demoAccounts = [
  { key: 'admin', label: '管理员', user: 'admin', pass: 'admin123', note: '全量权限' },
  { key: 'auditor', label: '审核员', user: 'auditor', pass: 'audit123', note: '内容治理' },
  { key: 'viewer', label: '观察员', user: 'viewer', pass: 'view123', note: '只读报表' }
]

function fill(account) {
  form.username = account.user
  form.password = account.pass
  error.value = ''
}

async function submit() {
  if (loading.value) return
  error.value = ''
  if (!form.username.trim() || !form.password) {
    error.value = '请输入账号与密码'
    return
  }
  loading.value = true
  try {
    const res = await api.login({ username: form.username.trim(), password: form.password })
    session.write({
      accessToken: res.access_token,
      role: res.role,
      username: res.username,
      loginAt: new Date().toISOString()
    })
    pushToast('登录成功，欢迎回到运营台账', 'olive', `${res.username} · ${res.role}`)
    router.push(route.query.redirect || '/')
  } catch (e) {
    error.value = e.message || '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login">
    <section class="brand-panel">
      <div class="brand-top">
        <div class="brand-mark">日</div>
        <div class="brand-wordmark">
          <span>DayLive</span>
          <span class="brand-wordmark-sub">AI DIARY · OPERATIONS</span>
        </div>
      </div>

      <div class="brand-hero">
        <p class="brand-eyebrow">EST. 2026 · 内部运营系统</p>
        <h1 class="brand-title">
          把每一天，<br />
          写成<span class="accent">可回看</span>的台账。
        </h1>
        <p class="brand-desc">
          用户在小程序里记录生活，我们在这里守护内容、账号与系统节奏。
          每一次复核、每一条配置，都留痕可追溯。
        </p>
      </div>

      <div class="brand-columns">
        <div>
          <p class="col-idx">01</p>
          <p class="col-name">内容治理</p>
          <p class="col-note">AI 输出复审 / 用户举报 / 人工抽检</p>
        </div>
        <div>
          <p class="col-idx">02</p>
          <p class="col-name">运营节奏</p>
          <p class="col-note">DAU / 日记生成 / AI 成本</p>
        </div>
        <div>
          <p class="col-idx">03</p>
          <p class="col-name">合规追溯</p>
          <p class="col-note">全量审计日志，留存 ≥ 6 个月</p>
        </div>
      </div>

      <p class="brand-foot mono">DAYLIVE CONSOLE · V0.1 · INTERNAL ONLY</p>

      <div class="brand-seal" aria-hidden="true">
        <span>运营</span>
        <span>台账</span>
      </div>
      <p class="brand-vertical" aria-hidden="true">记录 · 审核 · 追溯</p>
    </section>

    <section class="form-panel">
      <div class="form-inner">
        <div class="form-head reveal">
          <p class="eyebrow">ADMIN CONSOLE / 内部系统</p>
          <h2 class="form-title">登录运营台账</h2>
          <p class="form-sub">独立 JWT · IP 白名单 · 全量审计。请使用分配给你的后台账号，小程序账号无法登录。</p>
        </div>

        <form class="login-form reveal reveal-d1" @submit.prevent="submit">
          <div class="field">
            <label for="username">账号 / Username</label>
            <input
              id="username"
              v-model="form.username"
              class="input login-input"
              autocomplete="username"
              placeholder="例如 admin"
              spellcheck="false"
            />
          </div>
          <div class="field">
            <label for="password">密码 / Password</label>
            <input
              id="password"
              v-model="form.password"
              class="input login-input"
              type="password"
              autocomplete="current-password"
              placeholder="••••••••"
            />
          </div>

          <p v-if="error" class="login-error" role="alert">
            <span class="err-mark">!</span>{{ error }}
          </p>

          <button class="btn btn-ink login-submit" type="submit" :disabled="loading">
            <span v-if="!loading">进入运营台账</span>
            <span v-else class="loading-text">正在验证<span class="dots"><i>.</i><i>.</i><i>.</i></span></span>
          </button>
        </form>

        <div class="demo reveal reveal-d2">
          <p class="demo-label">演示账号 · 点击填充</p>
          <div class="demo-grid">
            <button v-for="acc in demoAccounts" :key="acc.key" type="button" class="demo-card" @click="fill(acc)">
              <span class="demo-role">{{ acc.label }}</span>
              <span class="demo-cred mono">{{ acc.user }} / {{ acc.pass }}</span>
              <span class="demo-note">{{ acc.note }}</span>
            </button>
          </div>
        </div>

        <p class="form-foot mono reveal reveal-d3">
          仅限授权人员访问 · 所有操作均记录于 admin_audit_log
        </p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.08fr 1fr;
  background: var(--paper);
}

/* ---------------- brand panel ---------------- */
.brand-panel {
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  padding: 42px 52px 38px;
  color: #efe7d8;
  background-color: #151310;
  background-image:
    radial-gradient(560px 420px at 100% 0%, rgba(192, 74, 44, 0.24), transparent 68%),
    radial-gradient(420px 420px at 0% 100%, rgba(91, 106, 74, 0.18), transparent 70%),
    repeating-linear-gradient(0deg, rgba(238, 231, 216, 0.028) 0 1px, transparent 1px 5px);
}

.brand-panel::after {
  content: '';
  position: absolute;
  inset: 18px;
  border: 1px solid rgba(238, 231, 216, 0.12);
  pointer-events: none;
}

.brand-top {
  display: flex;
  align-items: center;
  gap: 14px;
  position: relative;
  z-index: 1;
}

.brand-mark {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  font-family: var(--font-display);
  font-size: 19px;
  background: var(--vermilion);
  color: #fff8f1;
  box-shadow: inset 0 0 0 2px rgba(255, 248, 241, 0.22);
  transform: rotate(-2deg);
}

.brand-wordmark {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.brand-wordmark span {
  font-family: var(--font-display);
  font-size: 20px;
  letter-spacing: -0.01em;
}

.brand-wordmark-sub {
  font-family: var(--font-mono) !important;
  font-size: 8.5px !important;
  letter-spacing: 0.16em !important;
  color: rgba(238, 231, 216, 0.44);
}

.brand-hero {
  position: relative;
  z-index: 1;
  margin-top: auto;
  padding-top: 64px;
}

.brand-eyebrow {
  font-family: var(--font-mono);
  font-size: 10px;
  letter-spacing: 0.2em;
  color: rgba(238, 231, 216, 0.44);
}

.brand-title {
  margin-top: 22px;
  font-family: var(--font-display);
  font-size: clamp(40px, 4.8vw, 64px);
  font-weight: 500;
  line-height: 1.12;
  letter-spacing: -0.03em;
  animation: rise 0.8s cubic-bezier(0.22, 0.8, 0.24, 1) both;
}

.accent {
  font-style: italic;
  color: #e8896a;
}

.brand-desc {
  max-width: 420px;
  margin-top: 24px;
  font-size: 13px;
  line-height: 1.85;
  color: rgba(238, 231, 216, 0.62);
  animation: rise 0.8s 0.1s cubic-bezier(0.22, 0.8, 0.24, 1) both;
}

.brand-columns {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  margin-top: 52px;
  padding-top: 22px;
  border-top: 1px solid rgba(238, 231, 216, 0.16);
  animation: rise 0.8s 0.18s cubic-bezier(0.22, 0.8, 0.24, 1) both;
}

.col-idx {
  font-family: var(--font-mono);
  font-size: 9px;
  letter-spacing: 0.14em;
  color: var(--vermilion);
}

.col-name {
  margin-top: 8px;
  font-family: var(--font-display);
  font-size: 16px;
  letter-spacing: 0.01em;
}

.col-note {
  margin-top: 6px;
  font-size: 10.5px;
  line-height: 1.6;
  color: rgba(238, 231, 216, 0.45);
}

.brand-foot {
  position: relative;
  z-index: 1;
  margin-top: auto;
  padding-top: 40px;
  font-size: 8.5px;
  letter-spacing: 0.16em;
  color: rgba(238, 231, 216, 0.3);
}

.brand-seal {
  position: absolute;
  top: 150px;
  right: 46px;
  width: 84px;
  height: 84px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  border: 2px solid rgba(192, 74, 44, 0.55);
  color: rgba(232, 137, 106, 0.85);
  font-family: var(--font-display);
  font-size: 15px;
  line-height: 1.15;
  transform: rotate(8deg);
  opacity: 0.85;
  animation: fade 1s 0.4s both;
}

.brand-seal::after {
  content: '';
  position: absolute;
  inset: 5px;
  border: 1px solid rgba(192, 74, 44, 0.3);
}

.brand-vertical {
  position: absolute;
  right: 20px;
  top: 300px;
  writing-mode: vertical-rl;
  font-family: var(--font-display);
  font-size: 13px;
  letter-spacing: 0.4em;
  color: rgba(238, 231, 216, 0.28);
  animation: fade 1s 0.5s both;
}

/* ---------------- form panel ---------------- */
.form-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 56px;
  position: relative;
}

.form-panel::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(90deg, rgba(25, 23, 19, 0.045) 1px, transparent 1px);
  background-size: 25% 100%;
  opacity: 0.5;
  pointer-events: none;
}

.form-inner {
  position: relative;
  width: min(380px, 100%);
}

.form-head .eyebrow {
  color: var(--vermilion);
}

.form-title {
  margin-top: 14px;
  font-family: var(--font-display);
  font-size: clamp(32px, 3vw, 40px);
  font-weight: 500;
  letter-spacing: -0.025em;
  line-height: 1.1;
}

.form-title::after {
  content: '';
  display: block;
  width: 48px;
  height: 2px;
  margin-top: 18px;
  background: var(--vermilion);
}

.form-sub {
  margin-top: 16px;
  font-size: 12.5px;
  line-height: 1.75;
  color: var(--ink-soft);
}

.login-form {
  margin-top: 34px;
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.login-input {
  height: 46px;
  font-family: var(--font-mono);
  font-size: 13px;
  background: rgba(255, 253, 247, 0.5);
  border-color: var(--rule-strong);
  border-radius: 1px;
}

.login-input:focus {
  border-color: var(--vermilion);
  box-shadow: 0 0 0 3px var(--vermilion-wash);
}

.login-error {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--vermilion-deep);
  background: var(--vermilion-wash);
  border-left: 2px solid var(--vermilion);
  padding: 9px 12px;
  animation: rise 0.3s ease both;
}

.err-mark {
  font-family: var(--font-display);
  font-size: 13px;
}

.login-submit {
  height: 46px;
  justify-content: center;
  letter-spacing: 0.06em;
  font-size: 13px;
  margin-top: 4px;
}

.loading-text {
  display: inline-flex;
  align-items: center;
}

.dots i {
  font-style: normal;
  animation: blink 1.2s infinite;
}
.dots i:nth-child(2) {
  animation-delay: 0.2s;
}
.dots i:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes blink {
  0%, 60%, 100% { opacity: 0.25; }
  30% { opacity: 1; }
}

.demo {
  margin-top: 34px;
  padding-top: 20px;
  border-top: 1px dashed var(--rule-strong);
}

.demo-label {
  font-family: var(--font-mono);
  font-size: 9.5px;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--muted);
}

.demo-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-top: 12px;
}

.demo-card {
  text-align: left;
  padding: 10px 10px 9px;
  background: transparent;
  border: 1px solid var(--rule);
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 4px;
  transition: all 0.18s ease;
}

.demo-card:hover {
  border-color: var(--ink);
  background: var(--card);
  transform: translateY(-1px);
}

.demo-role {
  font-size: 11.5px;
  font-weight: 500;
}

.demo-cred {
  font-size: 9px;
  color: var(--muted);
  letter-spacing: 0.01em;
}

.demo-note {
  font-size: 9.5px;
  color: var(--faint);
}

.form-foot {
  margin-top: 28px;
  font-size: 9px;
  letter-spacing: 0.06em;
  color: var(--faint);
  text-align: center;
}

@media (max-width: 960px) {
  .login {
    grid-template-columns: 1fr;
  }

  .brand-panel {
    padding: 30px 28px 34px;
    min-height: 380px;
  }

  .brand-hero {
    padding-top: 46px;
  }

  .brand-title {
    font-size: 38px;
  }

  .brand-seal,
  .brand-vertical {
    display: none;
  }

  .brand-columns {
    margin-top: 36px;
  }

  .form-panel {
    padding: 40px 28px 56px;
  }

  .form-inner {
    width: 100%;
  }
}
</style>
