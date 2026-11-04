<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from './Icon.vue'
import { session } from '../api/client'
import { api } from '../api/admin'
import { pushToast } from '../composables/toast'

const route = useRoute()
const router = useRouter()

const current = computed(() => session.read() || { username: '—', role: 'viewer' })

const roleMeta = {
  admin: { text: '管理员', note: '全量权限' },
  auditor: { text: '审核员', note: '内容与账号' },
  viewer: { text: '观察员', note: '只读视图' }
}

const nav = [
  {
    group: '工作台',
    items: [{ id: 'overview', name: 'overview', label: '运营总览', icon: 'overview', roles: ['admin', 'auditor', 'viewer'] }]
  },
  {
    group: '内容治理',
    items: [
      { id: 'audit', name: 'audit', label: '审核队列', icon: 'shield', roles: ['admin', 'auditor'], badge: true },
      { id: 'users', name: 'users', label: '用户管理', icon: 'users', roles: ['admin', 'auditor'] }
    ]
  },
  {
    group: '系统',
    items: [
      { id: 'config', name: 'config', label: '运行配置', icon: 'sliders', roles: ['admin'] },
      { id: 'logs', name: 'logs', label: '审计日志', icon: 'scroll', roles: ['admin', 'auditor', 'viewer'] }
    ]
  }
]

const visibleNav = computed(() =>
  nav.map((g) => ({
    ...g,
    items: g.items.filter((i) => i.roles.includes(current.value.role))
  })).filter((g) => g.items.length)
)

const todayStamp = computed(() => {
  const d = new Date()
  return `${d.getFullYear()} / ${String(d.getMonth() + 1).padStart(2, '0')} / ${String(d.getDate()).padStart(2, '0')}`
})

const initials = computed(() => (current.value.username || 'A').slice(0, 2).toUpperCase())

async function logout() {
  try {
    await api.logout()
  } catch {
    /* logout is idempotent */
  }
  session.clear()
  pushToast('已退出运营台账', 'ink', 'Token 已加入黑名单')
  router.push('/login')
}
</script>

<template>
  <div class="shell">
    <aside class="rail">
      <div class="brand">
        <div class="brand-seal">日</div>
        <div class="brand-type">
          <p class="brand-name">DayLive</p>
          <p class="brand-sub">运营台账 · CONSOLE</p>
        </div>
      </div>

      <div class="rail-stamp">
        <span>{{ todayStamp }}</span>
        <span class="rail-stamp-no">No. 0042</span>
      </div>

      <nav class="rail-nav" aria-label="后台导航">
        <div v-for="group in visibleNav" :key="group.group" class="nav-group">
          <p class="nav-group-label">{{ group.group }}</p>
          <RouterLink
            v-for="item in group.items"
            :key="item.id"
            :to="{ name: item.name }"
            class="nav-item"
            :class="{ active: route.name === item.name }"
          >
            <Icon :name="item.icon" :size="15" />
            <span class="nav-text">{{ item.label }}</span>
            <span class="nav-mark" aria-hidden="true"></span>
          </RouterLink>
        </div>
      </nav>

      <div class="rail-foot">
        <div class="identity">
          <span class="avatar">{{ initials }}</span>
          <div class="identity-text">
            <p class="identity-name">{{ current.username }}</p>
            <p class="identity-role">{{ roleMeta[current.role]?.text }} · {{ roleMeta[current.role]?.note }}</p>
          </div>
        </div>
        <button class="logout" type="button" @click="logout">
          <Icon name="logout" :size="14" />
          <span>退出登录</span>
        </button>
        <p class="rail-env">内网环境 · admin.daylive.internal</p>
      </div>
    </aside>

    <main class="shell-main">
      <div class="grid-lines" aria-hidden="true"></div>
      <RouterView v-slot="{ Component }">
        <Transition name="page" mode="out-in">
          <component :is="Component" :key="route.path" />
        </Transition>
      </RouterView>
    </main>
  </div>
</template>

<style scoped>
.shell {
  display: flex;
  min-height: 100vh;
}

.rail {
  position: fixed;
  inset: 0 auto 0 0;
  width: var(--rail-width);
  height: 100vh;
  z-index: 20;
  display: flex;
  flex-direction: column;
  padding: 26px 20px 20px;
  color: #eee7d8;
  background-color: #151310;
  background-image:
    radial-gradient(320px 240px at 110% -5%, rgba(192, 74, 44, 0.22), transparent 70%),
    repeating-linear-gradient(90deg, rgba(238, 231, 216, 0.035) 0 1px, transparent 1px 8px);
  border-right: 1px solid rgba(25, 23, 19, 0.5);
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: 18px;
  border-bottom: 1px solid rgba(238, 231, 216, 0.16);
}

.brand-seal {
  width: 40px;
  height: 40px;
  flex: none;
  display: grid;
  place-items: center;
  font-family: var(--font-display);
  font-size: 20px;
  color: #f6efe3;
  background: var(--vermilion);
  border-radius: 2px;
  box-shadow: inset 0 0 0 2px rgba(246, 239, 227, 0.22);
  transform: rotate(-2deg);
}

.brand-name {
  font-family: var(--font-display);
  font-size: 21px;
  font-weight: 500;
  letter-spacing: -0.02em;
  line-height: 1;
}

.brand-sub {
  margin-top: 6px;
  font-family: var(--font-mono);
  font-size: 9px;
  letter-spacing: 0.13em;
  color: rgba(238, 231, 216, 0.55);
}

.rail-stamp {
  display: flex;
  justify-content: space-between;
  margin: 14px 2px 6px;
  font-family: var(--font-mono);
  font-size: 9.5px;
  letter-spacing: 0.1em;
  color: rgba(238, 231, 216, 0.42);
}

.rail-stamp-no {
  color: rgba(238, 231, 216, 0.28);
}

.rail-nav {
  flex: 1;
  margin-top: 14px;
  overflow-y: auto;
}

.nav-group {
  margin-bottom: 22px;
}

.nav-group-label {
  margin: 0 2px 8px;
  font-family: var(--font-mono);
  font-size: 9px;
  letter-spacing: 0.2em;
  color: rgba(238, 231, 216, 0.38);
}

.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 10px 10px 12px;
  margin-bottom: 2px;
  color: rgba(238, 231, 216, 0.62);
  font-size: 12.5px;
  letter-spacing: 0.02em;
  border-left: 2px solid transparent;
  transition: color 0.18s ease, background 0.18s ease, border-color 0.18s ease;
}

.nav-item:hover {
  color: #f4ede0;
  background: rgba(238, 231, 216, 0.05);
}

.nav-item.active {
  color: #fbf5ea;
  border-left-color: var(--vermilion);
  background: linear-gradient(90deg, rgba(192, 74, 44, 0.16), transparent 80%);
}

.nav-item.active .nav-mark {
  opacity: 1;
}

.nav-mark {
  margin-left: auto;
  width: 5px;
  height: 5px;
  background: var(--vermilion);
  opacity: 0;
  transition: opacity 0.18s ease;
  transform: rotate(45deg);
}

.rail-foot {
  margin-top: auto;
  padding-top: 16px;
  border-top: 1px solid rgba(238, 231, 216, 0.16);
}

.identity {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 4px 2px 12px;
}

.avatar {
  width: 30px;
  height: 30px;
  flex: none;
  display: grid;
  place-items: center;
  border: 1px solid rgba(238, 231, 216, 0.3);
  border-radius: 50%;
  font-family: var(--font-mono);
  font-size: 10px;
  letter-spacing: 0.06em;
  color: #f4ede0;
}

.identity-name {
  font-size: 12.5px;
  font-weight: 500;
}

.identity-role {
  margin-top: 3px;
  font-family: var(--font-mono);
  font-size: 9px;
  letter-spacing: 0.06em;
  color: rgba(238, 231, 216, 0.45);
}

.logout {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  height: 32px;
  border: 1px solid rgba(238, 231, 216, 0.24);
  background: transparent;
  color: rgba(238, 231, 216, 0.7);
  font-size: 11.5px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.logout:hover {
  background: rgba(192, 74, 44, 0.18);
  border-color: rgba(192, 74, 44, 0.5);
  color: #fbf5ea;
}

.rail-env {
  margin-top: 12px;
  font-family: var(--font-mono);
  font-size: 8.5px;
  letter-spacing: 0.04em;
  color: rgba(238, 231, 216, 0.3);
}

.shell-main {
  position: relative;
  margin-left: var(--rail-width);
  flex: 1;
  min-width: 0;
}

.page-enter-active,
.page-leave-active {
  transition: opacity 0.24s ease, transform 0.24s ease;
}
.page-enter-from {
  opacity: 0;
  transform: translateY(8px);
}
.page-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

@media (max-width: 960px) {
  .shell {
    display: block;
  }

  .rail {
    position: static;
    width: 100%;
    height: auto;
    padding: 14px 16px 10px;
    border-right: 0;
    border-bottom: 1px solid rgba(25, 23, 19, 0.4);
  }

  .brand {
    padding-bottom: 10px;
  }

  .brand-name {
    font-size: 18px;
  }

  .rail-stamp,
  .rail-foot,
  .nav-group-label {
    display: none;
  }

  .rail-nav {
    display: flex;
    gap: 4px;
    margin-top: 8px;
    overflow-x: auto;
  }

  .nav-group {
    display: flex;
    gap: 4px;
    margin: 0;
  }

  .nav-item {
    white-space: nowrap;
    padding: 7px 9px;
    border-left: 0;
    border-bottom: 2px solid transparent;
    font-size: 11.5px;
    gap: 7px;
  }

  .nav-item.active {
    border-bottom-color: var(--vermilion);
    background: rgba(192, 74, 44, 0.12);
  }

  .nav-mark {
    display: none;
  }

  .shell-main {
    margin-left: 0;
  }
}
</style>
