/**
 * 认证工具：Token 存取 / 登录态判断 / 失效清理
 * 后端约定 Header 携带 Authorization: Bearer <token>（见大纲第六章通用约定）
 */

import { get, set, remove } from './storage'

const K_TOKEN = 'access_token'
const K_REFRESH = 'refresh_token'
const K_EXPIRE = 'access_expire' // 毫秒时间戳，0 表示不校验

/**
 * 保存登录凭证
 * @param {string} token access_token
 * @param {string} [refreshToken]
 * @param {number} [expiresIn] 有效期（秒）
 */
export function setTokens(token, refreshToken, expiresIn) {
	set(K_TOKEN, token || '')
	set(K_REFRESH, refreshToken || '')
	set(K_EXPIRE, expiresIn ? Date.now() + expiresIn * 1000 : 0)
}

export function getToken() {
	return get(K_TOKEN, '')
}

export function getRefreshToken() {
	return get(K_REFRESH, '')
}

export function clearTokens() {
	remove(K_TOKEN)
	remove(K_REFRESH)
	remove(K_EXPIRE)
}

/**
 * 是否已登录：有 token 且（未记录有效期 或 未过期）
 * 提前 60s 视为过期，避免边界请求失败
 */
export function isLogin() {
	const token = getToken()
	if (!token) return false
	const expire = get(K_EXPIRE, 0)
	return !expire || Date.now() < expire - 60 * 1000
}

export function isExpired() {
	const expire = get(K_EXPIRE, 0)
	return !!expire && Date.now() >= expire
}

/** Token 失效统一处理：清凭证 + 广播登录失效事件，由页面决定是否跳登录页 */
export function invalidate(reason) {
	clearTokens()
	uni.$emit('auth:required', { reason: reason || 'expired' })
}
