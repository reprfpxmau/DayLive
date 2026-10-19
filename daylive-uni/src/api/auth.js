/**
 * 认证接口（大纲 6.3 认证模块）
 * 统一走 utils/request，返回拆包后的 data
 */

import { post } from '@/utils/request'

/**
 * 微信 code 换 Token
 */
export function loginByCode(code) {
	return post('/api/auth/login-by-code', { code })
}

/** refresh_token 换新 access_token（request 层已做单飞重试，一般无需业务层调用） */
export function refreshToken(refreshToken) {
	return post('/api/auth/refresh', { refreshToken }, { auth: false })
}

/** 退出登录：access_token 入黑名单 */
export function logout() {
	return post('/api/auth/logout')
}
