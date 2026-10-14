/**
 * 用户状态：登录凭证 / 用户信息 / 提醒设置
 * 登录态同时落 storage，冷启动可 restoreFromCache 恢复
 */

import { defineStore } from 'pinia'
import * as authApi from '@/api/auth'
import * as userApi from '@/api/user'
import { setTokens, clearTokens, isLogin as hasLogin, getToken } from '@/utils/auth'
import { get, set, remove } from '@/utils/storage'

const K_INFO = 'user_info'

export const useUserStore = defineStore('user', {
	state: () => ({
		info: null,
		token: getToken(),
		isLogin: hasLogin(),
		remind: null
	}),
	actions: {
		/**
		 * 微信 code 登录
		 * @param {string} code uni.login 返回的临时凭证
		 */
		async login(code) {
			const data = await authApi.loginByCode(code)
			if (data && data.token) {
				setTokens(data.token, data.refreshToken, data.expiresIn)
				this.token = data.token
				this.isLogin = true
				if (data.user) {
					this.info = data.user
					set(K_INFO, data.user)
				}
			}
			return data
		},
		/** 拉取最新用户信息并缓存 */
		async fetchInfo() {
			const data = await userApi.getInfo()
			this.info = data
			set(K_INFO, data)
			return data
		},
		/** 更新用户信息（本地乐观合并） */
		async updateInfo(data) {
			const res = await userApi.updateInfo(data)
			this.info = Object.assign({}, this.info, res || data)
			set(K_INFO, this.info)
			return this.info
		},
		/** 退出登录：无论接口成败都清本地态 */
		async logout() {
			try {
				await authApi.logout()
			} catch (e) {
				/* 忽略：本地态必须清理 */
			}
			this.resetLocal()
		},
		/** 清空本地登录态与缓存 */
		resetLocal() {
			clearTokens()
			remove(K_INFO)
			this.token = ''
			this.isLogin = false
			this.info = null
			this.remind = null
		},
		/** 冷启动从 storage 恢复登录态与缓存的用户信息 */
		restoreFromCache() {
			this.token = getToken()
			this.isLogin = hasLogin()
			this.info = get(K_INFO, null)
			return this.isLogin
		}
	}
})
