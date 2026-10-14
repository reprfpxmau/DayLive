/**
 * 录音封装：基于 uni.getRecorderManager()
 * 统一处理录音权限申请、状态维护与回调注册，默认 mp3、最长 60 秒（大纲 5.3 语音输入）
 * RecorderManager 是单例，因此回调统一在此注册并按事件分发，避免各页面重复监听
 */

const DEFAULT_FORMAT = 'mp3'
const DEFAULT_MAX_DURATION = 60000 // 60s，单个语音消息上限

let manager = null
let recording = false
let discard = false // 标记「取消」的本次录音结果不派发
const stopCallbacks = []
const errorCallbacks = []

/** 懒加载 RecorderManager，并挂上内部分发器 */
function getManager() {
	if (manager) return manager
	manager = uni.getRecorderManager()
	manager.onStart(() => {
		recording = true
	})
	manager.onStop((res) => {
		recording = false
		if (discard) {
			discard = false
			return // 取消场景：不派发结果
		}
		stopCallbacks.forEach((cb) => {
			try {
				cb(res)
			} catch (e) {
				console.error('[recorder] onStop 回调异常', e)
			}
		})
	})
	manager.onError((err) => {
		recording = false
		errorCallbacks.forEach((cb) => {
			try {
				cb(err)
			} catch (e) {
				console.error('[recorder] onError 回调异常', e)
			}
		})
	})
	return manager
}

/**
 * 检查并申请录音权限（scope.record）
 * 已授权直接通过；曾拒绝时引导用户到设置页手动开启
 * @returns {Promise<boolean>} 是否已获得授权
 */
export function checkPermission() {
	return new Promise((resolve) => {
		uni.getSetting({
			success: (res) => {
				const auth = (res && res.authSetting) || {}
				if (auth['scope.record'] === true) return resolve(true)
				if (auth['scope.record'] === false) {
					// 用户曾明确拒绝：小程序无法再次弹窗，只能引导去设置页
					uni.showModal({
						title: '需要麦克风权限',
						content: '请在设置中开启「录音」权限后重试',
						confirmText: '去设置',
						success: (m) => {
							if (!m.confirm) return resolve(false)
							uni.openSetting({
								success: (s) => resolve(!!(s && s.authSetting && s.authSetting['scope.record'])),
								fail: () => resolve(false)
							})
						}
					})
					return
				}
				uni.authorize({
					scope: 'scope.record',
					success: () => resolve(true),
					fail: () => resolve(false)
				})
			},
			fail: () => resolve(false)
		})
	})
}

/**
 * 开始录音
 * @param {object} [options]
 * @param {string} [options.format] 音频格式，默认 mp3
 * @param {number} [options.duration] 录音时长（毫秒）
 * @param {number} [options.maxDuration] 时长上限（毫秒），默认 60000
 */
export function start(options) {
	const o = options || {}
	const max = o.maxDuration || DEFAULT_MAX_DURATION
	const duration = Math.min(o.duration || max, max)
	recording = true
	getManager().start({
		duration,
		sampleRate: o.sampleRate || 16000,
		numberOfChannels: 1,
		format: o.format || DEFAULT_FORMAT,
		encodeBitRate: o.encodeBitRate || 48000
	})
}

/** 正常停止录音，触发 onStop 回调 */
export function stop() {
	if (!recording) return
	getManager().stop()
}

/** 取消录音：停止并丢弃结果，不触发 onStop 回调 */
export function cancel() {
	if (!recording) return
	discard = true
	getManager().stop()
}

/** 注册录音结束回调（收到临时文件路径 tempFilePath、时长 duration 等） */
export function onStop(cb) {
	if (typeof cb !== 'function') return () => {}
	stopCallbacks.push(cb)
	return () => {
		const i = stopCallbacks.indexOf(cb)
		if (i > -1) stopCallbacks.splice(i, 1)
	}
}

/** 注册录音错误回调 */
export function onError(cb) {
	if (typeof cb !== 'function') return () => {}
	errorCallbacks.push(cb)
	return () => {
		const i = errorCallbacks.indexOf(cb)
		if (i > -1) errorCallbacks.splice(i, 1)
	}
}

/** 当前是否正在录音 */
export function isRecording() {
	return recording
}
