/**
 * 对话状态：当天时间线 / 消息列表 / 流式生成
 * 流式发送用 createDeltaAccumulator 拼接增量，onDone 落地并记录耗时埋点
 */

import { defineStore } from 'pinia'
import * as chatApi from '@/api/chat'
import { createDeltaAccumulator } from '@/utils/ai'
import { today as todayDate } from '@/utils/date'
import { track, trackStream } from '@/utils/track'

// 当前流式任务（模块级单例，避免把 RequestTask 放进 state 造成响应式开销）
let currentTask = null
let currentTurnId = ''

/** 判断消息是否命中某 id（兼容 id / msgId 两种字段命名） */
function isSameMsg(m, id) {
	return m && (m.id === id || m.msgId === id)
}

/** 服务端字段 → 组件字段：assistant→ai、生成状态过滤占位、时间格式化 */
function normalizeMessage(m) {
	return {
		id: m.id,
		msgId: m.msgId || m.id,
		role: m.role === 'assistant' ? 'ai' : m.role === 'system' ? 'ai' : 'user',
		content: m.content || m.asrText || '',
		time: m.createdAt ? String(m.createdAt).slice(11, 16) : ''
	}
}

export const useChatStore = defineStore('chat', {
	state: () => ({
		list: [],
		today: null,
		belongDate: todayDate(),
		streaming: false,
		currentMsgId: '',
		contextCleared: false
	}),
	getters: {
		isStreaming: (s) => s.streaming
	},
	actions: {
		/** 加载当天时间线（不存在则后端自动创建） */
		async loadToday() {
			const data = await chatApi.getToday()
			this.today = data
			this.belongDate = (data && data.belongDate) || todayDate()
			this.list = (data && data.messages) || []
			return data
		},
		/** 按日期加载历史消息（文档参数名为 belongDate） */
		async loadMessages(date) {
			const data = await chatApi.getMessages({ belongDate: date || this.belongDate, pageNum: 1, pageSize: 20 })
			const list = (data && data.list) || data || []
			this.list = (Array.isArray(list) ? list : []).map(normalizeMessage).reverse()
			return this.list
		},
		/** 历史时间线列表（只返回归属日期早于今天的会话） */
		async loadSessions(params) {
			const data = await chatApi.getSessions(params || { pageNum: 1, pageSize: 20 })
			return (data && data.list) || []
		},
		/**
		 * 发送消息（SSE 流式）
		 * @param {string} text 文本内容
		 * @param {object} [opts] { msgId, turnId, messageType, mediaUrl, onMeta, onDelta, onDone, onError, onFinish }
		 * @returns {{ abort: Function, isFinished: Function }}
		 */
		send(text, opts) {
			const o = opts || {}
			const startedAt = Date.now()
			const acc = createDeltaAccumulator()
			let firstByteAt = 0
			let msgId = o.msgId || ''

			this.streaming = true
			this.contextCleared = false

			currentTask = chatApi.sendMessage(
				{
					msgId,
					turnId: o.turnId,
					content: text,
					messageType: o.messageType || 'text',
					mediaUrl: o.mediaUrl
				},
				{
					onMeta: (meta) => {
						msgId = meta.msgId || msgId
						currentTurnId = meta.turnId || ''
						this.currentMsgId = msgId
						if (meta.belongDate) this.belongDate = meta.belongDate
						if (o.onMeta) o.onMeta(meta)
					},
					onDelta: (delta) => {
						if (!firstByteAt) firstByteAt = Date.now()
						acc.push(delta)
						if (o.onDelta) o.onDelta(delta, acc.content)
					},
					onDone: (done) => {
						this.streaming = false
						trackStream({
							msgId,
							startAt: startedAt,
							firstByteAt,
							doneAt: Date.now(),
							cancelled: false,
							finishReason: done && done.finishReason
						})
						if (o.onDone) o.onDone(done, acc.content)
					},
					onError: (err, raw) => {
						this.streaming = false
						track('chat_error', { msgId, code: err && err.code })
						if (o.onError) o.onError(err, raw)
					},
					onFinish: () => {
						this.streaming = false
						this.currentMsgId = ''
						currentTurnId = ''
						currentTask = null
						if (o.onFinish) o.onFinish()
					}
				}
			)
			return currentTask
		},
		/** 停止生成：先通知服务端 cancel，再 abort 连接（双保险） */
		async stop() {
			const turnId = currentTurnId
			this.streaming = false
			if (turnId) {
				try {
					await chatApi.cancel(turnId)
				} catch (e) {
					/* 忽略：即使 cancel 接口失败，abort 也能终止本端接收 */
				}
			}
			if (currentTask && !currentTask.isFinished()) currentTask.abort()
			currentTask = null
			this.currentMsgId = ''
			currentTurnId = ''
		},
		/** 删除消息 */
		async removeMessage(msgId) {
			const res = await chatApi.removeMessage(msgId)
			this.list = this.list.filter((m) => !isSameMsg(m, msgId))
			return res
		},
		/** 标记不进日记（保留消息） */
		async excludeFromDiary(msgId) {
			const res = await chatApi.excludeFromDiary(msgId)
			this.list.forEach((m) => {
				if (isSameMsg(m, msgId)) m.excludedFromDiary = true
			})
			return res
		},
		/** 取消「不进日记」标记 */
		async includeInDiary(msgId) {
			const res = await chatApi.includeInDiary(msgId)
			this.list.forEach((m) => {
				if (isSameMsg(m, msgId)) m.excludedFromDiary = false
			})
			return res
		},
		/** 清空对话上下文（不删消息） */
		async resetContext(data) {
			const res = await chatApi.resetContext(data)
			this.contextCleared = true
			return res
		}
	}
})
