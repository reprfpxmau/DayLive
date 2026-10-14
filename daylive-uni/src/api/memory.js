/**
 * 记忆接口（大纲 6.7 记忆模块）
 */

import { get, post, put, del } from '@/utils/request'

/** 分页记忆列表（按类型/重要度筛选） */
export function getList(params) {
	return get('/api/memories', params)
}

/** 手动添加记忆 */
export function add(data) {
	return post('/api/memories', data)
}

/** 编辑记忆 */
export function update(id, data) {
	return put(`/api/memories/${id}`, data)
}

/** 删除记忆 */
export function remove(id) {
	return del(`/api/memories/${id}`)
}
