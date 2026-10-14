/**
 * 用户接口（大纲 6.6 用户模块）
 */

import { get, put, post, upload } from '@/utils/request'

/** 获取当前用户信息 */
export function getInfo() {
	return get('/api/user/info')
}

/** 更新昵称/头像/性别 */
export function updateInfo(data) {
	return put('/api/user/info', data)
}

/**
 * 上传头像
 * @param {string} filePath 本地图片路径
 * @param {Function} [onProgress] 进度回调（0-100）
 */
export function uploadAvatar(filePath, onProgress) {
	return upload({ url: '/api/user/avatar', filePath, name: 'file', onProgress })
}

/** 绑定手机号（微信授权 code） */
export function bindPhone(code) {
	return post('/api/user/phone', { code })
}

/** 获取提醒设置 */
export function getRemind() {
	return get('/api/user/remind')
}

/** 更新提醒开关 + 时间 */
export function updateRemind(data) {
	return put('/api/user/remind', data)
}

/** 用户维度统计（日记数/连续打卡/总字数等） */
export function getStatsOverview() {
	return get('/api/user/stats/overview')
}

/** 申请全量数据导出（PIPL 可携带权） */
export function requestDataExport() {
	return post('/api/user/data-export')
}

/** 全量导出进度 + 下载 URL */
export function getDataExport(taskId) {
	return get(`/api/user/data-export/${taskId}`)
}
