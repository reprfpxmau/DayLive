/**
 * 埋点统计：本地缓冲 + 预留上报通道
 * 流式耗时按大纲 6.2「埋点」约定，用 meta/done 帧的 msgId 关联
 */

const MAX_BUFFER = 30
const K_DEVICE_ID = 'device_id'

let buffer = []

/** 取设备标识：小程序无设备 ID 概念，用本地随机串做埋点去重 */
export function deviceId() {
	let id = ''
	try {
		id = uni.getStorageSync('dl_' + K_DEVICE_ID) || ''
	} catch (e) {
		id = ''
	}
	if (!id) {
		id = 'd' + Date.now().toString(36) + Math.random().toString(36).slice(2, 8)
		try {
			uni.setStorageSync('dl_' + K_DEVICE_ID, id)
		} catch (e) {
			/* 存储不可用时降级为内存态 */
		}
	}
	return id
}

/**
 * 记录事件
 * @param {string} event 事件名，如 'chat_send'
 * @param {object} [props] 自定义属性
 */
export function track(event, props) {
	const record = Object.assign(
		{
			event,
			ts: Date.now(),
			deviceId: deviceId()
		},
		props || {}
	)
	buffer.push(record)
	if (buffer.length > MAX_BUFFER) buffer = buffer.slice(-MAX_BUFFER)
	console.log('[track]', record)
	return record
}

/**
 * 流式对话耗时埋点
 * @param {object} o { msgId, firstByteAt, doneAt, cancelled, finishReason }
 */
export function trackStream(o) {
	const total = o.firstByteAt && o.doneAt ? o.doneAt - o.firstByteAt : 0
	return track('chat_stream', {
		msgId: o.msgId,
		ttfb: o.firstByteAt ? o.firstByteAt - (o.startAt || o.firstByteAt) : 0,
		duration: total,
		cancelled: !!o.cancelled,
		finishReason: o.finishReason || ''
	})
}

/** 刷新缓冲（后端埋点接口就绪后在此补一次上报） */
export function flush() {
	if (!buffer.length) return
	const records = buffer
	buffer = []
	// TODO 接入后端埋点接口后改为 request 上报
	console.log('[track:flush]', records.length)
}

export function pending() {
	return buffer.length
}
