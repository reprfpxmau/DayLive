/**
 * Pinia 状态管理入口
 * 统一导出各业务 store，并提供 setupStore 供 main.js 安装
 */

import { createPinia } from 'pinia'
import { useUserStore } from './modules/user'
import { useChatStore } from './modules/chat'
import { useDiaryStore } from './modules/diary'
import { useSettingsStore } from './modules/settings'

export { useUserStore, useChatStore, useDiaryStore, useSettingsStore }

/**
 * 注册 Pinia 到 Vue 应用
 * @param {object} app createSSRApp 返回的应用实例
 */
export function setupStore(app) {
	app.use(createPinia())
	return app
}
