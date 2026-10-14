/**
 * API 统一出口
 * 按模块命名空间聚合，调用方写 `import { chatApi } from '@/api'` 即可
 */

import * as authApi from './auth'
import * as chatApi from './chat'
import * as diaryApi from './diary'
import * as userApi from './user'
import * as mediaApi from './media'
import * as memoryApi from './memory'
import * as subscribeApi from './subscribe'
import * as shareApi from './share'
import * as configApi from './config'

export { authApi, chatApi, diaryApi, userApi, mediaApi, memoryApi, subscribeApi, shareApi, configApi }

/** 聚合对象，便于整体注入或调试 */
export default {
	authApi,
	chatApi,
	diaryApi,
	userApi,
	mediaApi,
	memoryApi,
	subscribeApi,
	shareApi,
	configApi
}
