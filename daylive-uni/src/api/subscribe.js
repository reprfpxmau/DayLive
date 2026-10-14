/**
 * 订阅消息接口（大纲 6.6 订阅消息模块）
 */

import { get, post } from '@/utils/request'

/**
 * 上报订阅授权结果
 * @param {object} data { tmplIds, status, raw }
 */
export function reportAuth(data) {
	return post('/api/subscribe/auth', data)
}

/** 查询订阅剩余额度 */
export function getStatus() {
	return get('/api/subscribe/status')
}
