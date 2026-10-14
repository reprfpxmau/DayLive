/**
 * 认证接口（大纲 6.3 认证模块）
 * 统一走 utils/request，返回拆包后的 data
 */

import { post, del } from '@/utils/request'

/**
 * 微信 code 换 Token
 * 命中注销冷静期时后端返回 40005 + data.canRestore=true + restore_deadline（不发 Token）
 */
export function loginByCode(code) {
	return post('/api/auth/login-by-code', { code })
}

/**
 * 注销态验证后撤销注销：凭 code + 用户二次确认标记恢复账号并直接签发 Token
 * @param {object} data { code, confirm }
 */
export function cancelAccountByCode(data) {
	return post('/api/auth/account/cancel-request', data)
}

/** 已登录态撤回注销（deleted 重置为 0） */
export function cancelAccount() {
	return post('/api/auth/account/cancel')
}

/** refresh_token 换新 access_token（request 层已做单飞重试，一般无需业务层调用） */
export function refreshToken(refreshToken) {
	return post('/api/auth/refresh', { refreshToken }, { auth: false })
}

/** 退出登录：access_token 与 refresh_token 同时入黑名单 */
export function logout() {
	return post('/api/auth/logout')
}

/** 账号注销申请：软删除，30 天冷静期 */
export function deleteAccount() {
	return del('/api/auth/account')
}
