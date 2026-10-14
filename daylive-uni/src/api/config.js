/**
 * 配置下发接口（大纲 6.9 配置模块）
 * 启动时拉取并缓存到 storage，避免每次冷启动都请求
 */

import { get } from '@/utils/request'

/** 应用动态配置：协议链接 / 功能开关 / 客服入口 / 最低支持版本等 */
export function getApp() {
	return get('/api/config/app')
}
