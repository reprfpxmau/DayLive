/**
 * AI 相关工具：增量片段拼接 / finishReason 文案 / AIGC 标识
 * 契约见大纲 6.2「SSE 事件契约」
 */

/** AI 生成内容标识文案（合规要求，有 AIGC 内容的界面必须展示） */
export const AIGC_LABEL = '内容由 AI 生成'

/** finishReason → 收尾提示（空串表示正常结束、无需提示） */
export const FINISH_REASONS = {
	stop: '',
	length: '内容较长被截断',
	timeout: '响应超时，内容可能不完整',
	cancelled: '已停止生成'
}

export function finishText(reason) {
	return FINISH_REASONS[reason] || ''
}

/**
 * 增量片段累积器
 * delta 是「增量」而非全量，且带 seq 用于检测丢帧/乱序
 */
export function createDeltaAccumulator() {
	let content = ''
	let lastSeq = -1 // seq 从 0 开始，初值必须小于 0，否则首帧会被判为「重放」丢掉
	let dropped = 0
	return {
		/** @returns {string} 当前完整文本 */
		push(delta) {
			if (!delta || typeof delta.text !== 'string') return content
			if (typeof delta.seq === 'number') {
				if (delta.seq <= lastSeq) return content // 重放/乱序帧：忽略
				if (delta.seq > lastSeq + 1) dropped += delta.seq - lastSeq - 1
				lastSeq = delta.seq
			}
			content += delta.text
			return content
		},
		get content() {
			return content
		},
		get lost() {
			return dropped
		},
		reset() {
			content = ''
			lastSeq = 0
			dropped = 0
		}
	}
}

/** 断流续传的退避间隔：1s → 3s → 5s，最多 30s（大纲 6.2 断线约定） */
export const RESUME_BACKOFF = [1000, 3000, 5000, 5000, 5000, 5000, 5000, 5000, 5000, 5000, 5000, 5000]
export const RESUME_MAX_MS = 30000

/** 消息是否处于「生成中」：生成中的消息不允许删除（后端 40044） */
export function isGenerating(status) {
	return status === 0 || status === 1
}
