/**
 * 版本更新适配：小程序热更新检测 + 后端强制更新广播
 */

import { toast } from '@/utils/error'

/** 应用热更新：非强制时用户可稍后，强制时无取消 */
function applyUpdate(manager, force) {
	if (typeof uni.showModal !== 'function') return manager.applyUpdate()
	uni.showModal({
		title: '发现新版本',
		content: force ? '当前版本过低，请更新后继续使用' : '新版本已准备好，是否立即重启？',
		showCancel: !force,
		confirmText: '立即重启',
		success: (res) => {
			if (res.confirm) manager.applyUpdate()
		}
	})
}

/**
 * 冷启动检查更新（挂载 UpdateManager 回调）
 * @returns {object|null} UpdateManager 实例；当前环境不支持时返回 null
 */
export function checkUpdate() {
	if (typeof uni.getUpdateManager !== 'function') return null
	const manager = uni.getUpdateManager()
	manager.onCheckForUpdate((res) => {
		console.log('[update] 检查更新', res && res.hasUpdate)
	})
	manager.onUpdateReady(() => applyUpdate(manager, false))
	manager.onUpdateFailed(() => toast('新版本下载失败，请删除小程序后重试'))
	return manager
}

/** 监听后端下发的强制更新事件（错误码 40006 广播 app:force-update） */
export function watchForceUpdate() {
	uni.$on('app:force-update', (payload) => {
		const manager = typeof uni.getUpdateManager === 'function' ? uni.getUpdateManager() : null
		if (manager && manager.applyUpdate) {
			applyUpdate(manager, true)
		} else {
			toast((payload && payload.message) || '当前版本过低，请更新小程序')
		}
	})
}
