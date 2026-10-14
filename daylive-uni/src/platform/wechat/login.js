/**
 * 微信登录适配：code 换 Token / 获取用户资料 / 手机号授权绑定
 */

import * as authApi from '@/api/auth'
import * as userApi from '@/api/user'
import { setTokens } from '@/utils/auth'

/**
 * 微信登录：uni.login 取 code → auth 接口换 Token
 * @returns {Promise<object>} { code, token, refreshToken, user, ... }
 */
export function wxLogin() {
	return new Promise((resolve, reject) => {
		uni.login({
			provider: 'weixin',
			success: async (res) => {
				const code = res && res.code
				if (!code) return reject(new Error('微信登录未返回 code'))
				try {
					const data = await authApi.loginByCode(code)
					if (data && data.token) setTokens(data.token, data.refreshToken, data.expiresIn)
					resolve(Object.assign({ code }, data))
				} catch (e) {
					reject(e)
				}
			},
			fail: reject
		})
	})
}

/**
 * 获取微信用户资料（需用户点击触发；基础库低/用户拒绝时 reject）
 * @returns {Promise<object>} userInfo（nickName / avatarUrl / gender ...）
 */
export function getUserProfile() {
	return new Promise((resolve, reject) => {
		if (typeof uni.getUserProfile !== 'function') {
			return reject(new Error('当前环境不支持 getUserProfile'))
		}
		uni.getUserProfile({
			desc: '用于完善会员资料',
			success: (res) => resolve((res && res.userInfo) || {}),
			fail: reject
		})
	})
}

/**
 * 手机号授权：解析 button open-type="getPhoneNumber" 事件的 detail.code 并绑定
 * @param {object} e 组件事件对象
 */
export function getPhoneNumber(e) {
	const code = e && e.detail && e.detail.code
	if (!code) return Promise.reject(new Error('未获取到手机号授权 code'))
	return userApi.bindPhone(code)
}
