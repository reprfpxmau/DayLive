/**
 * 本地存储封装：统一 key 前缀 + JSON 序列化 + 可选过期时间
 * 业务层不要直接用 uni.setStorageSync，统一走这里，便于后续换实现（如加密存储）
 */

const PREFIX = 'dl_'

function realKey(k) {
	return k.indexOf(PREFIX) === 0 ? k : PREFIX + k
}

/**
 * 写入
 * @param {string} k key（无需带前缀）
 * @param {*} value 任意可 JSON 序列化的值
 * @param {number} [ttl] 过期时间（秒），不传则长期有效
 */
export function set(k, value, ttl) {
	try {
		const payload = { v: value, e: ttl ? Date.now() + ttl * 1000 : 0 }
		uni.setStorageSync(realKey(k), JSON.stringify(payload))
	} catch (e) {
		console.error('[storage] 写入失败', k, e)
	}
}

/**
 * 读取
 * @returns 不存在或已过期的项返回 def
 */
export function get(k, def = null) {
	try {
		const raw = uni.getStorageSync(realKey(k))
		if (!raw) return def
		const payload = JSON.parse(raw)
		if (payload && payload.e && Date.now() > payload.e) {
			remove(k)
			return def
		}
		return payload ? payload.v : def
	} catch (e) {
		return def
	}
}

export function remove(k) {
	try {
		uni.removeStorageSync(realKey(k))
	} catch (e) {
		/* 忽略：key 不存在时无需处理 */
	}
}

/** 清空本项目写入的全部缓存（不影响其它前缀的数据） */
export function clearAll() {
	try {
		const info = uni.getStorageInfoSync()
		;(info.keys || []).forEach((k) => {
			if (k.indexOf(PREFIX) === 0) uni.removeStorageSync(k)
		})
	} catch (e) {
		console.error('[storage] 清空失败', e)
	}
}

/** 当前占用信息，便于排查小程序 10MB 存储上限 */
export function usage() {
	try {
		return uni.getStorageInfoSync()
	} catch (e) {
		return { keys: [], currentSize: 0, limitSize: 0 }
	}
}
