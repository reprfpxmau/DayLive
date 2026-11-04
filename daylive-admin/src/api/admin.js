import { request, USE_MOCK } from './client'
import { mock } from '@/mock/server'

export * from '@/lib/labels'

function scoped(fn) {
  return (...args) => {
    if (USE_MOCK) return mock[fn](...args)
    return realApi[fn](...args)
  }
}

const realApi = {
  login: (body) => request('/auth/login', { method: 'POST', body }),
  logout: () => request('/auth/logout', { method: 'POST' }),
  stats: (params) => request('/stats', { query: params }),
  tasks: (params) => request('/audit/tasks', { query: params }),
  reports: (params) => request('/audit/reports', { query: params }),
  content: ({ type, id }) => request('/contents', { query: { type, id } }),
  handleTask: (id, body) => request(`/audit/tasks/${id}/handle`, { method: 'POST', body }),
  users: (params) => request('/users', { query: params }),
  setUserStatus: (id, body) => request(`/users/${id}/status`, { method: 'POST', body }),
  getConfig: () => request('/config'),
  saveConfig: (body) => request('/config', { method: 'PUT', body }),
  logs: (params) => request('/audit-logs', { query: params }),
  exportLogs: (body) => request('/audit-logs/export', { method: 'POST', body })
}

export const api = {
  login: scoped('login'),
  logout: scoped('logout'),
  stats: scoped('stats'),
  tasks: scoped('tasks'),
  reports: scoped('reports'),
  content: scoped('content'),
  handleTask: scoped('handleTask'),
  users: scoped('users'),
  setUserStatus: scoped('setUserStatus'),
  getConfig: scoped('getConfig'),
  saveConfig: scoped('saveConfig'),
  logs: scoped('logs'),
  exportLogs: scoped('exportLogs')
}
