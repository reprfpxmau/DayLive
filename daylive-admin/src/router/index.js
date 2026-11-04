import { createRouter, createWebHistory } from 'vue-router'
import { session } from '../api/client'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    name: 'overview',
    component: () => import('../views/DashboardView.vue'),
    meta: { roles: ['admin', 'auditor', 'viewer'] }
  },
  {
    path: '/audit',
    name: 'audit',
    component: () => import('../views/AuditView.vue'),
    meta: { roles: ['admin', 'auditor'] }
  },
  {
    path: '/users',
    name: 'users',
    component: () => import('../views/UsersView.vue'),
    meta: { roles: ['admin', 'auditor'] }
  },
  {
    path: '/config',
    name: 'config',
    component: () => import('../views/ConfigView.vue'),
    meta: { roles: ['admin'] }
  },
  {
    path: '/logs',
    name: 'logs',
    component: () => import('../views/AuditLogsView.vue'),
    meta: { roles: ['admin', 'auditor', 'viewer'] }
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const current = session.read()
  if (!to.meta.public && !current) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.public && current) {
    return { name: 'overview' }
  }
  if (to.meta.roles && current && !to.meta.roles.includes(current.role)) {
    return { name: 'overview' }
  }
  return true
})

export default router
