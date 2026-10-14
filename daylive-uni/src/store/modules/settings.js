/**
 * 设置状态：应用动态配置 / 提醒设置 / 主题
 * appConfig 缓存到 storage 且本地保留 5 分钟，避免每次冷启动都请求（大纲 6.9）
 */

import { defineStore } from 'pinia'
import * as configApi from '@/api/config'
import * as userApi from '@/api/user'
import { REMIND_TYPES } from '@/config/constants'
import { get, set } from '@/utils/storage'

const K_APP_CONFIG = 'app_config'
const K_APP_CONFIG_AT = 'app_config_at'
const APP_CONFIG_TTL = 300 // 秒（>60s），本地缓存有效期；服务端自身 Redis 缓存 60s

export const useSettingsStore = defineStore('settings', {
	state: () => ({
		appConfig: get(K_APP_CONFIG, null),
		remindTypes: REMIND_TYPES,
		remind: null,
		theme: 'light'
	}),
	actions: {
		/**
		 * 加载应用配置
		 * @param {boolean} [force] 强制忽略缓存重新拉取
		 */
		async loadAppConfig(force) {
			const cachedAt = get(K_APP_CONFIG_AT, 0)
			const fresh = this.appConfig && cachedAt && Date.now() - cachedAt < APP_CONFIG_TTL * 1000
			if (!force && fresh) return this.appConfig
			try {
				const data = await configApi.getApp()
				this.appConfig = data
				set(K_APP_CONFIG, data)
				set(K_APP_CONFIG_AT, Date.now())
				return data
			} catch (e) {
				// 拉取失败时沿用旧缓存，保证启动流程不被阻断
				return this.appConfig
			}
		},
		/** 加载提醒设置 */
		async loadRemind() {
			const data = await userApi.getRemind()
			this.remind = data
			return data
		},
		/** 更新提醒设置（本地乐观合并） */
		async updateRemind(data) {
			const res = await userApi.updateRemind(data)
			this.remind = Object.assign({}, this.remind, res || data)
			return this.remind
		},
		/** 取订阅提醒类型字典（来自全局常量） */
		getRemindTypes() {
			return this.remindTypes
		},
		/** 切换主题（浅色/深色） */
		setTheme(theme) {
			this.theme = theme || 'light'
		}
	}
})
