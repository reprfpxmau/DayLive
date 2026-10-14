/**
 * 分享接口（大纲 6.8 分享模块）
 * 卡片图由后端渲染（与导出共用渲染器），前端只做转发与展示
 */

import { get, post } from '@/utils/request'

/** 生成日记分享卡片（含 AIGC 标识，返回图片 URL，OSS 7 天过期） */
export function createDiaryCard(diaryId) {
	return post(`/api/share/diary/${diaryId}/card`)
}

/** 获取 onShareAppMessage 需要的标题/图片路径 */
export function getDiaryShare(diaryId) {
	return get(`/api/share/diary/${diaryId}`)
}
