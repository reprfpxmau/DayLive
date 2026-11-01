/**
 * 日记接口（大纲 6.5 日记模块）
 */

import { get, post, put, del } from '@/utils/request'

/** 日记列表（分页，支持关键词/心情/事件类型筛选） */
export function getList(params) {
	return get('/api/diaries', params)
}

/** 日记详情（含事件、原始对话） */
export function getDetail(id) {
	return get(`/api/diaries/${id}`)
}

/**
 * 触发日记生成（异步任务）
 * 后端 DiaryGenerateDTO 用 @JsonProperty("diary_date")，这里做一次字段映射
 * @param {object} data { diaryDate } 不传则后端默认「昨天」
 */
export function generate(data) {
	const d = data || {}
	return post('/api/diaries/generate', { diary_date: d.diaryDate || d.diary_date })
}

/** 重新生成（消息删除/排除后覆盖原行，需用户确认） */
export function regenerate(id) {
	return post(`/api/diaries/${id}/regenerate`)
}

/** 查询生成进度/结果 */
export function getGenerateStatus(taskId) {
	return get(`/api/diaries/generate/${taskId}`)
}

/** 今日日记状态（是否已生成 + 状态） */
export function getTodayStatus() {
	return get('/api/diaries/today/status')
}

/** 编辑日记（标题/内容/心情/天气/事件） */
export function update(id, data) {
	return put(`/api/diaries/${id}`, data)
}

/** 软删除到回收站 */
export function remove(id) {
	return del(`/api/diaries/${id}`)
}

/** 日历标记数据（指定年月） */
export function getCalendar(params) {
	return get('/api/diaries/calendar', params)
}

/** 统计：总数、连续打卡、本月统计 */
export function getStats() {
	return get('/api/diaries/stats')
}

/** 回收站日记列表 */
export function getRecycle(params) {
	return get('/api/diaries/recycle', params)
}

/** 从回收站恢复 */
export function restore(id) {
	return post(`/api/diaries/${id}/restore`)
}

/** 彻底删除（不可恢复） */
export function removePermanent(id) {
	return del(`/api/diaries/${id}/permanent`)
}

/**
 * 申请导出（长图/PDF/纯文本），返回 taskId
 * @param {string|number} id 日记 id
 * @param {object} data { type }
 */
export function exportDiary(id, data) {
	return post(`/api/diaries/${id}/export`, data)
}

/** 查询导出结果；成功后返回带签名的临时下载 URL */
export function getExportResult(taskId) {
	return get(`/api/diaries/export/${taskId}`)
}
