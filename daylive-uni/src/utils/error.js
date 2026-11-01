/**
 * 错误处理：错误码文案映射（对齐大纲 6.1 错误码表）+ 统一提示 + 上报预留
 * 本模块不依赖 request.js，避免循环引用；网络上报由调用方按需触发
 */

/** 错误码 → 兜底文案（后端 message 优先，缺失时用这张表） */
export const ERROR_MESSAGES = {
	40000: '请求参数有误',
	40001: '登录状态已失效，请重新登录',
	40002: '登录已过期，请重新登录',
	40003: '没有权限访问该内容',
	40004: '账号状态异常',
	40006: '当前版本过低，请更新小程序',
	40010: '内容未通过安全审核',
	40011: '昵称包含敏感词',
	40020: 'AI 对话次数已用完',
	40021: '操作过于频繁，请稍后再试',
	40030: '该手机号已被其他账号使用',
	40031: '手机号授权失败',
	40040: '未找到当天的时间线',
	40041: '消息已不存在',
	40042: '日记不存在',
	40043: '今天的日记已生成',
	40044: '消息正在生成中，请先停止',
	40045: '任务不存在或已失效',
	40046: '当天没有可生成日记的消息',
	40050: '文件过大',
	40051: '文件格式不支持',
	40052: '上传凭证获取失败',
	40060: '订阅额度不足，请重新授权',
	40061: '订阅模板无效',
	40062: '当天没有可生成日记的消息',
	50000: '服务开了个小差，请稍后再试',
	50001: 'AI 服务暂不可用',
	50002: 'AI 响应超时',
	50003: '语音识别失败',
	50010: '微信接口调用失败',
	50020: '数据操作失败',
	50030: '系统繁忙，请稍后再试'
}

/** 取错误文案：优先后端 message，其次本地映射，最后兜底 */
export function messageOf(code, message) {
	if (message) return message
	return ERROR_MESSAGES[code] || '操作失败，请稍后再试'
}

/** 业务错误对象：带 code，便于调用方按码分支处理 */
export class ApiError extends Error {
	constructor(code, message, data) {
		super(messageOf(code, message))
		this.name = 'ApiError'
		this.code = code
		this.data = data || null
	}
}

/** 轻提示 */
export function toast(message, icon) {
	uni.showToast({ title: message, icon: icon || 'none', duration: 2000 })
}

/** 统一提示：Toast + 控制台，返回是否已被处理 */
export function handleError(err) {
	const message = err && err.message ? err.message : messageOf(err && err.code)
	console.warn('[error]', err)
	toast(message)
	report(err)
	return message
}

/**
 * 错误上报（预留）
 * 后端尚未提供专门的埋点接口，先输出到控制台；接入后在这里补一次 request
 */
export function report(err) {
	console.error('[error:report]', {
		code: err && err.code,
		message: err && err.message,
		stack: err && err.stack
	})
}
