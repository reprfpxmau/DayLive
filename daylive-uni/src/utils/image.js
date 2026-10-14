/**
 * 图片处理：选择图片 / 压缩 / 信息读取 / 本地路径判断 / 转 base64
 * 用于对话页发图与头像上传（大纲 5.3 图片输入、6.5 媒体上传）
 */

const MAX_COUNT = 9 // 单次最多选择 9 张

/**
 * 选择图片（最多 9 张），优先 chooseMedia，降级 chooseImage
 * @param {number} [count] 期望数量
 * @returns {Promise<string[]>} 本地临时文件路径数组；用户取消返回 []
 */
export function chooseImages(count) {
	const num = Math.min(Math.max(1, count || 1), MAX_COUNT)
	return new Promise((resolve, reject) => {
		const onCancel = (err) => {
			const msg = (err && err.errMsg) || ''
			return msg.indexOf('cancel') > -1 ? resolve([]) : reject(err)
		}
		if (uni.chooseMedia) {
			uni.chooseMedia({
				count: num,
				mediaType: ['image'],
				sourceType: ['album', 'camera'],
				sizeType: ['compressed'],
				success: (res) => resolve(((res && res.tempFiles) || []).map((f) => f.tempFilePath).slice(0, MAX_COUNT)),
				fail: onCancel
			})
		} else {
			uni.chooseImage({
				count: num,
				sizeType: ['compressed'],
				sourceType: ['album', 'camera'],
				success: (res) => resolve(((res && res.tempFilePaths) || []).slice(0, MAX_COUNT)),
				fail: onCancel
			})
		}
	})
}

/**
 * 压缩图片
 * @param {string} src 本地路径
 * @param {number} [quality] 压缩质量 0-100，默认 80
 * @returns {Promise<string>} 压缩后的路径；失败时兜底返回原图
 */
export function compress(src, quality) {
	return new Promise((resolve) => {
		if (!src || typeof uni.compressImage !== 'function') return resolve(src)
		uni.compressImage({
			src,
			quality: quality || 80,
			success: (res) => resolve((res && res.tempFilePath) || src),
			fail: () => resolve(src) // 压缩失败不退化为错误，直接用原图
		})
	})
}

/** 获取图片信息（宽高、类型、方向等） */
export function getImageInfo(src) {
	return new Promise((resolve, reject) => {
		uni.getImageInfo({
			src,
			success: (res) => resolve(res),
			fail: reject
		})
	})
}

/**
 * 判断是否为本地路径（需要先上传）
 * 覆盖本地相对路径、wxfile://、开发者工具 http://tmp/
 */
export function isLocalPath(p) {
	if (!p || typeof p !== 'string') return false
	if (/^data:/.test(p)) return false
	if (/^wxfile:\/\//.test(p)) return true
	if (/^https?:\/\/tmp\//.test(p)) return true // 微信开发者工具临时文件
	if (/^https?:\/\//.test(p)) return false
	return true
}

/**
 * 读取本地文件为 base64 字符串（用于端侧局部打点/预览，注意小程序大小限制）
 * @param {string} src 本地临时路径
 * @returns {Promise<string>} base64（不含 data: 前缀）
 */
export function readFileAsBase64(src) {
	return new Promise((resolve, reject) => {
		uni.getFileSystemManager().readFile({
			filePath: src,
			encoding: 'base64',
			success: (res) => resolve(res.data),
			fail: reject
		})
	})
}
