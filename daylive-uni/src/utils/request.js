/**
 * uni.request 封装
 * - 统一 baseURL（.env 的 VITE_API_BASE_URL）
 * - 注入 Authorization: Bearer <token> 与 X-Client-Version（大纲 6 通用约定）
 * - 按 { code, message, data } 拆包，code !== 0 抛 ApiError
 * - 40001/40002 自动刷新 Token 并重放一次；40006 广播业务事件
 */

import { getToken, getRefreshToken, setTokens, invalidate } from './auth'
import { ApiError, messageOf, handleError } from './error'

const BASE_URL = import.meta.env.VITE_API_BASE_URL || ''
const CLIENT_VERSION = import.meta.env.VITE_APP_VERSION || '1.0.0'
const TIMEOUT = 60000 // 与 manifest networkTimeout.request 对齐（大纲 6.2 超时对照）
const REFRESH_PATH = '/api/auth/refresh'

let refreshTask = null // 刷新单飞：并发请求同时过期时只刷新一次

/** 拼接完整 URL；BASE_URL 为空时直接用相对路径（本地联调 / mock） */
export function buildUrl(url) {
	if (/^https?:\/\//.test(url)) return url
	return BASE_URL + url
}

export function buildHeader(extra, withAuth = true) {
	const header = {
		'Content-Type': 'application/json',
		'X-Client-Version': CLIENT_VERSION
	}
	if (withAuth) {
		const token = getToken()
		if (token) header.Authorization = 'Bearer ' + token
	}
	return Object.assign(header, extra || {})
}

/** 不做业务拆包的原始请求，返回 { statusCode, data, header } */
export function raw(options) {
	return new Promise((resolve, reject) => {
		uni.request({
			url: buildUrl(options.url),
			method: options.method || 'GET',
			data: options.data || {},
			header: buildHeader(options.header, options.auth !== false),
			timeout: options.timeout || TIMEOUT,
			success: (res) => resolve(res),
			fail: (err) => {
				console.error('[request] fail', options.url, err && err.errMsg)
				reject(new ApiError(-1, '网络连接失败，请检查网络后重试'))
			}
		})
	})
}

/** 刷新 Token：走裸请求，避免与业务请求形成循环依赖 */
function refreshToken() {
	if (refreshTask) return refreshTask
	refreshTask = raw({
		url: REFRESH_PATH,
		method: 'POST',
		data: { refreshToken: getRefreshToken() },
		auth: false
	})
		.then((res) => {
			const body = res.data || {}
			if (body.code !== 0 || !body.data) return false
			const d = body.data
			setTokens(d.token || d.accessToken, d.refreshToken || getRefreshToken(), d.expiresIn)
			return true
		})
		.catch(() => false)
		.finally(() => {
			refreshTask = null
		})
	return refreshTask
}

/**
 * 发请求
 * @param {object} options { url, method, data, header, auth, timeout }
 * @returns {Promise<*>} 拆包后的 data
 */
export function request(options) {
	const attempt = (retried) =>
		raw(options).then((res) => {
			const body = res.data
			if (!body || typeof body !== 'object' || typeof body.code !== 'number') {
				// 非统一返回格式（如网关错误页），原样返回
				return body
			}
			if (body.code === 0) return body.data

			if ((body.code === 40001 || body.code === 40002) && !retried) {
				return refreshToken().then((ok) => {
					if (ok) return attempt(true)
					invalidate('expired')
					throw new ApiError(body.code, body.message, body.data)
				})
			}
			// 业务事件广播：由页面/平台层决定后续动作
			if (body.code === 40006) uni.$emit('app:force-update', body.data)

			throw new ApiError(body.code, body.message, body.data)
		})

	return attempt(false)
}

export function get(url, data, options) {
	return request(Object.assign({ url, method: 'GET', data }, options))
}

export function post(url, data, options) {
	return request(Object.assign({ url, method: 'POST', data }, options))
}

export function put(url, data, options) {
	return request(Object.assign({ url, method: 'PUT', data }, options))
}

export function del(url, data, options) {
	return request(Object.assign({ url, method: 'DELETE', data }, options))
}

/**
 * 文件上传（uni.uploadFile 的返回体是字符串，需自行 JSON.parse）
 * @param {object} o { url, filePath, name, formData, onProgress }
 */
export function upload(o) {
	return new Promise((resolve, reject) => {
		const task = uni.uploadFile({
			url: buildUrl(o.url),
			filePath: o.filePath,
			name: o.name || 'file',
			formData: o.formData || {},
			header: buildHeader(o.header),
			success: (res) => {
				let body = res.data
				try {
					body = typeof body === 'string' ? JSON.parse(body) : body
				} catch (e) {
					return reject(new ApiError(50000, '上传响应解析失败'))
				}
				if (body && typeof body.code === 'number') {
					if (body.code === 0) return resolve(body.data)
					return reject(new ApiError(body.code, body.message, body.data))
				}
				resolve(body)
			},
			fail: () => reject(new ApiError(-1, '上传失败，请检查网络'))
		})
		if (o.onProgress && task.onProgressUpdate) {
			task.onProgressUpdate((e) => o.onProgress(e.progress))
		}
	})
}

export { CLIENT_VERSION, handleError, messageOf }
