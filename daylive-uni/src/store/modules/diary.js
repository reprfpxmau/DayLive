/**
 * 日记状态：列表 / 日历 / 统计 / 详情 / 回收站
 */

import { defineStore } from 'pinia'
import * as diaryApi from '@/api/diary'

export const useDiaryStore = defineStore('diary', {
	state: () => ({
		list: [],
		calendar: null,
		stats: null,
		detail: null,
		recycle: []
	}),
	actions: {
		/** 加载日记列表 */
		async loadList(params) {
			const data = await diaryApi.getList(params)
			this.list = (data && data.list) || data || []
			return data
		},
		/** 加载日记详情 */
		async loadDetail(id) {
			const data = await diaryApi.getDetail(id)
			this.detail = data
			return data
		},
		/** 加载某月日历标记 */
		async loadCalendar(params) {
			const data = await diaryApi.getCalendar(params)
			this.calendar = data
			return data
		},
		/** 加载统计（总数/连续打卡/本月） */
		async loadStats() {
			const data = await diaryApi.getStats()
			this.stats = data
			return data
		},
		/** 更新日记（本地详情乐观合并） */
		async update(id, data) {
			const res = await diaryApi.update(id, data)
			if (this.detail && (this.detail.id === id || this.detail.diaryId === id)) {
				this.detail = Object.assign({}, this.detail, res || data)
			}
			return res
		},
		/** 删除日记（软删除到回收站） */
		async remove(id) {
			const res = await diaryApi.remove(id)
			this.list = this.list.filter((d) => d.id !== id)
			return res
		},
		/** 加载回收站列表 */
		async loadRecycle(params) {
			const data = await diaryApi.getRecycle(params)
			this.recycle = (data && data.list) || data || []
			return data
		},
		/** 从回收站恢复 */
		async restore(id) {
			const res = await diaryApi.restore(id)
			this.recycle = this.recycle.filter((d) => d.id !== id)
			return res
		}
	}
})
