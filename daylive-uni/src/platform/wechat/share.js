/**
 * 分享适配：日记转发参数 + 分享图片菜单
 * 卡片图由后端渲染（含 AIGC 标识），前端只负责转发与拉起
 */

import * as shareApi from '@/api/share'
import { buildUrl } from '@/utils/request'

/**
 * 取 onShareAppMessage 需要的标题/图片
 * @param {string|number} diaryId
 * @returns {Promise<{title:string, imageUrl:string, path:string}>}
 */
export function shareDiary(diaryId) {
	return shareApi.getDiaryShare(diaryId).then((data) => {
		const title = (data && data.title) || '我在 DayLive 写下今天的心情'
		const imageUrl = (data && (data.imageUrl || data.imagePath)) || ''
		return { title, imageUrl, path: `/pages/index/index?diaryId=${diaryId}` }
	})
}

/**
 * 拉起分享图片菜单（wx.showShareImageMenu）
 * @param {string|string[]} images 单张或多张图片地址（多张取首张）
 */
export function shareImageMenu(images) {
	const src = Array.isArray(images) ? images[0] : images
	const path = buildUrl(src)
	return new Promise((resolve, reject) => {
		if (typeof uni.showShareImageMenu !== 'function') {
			return reject(new Error('当前环境不支持分享图片菜单'))
		}
		uni.showShareImageMenu({
			path,
			success: resolve,
			fail: reject
		})
	})
}

/**
 * 组装 onShareAppMessage 返回对象
 * @param {object} [extra] 覆盖字段（title / path / imageUrl）
 */
export function buildShareParams(extra) {
	return Object.assign(
		{
			title: 'DayLive · AI 互动日记',
			path: '/pages/index/index',
			imageUrl: ''
		},
		extra || {}
	)
}
