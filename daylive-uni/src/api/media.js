/**
 * 媒体上传接口（大纲 6.5 媒体上传模块）
 * Bucket 私有读：先取直传策略上传，再用 signed-url 换取临时访问地址
 */

import { get } from '@/utils/request'

/**
 * 获取 OSS 直传策略
 * @param {string} [type] image | audio，默认 image
 */
export function getOssPolicy(type) {
	return get('/api/media/oss-policy', { type: type || 'image' })
}

/**
 * 为指定 objectKey 签发临时访问 URL（默认 10 分钟，仅限本人文件）
 * @param {string} objectKey 对象存储 key
 */
export function getSignedUrl(objectKey) {
	return get('/api/media/signed-url', { objectKey })
}
