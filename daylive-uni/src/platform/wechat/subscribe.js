/**
 * 订阅消息适配：请求授权 → 上报结果 → 额度查询
 */

import * as subscribeApi from '@/api/subscribe'

/** 上报授权结果（失败只告警，不影响主流程） */
function report(tmplIds, res, rejected) {
	const status = {}
	;(tmplIds || []).forEach((id) => {
		status[id] = !rejected && res && res[id] === 'accept' ? 'accept' : 'reject'
	})
	subscribeApi
		.reportAuth({ tmplIds: tmplIds || [], status, raw: res })
		.catch((e) => console.warn('[subscribe] 授权结果上报失败', e))
}

/**
 * 请求订阅授权（uni.requestSubscribeMessage）
 * 需在用户点击事件中调用
 * @param {string[]} tmplIds 模板 id 列表
 * @returns {Promise<object>} 授权结果
 */
export function requestSubscribe(tmplIds) {
	return new Promise((resolve, reject) => {
		if (typeof uni.requestSubscribeMessage !== 'function') {
			return reject(new Error('当前环境不支持订阅消息'))
		}
		uni.requestSubscribeMessage({
			tmplIds: tmplIds || [],
			success: (res) => {
				report(tmplIds, res, false)
				resolve(res)
			},
			fail: (err) => {
				report(tmplIds, { errMsg: (err && err.errMsg) || 'fail' }, true)
				reject(err)
			}
		})
	})
}

/** 查询订阅剩余额度 */
export function checkQuota() {
	return subscribeApi.getStatus()
}
