/**
 * DayLive 全局常量：心情字典 / 事件标签 / 枚举文案
 * 与后端 7.5 枚举字典保持一致，页面只允许从这里取枚举，不写魔法字符串
 */

/** 心情字典（emoji 用于端侧展示，color/bg 对应 App.vue 中的 CSS 变量） */
export const MOODS = [
	{ id: 'happy', name: '开心', emoji: '😊', color: 'var(--m-happy)', bg: 'var(--m-happy-bg)' },
	{ id: 'calm', name: '平静', emoji: '😌', color: 'var(--m-calm)', bg: 'var(--m-calm-bg)' },
	{ id: 'tired', name: '疲惫', emoji: '😪', color: 'var(--m-tired)', bg: 'var(--m-tired-bg)' },
	{ id: 'anxious', name: '焦虑', emoji: '🥺', color: 'var(--m-anxious)', bg: 'var(--m-anxious-bg)' },
	{ id: 'sad', name: '难过', emoji: '😔', color: 'var(--m-sad)', bg: 'var(--m-sad-bg)' },
	// 与 Python 侧 MOOD_LIST 对齐：AI 可能生成「兴奋」
	{ id: 'excited', name: '兴奋', emoji: '🤩', color: 'var(--m-excited)', bg: 'var(--m-excited-bg)' }
]

/** 心情快捷查表 */
export const MOOD_MAP = MOODS.reduce((acc, m) => {
	acc[m.id] = m
	return acc
}, {})

const MOOD_BY_NAME = MOODS.reduce((acc, m) => {
	acc[m.name] = m.id
	return acc
}, {})

/**
 * 后端 mood 可能是枚举 id（happy）也可能是中文（焦虑），统一转成组件用的 id
 * @param {string} raw
 * @returns {string} 命中的心情 id，未命中返回 calm
 */
export function moodIdOf(raw) {
	if (!raw) return 'calm'
	return MOOD_MAP[raw] ? raw : MOOD_BY_NAME[raw] || 'calm'
}

/** 事件标签（日记自动提取 / 手动编辑都从这里选） */
export const EVENT_TAGS = ['朋友', '美食', '开心', '工作', '电影', '旅行', '运动', '家人', '学习', '情绪']

/** 天气（用于日记编辑页） */
export const WEATHERS = ['晴', '多云', '阴', '小雨', '大雨', '雪']

/** 对话空状态引导语（对应首页空状态引导页） */
export const GUIDE_QUESTIONS = ['今天发生了什么？', '我现在的情绪', '分享一件开心的事', '我有点烦恼…']

/** 订阅提醒类型（对应订阅提醒页） */
export const REMIND_TYPES = [
	{ id: 'mood', name: '心情记录提醒', desc: '每天睡前提醒你记录今天的心情' },
	{ id: 'chat', name: 'AI对话提醒', desc: '提醒你和 AI 小暖聊上几句' },
	{ id: 'event', name: '重要事件提醒', desc: '纪念日、待办事件不再错过' }
]
