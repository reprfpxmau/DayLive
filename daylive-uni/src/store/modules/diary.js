/**
 * 日记状态：列表 / 日历 / 统计 / 详情 / 回收站 / 异步生成任务
 */

import { defineStore } from 'pinia'
import * as diaryApi from '@/api/diary'
import { get as storageGet, set as storageSet, remove as storageRemove } from '@/utils/storage'

const TASK_KEY = (date) => `diary_task_${date}`
const POLL_INTERVAL = 2000
const POLL_TIMEOUT = 120000

/** 轮询取消标记（模块级，避免进出页面后还在轮询） */
let stopWatch = false

export const useDiaryStore = defineStore('diary', {
	state: () => ({
		list: [],
		total: 0,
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
			this.total = (data && data.total) || this.list.length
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
		},
		/**
		 * 提交生成任务（只提交，不同步返回日记内容）
		 * 已有日记时必须走 regenerate：generate 在后端 status=1 时返回 40043
		 * @param {string} date YYYY-MM-DD
		 * @param {number} [diaryId] 已有日记 id，传入则走重新生成
		 * @returns {Promise<{taskId, diaryId}>}
		 */
		async startGenerate(date, diaryId) {
			const res = diaryId
				? await diaryApi.regenerate(diaryId)
				: await diaryApi.generate({ diaryDate: date })
			if (res && res.taskId) storageSet(TASK_KEY(date), String(res.taskId))
			return res || {}
		},
		/** 读取上次未完成的任务 id（用于重新进入页面继续查） */
		savedTaskId(date) {
			const v = storageGet(TASK_KEY(date))
			return v ? Number(v) : 0
		},
		clearSavedTask(date) {
			storageRemove(TASK_KEY(date))
		},
		/**
		 * 轮询任务状态：2s 一次，最多 120s
		 * @param {number} taskId
		 * @param {Function} [onUpdate] 每次拿到的 DiaryTaskStatusVO
		 * @returns {Promise<object>} 终态；超时返回 { status:'failed', timeout:true }
		 */
		watchTask(taskId, onUpdate) {
			stopWatch = false
			const startedAt = Date.now()
			return new Promise((resolve) => {
				const tick = async () => {
					if (stopWatch) return resolve({ status: 'cancelled', taskId })
					let st = null
					try {
						st = await diaryApi.getGenerateStatus(taskId)
					} catch (e) {
						st = null
					}
					if (st) {
						onUpdate && onUpdate(st)
						if (st.status === 'success' || st.status === 'failed') return resolve(st)
					}
					if (Date.now() - startedAt >= POLL_TIMEOUT) {
						return resolve({ status: 'failed', taskId, timeout: true, errorMessage: '生成超时，请稍后重试' })
					}
					setTimeout(tick, POLL_INTERVAL)
				}
				tick()
			})
		},
		/** 离开页面时停止轮询（后端任务不受影响） */
		cancelWatch() {
			stopWatch = true
		}
	}
})
