/**
 * 隐私合规：微信隐私授权状态查询 / 主动拉起授权 / 协议同意版本记录
 * 对应注册的隐私协议接口与 PrivacyModal（大纲 5 隐私合规）
 */

import { get, set } from './storage'

/** 当前隐私协议版本；升级此常量即会要求用户重新同意 */
export const PRIVACY_VERSION = '1.0.0'

const K_AGREED = 'privacy_agreed_version'

/**
 * 查询隐私授权状态
 * 优先使用 uni.getPrivacySetting，低版本基础库不可用时降级为「无需授权」
 * @returns {Promise<{needAuthorization:boolean}>}
 */
export function getPrivacySetting() {
	return new Promise((resolve) => {
		if (typeof uni.getPrivacySetting === 'function') {
			uni.getPrivacySetting({
				success: (res) => resolve(res || { needAuthorization: false }),
				fail: () => resolve({ needAuthorization: false })
			})
			return
		}
		resolve({ needAuthorization: false })
	})
}

/**
 * 主动拉起隐私授权弹窗（触发隐私协议变更弹窗）
 * @returns {Promise<boolean>} 用户是否同意
 */
export function requirePrivacyAuthorize() {
	return new Promise((resolve) => {
		if (typeof uni.requirePrivacyAuthorize === 'function') {
			uni.requirePrivacyAuthorize({
				success: () => resolve(true),
				fail: () => resolve(false)
			})
			return
		}
		resolve(true) // 不支持该能力的端视为已同意
	})
}

/**
 * 用户是否已同意指定版本的协议
 * @param {string} [version] 不传则校验当前 PRIVACY_VERSION
 */
export function hasAgreed(version) {
	const v = version || PRIVACY_VERSION
	return get(K_AGREED, '') === v
}

/** 记录用户已同意的协议版本 */
export function agree(version) {
	set(K_AGREED, version || PRIVACY_VERSION)
}

/** 是否需要重新同意（协议版本升级或从未同意） */
export function needsReAgree(version) {
	return !hasAgreed(version)
}
