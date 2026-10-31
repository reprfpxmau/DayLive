/**
 * SSE 流式解析（POST /api/chat/send）
 * 契约见大纲 6.2：帧分隔 \n\n；字段行 event: / data:；忽略以 ":" 开头的注释帧（心跳）
 * 小程序侧靠 uni.request 的 enableChunked + onChunkReceived 实现
 */

import { getToken } from './auth'
import { CLIENT_VERSION, buildUrl } from './request'
import { ApiError } from './error'

let decoder = null
try {
	if (typeof TextDecoder !== 'undefined') decoder = new TextDecoder('utf-8')
} catch (e) {
	decoder = null
}

/** 手动 UTF-8 解码（部分小程序基础库无 TextDecoder） */
function manualDecode(buf) {
	let out = ''
	for (let i = 0; i < buf.length; ) {
		const b = buf[i]
		let cp = 0
		let size = 1
		if (b < 0x80) {
			cp = b
		} else if ((b & 0xe0) === 0xc0) {
			cp = b & 0x1f
			size = 2
		} else if ((b & 0xf0) === 0xe0) {
			cp = b & 0x0f
			size = 3
		} else if ((b & 0xf8) === 0xf0) {
			cp = b & 0x07
			size = 4
		} else {
			i++
			out += '\uFFFD'
			continue
		}
		for (let k = 1; k < size; k++) {
			if (i + k >= buf.length) {
				size = k
				break
			}
			cp = (cp << 6) | (buf[i + k] & 0x3f)
		}
		i += size
		out += String.fromCodePoint(cp)
	}
	return out
}

function decode(buf) {
	const bytes = new Uint8Array(buf)
	if (decoder) {
		try {
			return decoder.decode(bytes)
		} catch (e) {
			/* 降级到手动解码 */
		}
	}
	return manualDecode(bytes)
}

/** 返回「最后一个完整 UTF-8 字符」的边界位置，避免多字节字符被拆到两块里 */
function completeEnd(buf) {
	const len = buf.length
	if (!len) return 0
	let i = len - 1
	while (i >= 0 && (buf[i] & 0xc0) === 0x80) i--
	if (i < 0) return 0
	const lead = buf[i]
	let need = 1
	if ((lead & 0xe0) === 0xc0) need = 2
	else if ((lead & 0xf0) === 0xe0) need = 3
	else if ((lead & 0xf8) === 0xf0) need = 4
	return len - i >= need ? len : i
}

/**
 * 建立一条 SSE 连接
 * @param {object} o
 * @param {string} o.url 接口路径
 * @param {object} o.data 请求体（msg_id / turn_id / content / message_type / media_url）
 * @param {Function} [o.onMeta]   首帧 {"msgId","turnId","sessionId","belongDate"}
 * @param {Function} [o.onDelta]  增量帧 {"seq","text"}
 * @param {Function} [o.onDone]   结束帧 {"msgId","finishReason","tokens","aigcMarked"}
 * @param {Function} [o.onError]  异常帧 {"code","message","retryable"}
 * @param {Function} [o.onFinish] 连接关闭（无论成败）
 * @returns {{ abort: Function, isFinished: Function }}
 */
export function sse(o) {
	let text = ''
	let consumed = 0
	let pending = []
	let frameCount = 0
	let finished = false

	const emit = (event, payload) => {
		if (event === 'meta') {
			o.onMeta && o.onMeta(payload)
		} else if (event === 'delta') {
			o.onDelta && o.onDelta(payload)
		} else if (event === 'done') {
			finished = true
			o.onDone && o.onDone(payload)
		} else if (event === 'error') {
			finished = true
			o.onError && o.onError(new ApiError(payload.code, payload.message, payload), payload)
		}
	}

	const handleFrame = (frame) => {
		const lines = frame.split('\n')
		let event = 'message'
		const dataLines = []
		for (let i = 0; i < lines.length; i++) {
			const line = lines[i]
			if (!line) continue
			if (line.charAt(0) === ':') continue // 心跳注释帧，直接丢弃
			const p = line.indexOf(':')
			if (p === -1) continue
			const field = line.slice(0, p).trim()
			const value = line.slice(p + 1).trim()
			if (field === 'event') event = value
			else if (field === 'data') dataLines.push(value)
		}
		if (!dataLines.length) return
		let payload = null
		try {
			payload = JSON.parse(dataLines.join('\n'))
		} catch (e) {
			return // 单帧解析失败不中断整条流
		}
		frameCount++
		emit(event, payload)
	}

	const drain = () => {
		let idx
		while ((idx = text.indexOf('\n\n', consumed)) !== -1) {
			const frame = text.slice(consumed, idx)
			consumed = idx + 2
			if (frame.trim()) handleFrame(frame)
		}
	}

	const feed = (chunk) => {
		if (!chunk) return
		// wx.onChunkReceived 给的是 ArrayBuffer，直接 slice 会得到空数组，必须先转成 Uint8Array
		const bytes0 =
			typeof ArrayBuffer !== 'undefined' && chunk instanceof ArrayBuffer
				? new Uint8Array(chunk)
				: chunk.buffer instanceof ArrayBuffer && chunk.byteLength !== undefined
					? new Uint8Array(chunk.buffer, chunk.byteOffset || 0, chunk.byteLength)
					: chunk
		const bytes = pending.concat(Array.prototype.slice.call(bytes0))
		const cut = completeEnd(bytes)
		pending = bytes.slice(cut)
		text += decode(bytes.slice(0, cut)).replace(/\r/g, '')
		drain()
	}

	const task = uni.request({
		url: buildUrl(o.url),
		method: 'POST',
		data: o.data || {},
		enableChunked: true,
		responseType: 'arraybuffer',
		header: Object.assign(
			{
				'Content-Type': 'application/json',
				'X-Client-Version': CLIENT_VERSION
			},
			getToken() ? { Authorization: 'Bearer ' + getToken() } : {}
		),
		success: (res) => {
			if (pending.length) {
				text += decode(pending)
				pending = []
				drain()
			}
			// 部分环境不派发 onChunkReceived（整段响应直接落在 res.data），此处兜底解析
			if (frameCount === 0 && res && res.data) {
				if (typeof res.data === 'string') {
					text += res.data.replace(/\r/g, '')
				} else if (typeof res.data.byteLength === 'number') {
					text += decode(res.data)
				}
				drain()
			}
			// 流开始前的失败：服务端仍按统一 JSON 返回（大纲 6 例外说明）
			if (!finished && frameCount === 0 && text.trim()) {
				try {
					const body = JSON.parse(text.trim())
					if (body && typeof body.code === 'number' && body.code !== 0) {
						o.onError && o.onError(new ApiError(body.code, body.message, body.data), body)
					}
				} catch (e) {
					/* 非 JSON，忽略 */
				}
			}
			finished = true
			o.onFinish && o.onFinish()
		},
		fail: (err) => {
			finished = true
			console.error('[stream] fail', o.url, err && err.errMsg)
			o.onError && o.onError(new ApiError(-1, '连接中断，请稍后重试'))
			o.onFinish && o.onFinish()
		}
	})

	if (task.onChunkReceived) task.onChunkReceived((res) => feed(res.data))

	return {
		abort() {
			try {
				task.abort()
			} catch (e) {
				/* 已结束则忽略 */
			}
		},
		isFinished() {
			return finished
		}
	}
}
