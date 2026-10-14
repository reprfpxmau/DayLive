/**
 * 平台适配层入口：屏蔽条件编译，调用方统一从 @/platform 取能力
 * 微信小程序端接入 wechat/* 实现，其它端给兜底空实现，避免调用方到处写条件编译
 */

// #ifdef MP-WEIXIN
import * as login from './wechat/login'
import * as security from './wechat/security'
import * as subscribe from './wechat/subscribe'
import * as share from './wechat/share'
import * as update from './wechat/update'

/** 当前平台标识 */
export const PLATFORM = 'wechat'

export { login, security, subscribe, share, update }
// #endif

// #ifndef MP-WEIXIN
const unsupported = () => Promise.resolve({ unsupported: true })

export const PLATFORM = 'unknown'
export const login = { wxLogin: unsupported, getUserProfile: unsupported, getPhoneNumber: unsupported }
export const security = {
	checkLocal: () => ({ pass: true, hits: [] }),
	addWords: () => {},
	WORD_LIST: []
}
export const subscribe = { requestSubscribe: unsupported, checkQuota: unsupported }
export const share = { shareDiary: unsupported, shareImageMenu: unsupported, buildShareParams: () => ({}) }
export const update = { checkUpdate: unsupported, watchForceUpdate: () => {} }
// #endif
