/**
 * 对话接口（大纲 6.4 对话模块）
 * 单窗口模型：一天一条时间线；sendMessage 走 SSE 流式，其余为普通请求
 */

import { get, post, del } from '@/utils/request'
import { sse } from '@/utils/stream'

/** 获取当天时间线（不存在则后端自动创建） */
export function getToday() {
	return get('/api/chat/today')
}

/** 按日期分页回看历史时间线（只读） */
export function getSessions(params) {
	return get('/api/chat/sessions', params)
}

/** 指定日期的消息列表（分页、按时间倒序、不含已删除） */
export function getMessages(params) {
	return get('/api/chat/messages', params)
}

/** 单条消息详情：断流续传 / ASR 结果轮询 */
export function getMessage(msgId) {
	return get(`/api/chat/messages/${msgId}`)
}

/**
 * 发送消息（SSE 流式）
 * 后端 ChatSendRequest 为 camelCase 字段（msgId/turnId/messageType/mediaUrl）
 * @param {object} data 请求体 { msgId, turnId, content, messageType, mediaUrl }
 * @param {object} handlers { onMeta, onDelta, onDone, onError, onFinish }
 * @returns {{ abort: Function, isFinished: Function }}
 */
export function sendMessage(data, handlers) {
	const d = data || {}
	const body = {
		msgId: d.msgId || d.msg_id,
		turnId: d.turnId || d.turn_id,
		content: d.content,
		messageType: d.messageType || d.message_type || 'text',
		mediaUrl: d.mediaUrl || d.media_url
	}
	return sse(Object.assign({ url: '/api/chat/send', data: body }, handlers || {}))
}

/** 停止当前流式生成（保留已生成片段） */
export function cancel(turnId) {
	return post('/api/chat/cancel', { turnId })
}

/** 清空对话上下文（只清 Redis，不删消息，替代「新建会话」） */
export function resetContext(data) {
	return post('/api/chat/context/reset', data)
}

/** 删除单条消息（返回 needRegenerateDiary） */
export function removeMessage(msgId) {
	return del(`/api/chat/messages/${msgId}`)
}

/** 标记该条不写入日记/摘要/记忆（不删消息） */
export function excludeFromDiary(msgId) {
	return post(`/api/chat/messages/${msgId}/exclude-from-diary`)
}

/** 取消「不进日记」标记，恢复进入日记/摘要/记忆 */
export function includeInDiary(msgId) {
	return post(`/api/chat/messages/${msgId}/include-in-diary`)
}

/** 语音消息 ASR 识别失败时手动重试 */
export function asrRetry(msgId) {
	return post(`/api/chat/messages/${msgId}/asr-retry`)
}
