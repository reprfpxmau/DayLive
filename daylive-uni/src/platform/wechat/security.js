/**
 * 端侧敏感词本地粗筛（大纲 5.4）
 * 仅作前端兜底：发送前本地先扫一遍，减少明显违规内容的上行；真实拦截仍以后端审核为准
 * 真实词库由配置下发 / 后端同步，可通过 addWords 动态扩充
 */

/** 本地占位词表（示例数据，实际以上级下发的词库为准） */
export let WORD_LIST = ['加微信', '加qq', '广告', '代购', '赌博', '诈骗', 'porn', '色情']

const wordSet = new Set(WORD_LIST)

/**
 * 追加敏感词
 * @param {string[]} list 词表
 * @returns {string[]} 追加后的词表
 */
export function addWords(list) {
	;(list || []).forEach((w) => {
		if (w) wordSet.add(String(w))
	})
	WORD_LIST = Array.from(wordSet)
	return WORD_LIST
}

/**
 * 本地粗筛文本
 * @param {string} text 待检测文本
 * @returns {{pass:boolean, hits:string[]}} pass=false 表示命中敏感词
 */
export function checkLocal(text) {
	const src = String(text || '')
	const hits = []
	wordSet.forEach((w) => {
		if (w && src.indexOf(w) !== -1) hits.push(w)
	})
	return { pass: hits.length === 0, hits }
}
